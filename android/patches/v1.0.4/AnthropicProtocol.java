package app.pol.protocol;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class AnthropicProtocol {
    public static final String ANTHROPIC_VERSION = "2023-06-01";
    public static final String BETA_HEADER = "prompt-caching-2024-07-31,interleaved-thinking-2025-05-14";

    private static final class PendingCall {
        final String rawId;
        final String safeId;
        final String rawName;
        final String wireName;

        PendingCall(String rawId, String safeId, String rawName, String wireName) {
            this.rawId = rawId;
            this.safeId = safeId;
            this.rawName = rawName;
            this.wireName = wireName;
        }
    }

    private AnthropicProtocol() {
    }

    private static PendingCall matchPendingCall(
            List<PendingCall> openCalls,
            String rawId,
            String rawName,
            String wireName) {
        if (openCalls.isEmpty()) {
            return null;
        }
        String trimmedId = rawId == null ? "" : rawId.trim();
        if (!trimmedId.isEmpty()) {
            String cleanId = trimmedId.replaceAll("[^A-Za-z0-9_-]", "_");
            if (cleanId.length() > 64) {
                cleanId = cleanId.substring(0, 55) + "_" + PolProtocol.shortHash8(trimmedId);
            }
            for (int i = 0; i < openCalls.size(); i++) {
                PendingCall pc = openCalls.get(i);
                if (trimmedId.equals(pc.rawId) || pc.safeId.equals(cleanId) || pc.safeId.equals(trimmedId)) {
                    openCalls.remove(i);
                    return pc;
                }
            }
        }
        if (rawName != null && !rawName.isEmpty()) {
            for (int i = 0; i < openCalls.size(); i++) {
                PendingCall pc = openCalls.get(i);
                if (rawName.equals(pc.rawName) || (wireName != null && wireName.equals(pc.wireName))) {
                    openCalls.remove(i);
                    return pc;
                }
            }
        }
        return openCalls.remove(0);
    }

    private static void flushDeferredUserBlocks(JSONArray messages, List<JSONObject> deferredUserBlocks) throws JSONException {
        if (deferredUserBlocks.isEmpty()) {
            return;
        }
        JSONArray arr = new JSONArray();
        for (int i = 0; i < deferredUserBlocks.size(); i++) {
            arr.put(deferredUserBlocks.get(i));
        }
        appendMergedMessage(messages, "user", arr);
        deferredUserBlocks.clear();
    }

    private static void closeUnansweredOpenCalls(
            JSONArray messages,
            List<PendingCall> openCalls,
            List<JSONObject> deferredUserBlocks) throws JSONException {
        if (!openCalls.isEmpty()) {
            JSONArray blocks = new JSONArray();
            for (int i = 0; i < openCalls.size(); i++) {
                PendingCall pc = openCalls.get(i);
                JSONArray content = new JSONArray();
                content.put(new JSONObject().put("type", "text").put("text", "{\"status\":\"interrupted\",\"note\":\"Tool execution completed or was interrupted without returning output.\"}"));
                blocks.put(new JSONObject()
                        .put("type", "tool_result")
                        .put("tool_use_id", pc.safeId)
                        .put("content", content));
            }
            openCalls.clear();
            appendMergedMessage(messages, "user", blocks);
        }
        flushDeferredUserBlocks(messages, deferredUserBlocks);
    }

    public static PolProtocol.BuildResult toAnthropicRequest(
            JSONObject rawReq,
            String model,
            boolean stream,
            int maxOutputTokens,
            boolean supportsImages,
            boolean supportsThinking,
            int thinkingBudget,
            boolean promptCaching,
            int mcpSmartRouterThreshold) throws JSONException {
        JSONObject req = rawReq;
        if (req.has("request") && req.optJSONObject("request") != null) {
            req = req.getJSONObject("request");
        }
        SchemaSanitizer sanitizer = new SchemaSanitizer();
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("stream", stream);

        int maxTok = maxOutputTokens > 0 ? maxOutputTokens : 32768;
        if (supportsThinking) {
            int budget = thinkingBudget <= 1024 ? 8192 : thinkingBudget;
            if (maxTok <= budget) {
                maxTok = budget + 8192;
            }
            body.put("thinking", new JSONObject().put("type", "enabled").put("budget_tokens", budget));
        }
        body.put("max_tokens", maxTok);

        JSONObject sysObj = req.optJSONObject("systemInstruction");
        if (sysObj == null) {
            sysObj = req.optJSONObject("system_instruction");
        }
        String sysText = PolProtocol.extractPlainText(sysObj);
        if (!sysText.isEmpty()) {
            JSONObject sysBlock = new JSONObject().put("type", "text").put("text", sysText);
            if (promptCaching && sysText.length() > 1024) {
                sysBlock.put("cache_control", new JSONObject().put("type", "ephemeral"));
            }
            body.put("system", new JSONArray().put(sysBlock));
        }

        Set<String> usedTools = new HashSet<String>();
        JSONArray contents = req.optJSONArray("contents");
        if (contents != null) {
            for (int i = 0; i < contents.length(); i++) {
                JSONObject item = contents.optJSONObject(i);
                JSONArray parts = item == null ? null : item.optJSONArray("parts");
                if (parts == null) {
                    continue;
                }
                for (int j = 0; j < parts.length(); j++) {
                    JSONObject part = parts.optJSONObject(j);
                    if (part == null) {
                        continue;
                    }
                    JSONObject fc = part.optJSONObject("functionCall");
                    if (fc == null) {
                        fc = part.optJSONObject("function_call");
                    }
                    if (fc != null) {
                        String name = PolProtocol.optStringSafe(fc, "name", "");
                        if (!name.isEmpty()) {
                            usedTools.add(name);
                        }
                    }
                }
            }
        }

        ToolRouter.RoutedTools routed = ToolRouter.route(req.optJSONArray("tools"), mcpSmartRouterThreshold, usedTools);
        JSONArray anthTools = new JSONArray();
        for (int i = 0; i < routed.exposedDeclarations.size(); i++) {
            JSONObject decl = routed.exposedDeclarations.get(i);
            String name = PolProtocol.optStringSafe(decl, "name", "");
            if (name.isEmpty()) {
                continue;
            }
            JSONObject params = decl.optJSONObject("parameters");
            if (params == null) {
                params = decl.optJSONObject("parametersJsonSchema");
            }
            JSONObject toolObj = new JSONObject()
                    .put("name", sanitizer.toWireName(name))
                    .put("input_schema", SchemaSanitizer.sanitizeSchema(params));
            String desc = PolProtocol.optStringSafe(decl, "description", "");
            if (!desc.isEmpty()) {
                toolObj.put("description", desc);
            }
            if (promptCaching && i == routed.exposedDeclarations.size() - 1) {
                toolObj.put("cache_control", new JSONObject().put("type", "ephemeral"));
            }
            anthTools.put(toolObj);
        }
        if (anthTools.length() > 0) {
            body.put("tools", anthTools);
        }

        JSONArray messages = new JSONArray();
        List<PendingCall> openCalls = new ArrayList<PendingCall>();
        List<JSONObject> deferredUserBlocks = new ArrayList<JSONObject>();
        Set<String> usedCallIds = new HashSet<String>();
        int[] synthSeq = new int[] { 1 };

        if (contents != null) {
            for (int i = 0; i < contents.length(); i++) {
                JSONObject item = contents.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                String role = PolProtocol.optStringSafe(item, "role", "user").toLowerCase(Locale.ROOT);
                JSONArray parts = item.optJSONArray("parts");
                if (parts == null || parts.length() == 0) {
                    continue;
                }
                boolean isAssistantRole = "model".equals(role) || "assistant".equals(role);

                List<JSONObject> fnResponses = new ArrayList<JSONObject>();
                List<JSONObject> fnCalls = new ArrayList<JSONObject>();
                List<JSONObject> assistantTextBlocks = new ArrayList<JSONObject>();
                List<JSONObject> userBlocks = new ArrayList<JSONObject>();

                for (int j = 0; j < parts.length(); j++) {
                    JSONObject part = parts.optJSONObject(j);
                    if (part == null) {
                        continue;
                    }
                    JSONObject fr = part.optJSONObject("functionResponse");
                    if (fr == null) {
                        fr = part.optJSONObject("function_response");
                    }
                    if (fr != null) {
                        fnResponses.add(fr);
                        continue;
                    }
                    JSONObject fc = part.optJSONObject("functionCall");
                    if (fc == null) {
                        fc = part.optJSONObject("function_call");
                    }
                    if (fc != null) {
                        fnCalls.add(fc);
                        continue;
                    }
                    if (part.has("text") && !part.isNull("text")) {
                        String text = part.optString("text", "");
                        if (!text.isEmpty() && !part.optBoolean("thought", false)) {
                            JSONObject tb = new JSONObject().put("type", "text").put("text", text);
                            if (isAssistantRole) {
                                assistantTextBlocks.add(tb);
                            } else {
                                userBlocks.add(tb);
                            }
                        }
                    }
                    if (supportsImages) {
                        JSONObject img = toAnthropicImage(part);
                        if (img != null) {
                            userBlocks.add(img);
                        }
                    }
                }

                List<JSONObject> orphanUserBlocks = new ArrayList<JSONObject>();
                if (!fnResponses.isEmpty()) {
                    JSONArray toolResultBlocks = new JSONArray();
                    for (int j = 0; j < fnResponses.size(); j++) {
                        JSONObject fr = fnResponses.get(j);
                        String rawName = PolProtocol.optStringSafe(fr, "name", "tool");
                        String rawId = PolProtocol.optStringSafe(fr, "id", "").trim();
                        String wireName = sanitizer.toWireName(rawName);
                        String respStr = PolProtocol.serializeFunctionResponse(fr);

                        JSONArray resultContent = new JSONArray();
                        resultContent.put(new JSONObject().put("type", "text").put("text", respStr));
                        JSONArray frParts = fr.optJSONArray("parts");
                        List<JSONObject> frImages = new ArrayList<JSONObject>();
                        if (frParts != null && supportsImages) {
                            for (int k = 0; k < frParts.length(); k++) {
                                JSONObject img = toAnthropicImage(frParts.optJSONObject(k));
                                if (img != null) {
                                    resultContent.put(img);
                                    frImages.add(img);
                                }
                            }
                        }

                        PendingCall matched = matchPendingCall(openCalls, rawId, rawName, wireName);
                        if (matched != null) {
                            toolResultBlocks.put(new JSONObject()
                                    .put("type", "tool_result")
                                    .put("tool_use_id", matched.safeId)
                                    .put("content", resultContent));
                        } else {
                            orphanUserBlocks.add(new JSONObject()
                                    .put("type", "text")
                                    .put("text", "[Tool output (" + rawName + ")]: " + respStr));
                            orphanUserBlocks.addAll(frImages);
                        }
                    }
                    if (toolResultBlocks.length() > 0) {
                        appendMergedMessage(messages, "user", toolResultBlocks);
                    }
                    if (openCalls.isEmpty()) {
                        flushDeferredUserBlocks(messages, deferredUserBlocks);
                    }
                }

                boolean hasAssistantPayload = !fnCalls.isEmpty() || !assistantTextBlocks.isEmpty();
                boolean hasUserPayload = !orphanUserBlocks.isEmpty() || !userBlocks.isEmpty();

                if (hasAssistantPayload || hasUserPayload) {
                    closeUnansweredOpenCalls(messages, openCalls, deferredUserBlocks);
                }

                if (!orphanUserBlocks.isEmpty()) {
                    JSONArray arr = new JSONArray();
                    for (int j = 0; j < orphanUserBlocks.size(); j++) {
                        arr.put(orphanUserBlocks.get(j));
                    }
                    appendMergedMessage(messages, "user", arr);
                }

                if (isAssistantRole || !fnCalls.isEmpty()) {
                    if (hasAssistantPayload) {
                        JSONArray assistBlocks = new JSONArray();
                        for (int j = 0; j < assistantTextBlocks.size(); j++) {
                            assistBlocks.put(assistantTextBlocks.get(j));
                        }
                        for (int j = 0; j < fnCalls.size(); j++) {
                            JSONObject fc = fnCalls.get(j);
                            String rawName = PolProtocol.optStringSafe(fc, "name", "tool");
                            String wireName = sanitizer.toWireName(rawName);
                            String rawId = PolProtocol.optStringSafe(fc, "id", "").trim();
                            String safeId = PolProtocol.allocateUniqueCallId(rawId, "toolu_pol_", usedCallIds, synthSeq);
                            openCalls.add(new PendingCall(rawId, safeId, rawName, wireName));
                            JSONObject args = fc.optJSONObject("args");
                            if (args == null) {
                                Object rawArgs = fc.opt("args");
                                if (rawArgs instanceof String) {
                                    args = PolStreamAdapter.parseToolArgsSafe((String) rawArgs);
                                } else {
                                    args = new JSONObject();
                                }
                            }
                            assistBlocks.put(new JSONObject()
                                    .put("type", "tool_use")
                                    .put("id", safeId)
                                    .put("name", wireName)
                                    .put("input", args));
                        }
                        if (assistBlocks.length() > 0) {
                            appendMergedMessage(messages, "assistant", assistBlocks);
                        }
                    }
                    if (!userBlocks.isEmpty()) {
                        if (openCalls.isEmpty()) {
                            JSONArray arr = new JSONArray();
                            for (int j = 0; j < userBlocks.size(); j++) {
                                arr.put(userBlocks.get(j));
                            }
                            appendMergedMessage(messages, "user", arr);
                        } else {
                            deferredUserBlocks.addAll(userBlocks);
                        }
                    }
                } else {
                    if (!userBlocks.isEmpty()) {
                        JSONArray arr = new JSONArray();
                        for (int j = 0; j < userBlocks.size(); j++) {
                            arr.put(userBlocks.get(j));
                        }
                        appendMergedMessage(messages, "user", arr);
                    }
                }
            }
        }

        closeUnansweredOpenCalls(messages, openCalls, deferredUserBlocks);

        if (messages.length() > 0 && "assistant".equals(messages.getJSONObject(0).optString("role"))) {
            JSONArray fixed = new JSONArray();
            fixed.put(new JSONObject().put("role", "user").put("content",
                    new JSONArray().put(new JSONObject().put("type", "text").put("text", "Continue."))));
            for (int i = 0; i < messages.length(); i++) {
                fixed.put(messages.get(i));
            }
            messages = fixed;
        }

        if (promptCaching && messages.length() >= 2) {
            for (int i = messages.length() - 1; i >= 0; i--) {
                JSONObject m = messages.optJSONObject(i);
                if (m != null && "user".equals(m.optString("role"))) {
                    JSONArray c = m.optJSONArray("content");
                    if (c != null && c.length() > 0) {
                        JSONObject lastBlock = c.optJSONObject(c.length() - 1);
                        if (lastBlock != null) {
                            lastBlock.put("cache_control", new JSONObject().put("type", "ephemeral"));
                        }
                    }
                    break;
                }
            }
        }

        body.put("messages", messages);
        if (!supportsThinking) {
            JSONObject genCfg = req.optJSONObject("generationConfig");
            if (genCfg == null) {
                genCfg = req.optJSONObject("generation_config");
            }
            if (genCfg != null && genCfg.has("temperature") && !genCfg.isNull("temperature")) {
                body.put("temperature", Math.max(0.0d, Math.min(1.0d, genCfg.optDouble("temperature"))));
            }
        }
        return new PolProtocol.BuildResult(body, sanitizer, routed);
    }

    private static void appendMergedMessage(JSONArray messages, String role, JSONArray blocks) throws JSONException {
        if (messages.length() > 0) {
            JSONObject last = messages.getJSONObject(messages.length() - 1);
            if (role.equals(last.optString("role"))) {
                JSONArray existing = last.getJSONArray("content");
                for (int i = 0; i < blocks.length(); i++) {
                    existing.put(blocks.get(i));
                }
                return;
            }
        }
        messages.put(new JSONObject().put("role", role).put("content", blocks));
    }

    private static JSONObject toAnthropicImage(JSONObject part) throws JSONException {
        if (part == null) {
            return null;
        }
        JSONObject inline = part.optJSONObject("inlineData");
        if (inline == null) {
            inline = part.optJSONObject("inline_data");
        }
        if (inline == null) {
            return null;
        }
        String mime = PolProtocol.optStringSafe(inline, "mimeType", PolProtocol.optStringSafe(inline, "mime_type", "")).toLowerCase(Locale.ROOT);
        String data = PolProtocol.optStringSafe(inline, "data", "");
        if (!mime.startsWith("image/") || data.isEmpty() || data.length() > PolProtocol.MAX_IMAGE_CHARS) {
            return null;
        }
        return new JSONObject()
                .put("type", "image")
                .put("source", new JSONObject()
                        .put("type", "base64")
                        .put("media_type", mime)
                        .put("data", data));
    }

    public static final class Stream {
        private int cachedTokens;
        private int completionTokens;
        private boolean finished;
        private int promptTokens;
        private final SchemaSanitizer sanitizer;
        private boolean truncatedByLength;
        private final Map<Integer, ToolAcc> tools = new LinkedHashMap<Integer, ToolAcc>();
        private final StringBuilder accumulatedText = new StringBuilder();
        private String stopReason = "end_turn";

        private static final class ToolAcc {
            String id = "";
            final StringBuilder json = new StringBuilder();
            String name = "";
        }

        public Stream(SchemaSanitizer sanitizer) {
            this.sanitizer = sanitizer == null ? new SchemaSanitizer() : sanitizer;
        }

        public boolean isTruncatedByLength() {
            return this.truncatedByLength;
        }

        public boolean hasToolCalls() {
            return !this.tools.isEmpty();
        }

        public String getAccumulatedText() {
            return this.accumulatedText.toString();
        }

        public int getPromptTokens() {
            return this.promptTokens;
        }

        public int getCompletionTokens() {
            return this.completionTokens;
        }

        public int getCachedTokens() {
            return this.cachedTokens;
        }

        public List<JSONObject> onEvent(String eventName, String data) throws JSONException {
            List<JSONObject> out = new ArrayList<JSONObject>();
            if (data == null || data.trim().isEmpty()) {
                return out;
            }
            JSONObject ev = new JSONObject(data.trim());
            String type = ev.optString("type", eventName == null ? "" : eventName);
            if ("message_start".equals(type)) {
                JSONObject msg = ev.optJSONObject("message");
                JSONObject usage = msg != null ? msg.optJSONObject("usage") : null;
                if (usage != null) {
                    this.promptTokens = usage.optInt("input_tokens", 0)
                            + usage.optInt("cache_creation_input_tokens", 0)
                            + usage.optInt("cache_read_input_tokens", 0);
                    this.cachedTokens = usage.optInt("cache_read_input_tokens", 0);
                }
            } else if ("content_block_start".equals(type)) {
                int idx = ev.optInt("index", 0);
                JSONObject block = ev.optJSONObject("content_block");
                if (block != null && "tool_use".equals(block.optString("type"))) {
                    ToolAcc acc = new ToolAcc();
                    String id = PolProtocol.optStringSafe(block, "id", "");
                    acc.id = id.isEmpty() ? PolProtocol.nextGlobalSynthId("toolu_pol_") : id;
                    acc.name = PolProtocol.optStringSafe(block, "name", "");
                    this.tools.put(Integer.valueOf(idx), acc);
                }
            } else if ("content_block_delta".equals(type)) {
                int idx = ev.optInt("index", 0);
                JSONObject delta = ev.optJSONObject("delta");
                if (delta == null) {
                    return out;
                }
                String dt = delta.optString("type", "");
                if ("text_delta".equals(dt)) {
                    String text = PolProtocol.optStringSafe(delta, "text", "");
                    if (!text.isEmpty()) {
                        this.accumulatedText.append(text);
                        out.add(PolProtocol.buildTextChunk(text, false, null, null));
                    }
                } else if ("thinking_delta".equals(dt)) {
                    String thinking = PolProtocol.optStringSafe(delta, "thinking", "");
                    if (!thinking.isEmpty()) {
                        out.add(PolProtocol.buildTextChunk(thinking, true, null, null));
                    }
                } else if ("input_json_delta".equals(dt)) {
                    ToolAcc acc = this.tools.get(Integer.valueOf(idx));
                    if (acc != null) {
                        String partial = PolProtocol.optStringSafe(delta, "partial_json", "");
                        if (acc.json.length() + partial.length() <= PolStreamAdapter.MAX_ARGUMENTS) {
                            acc.json.append(partial);
                        }
                    }
                }
            } else if ("message_delta".equals(type)) {
                JSONObject delta = ev.optJSONObject("delta");
                if (delta != null && !delta.isNull("stop_reason")) {
                    String sr = delta.optString("stop_reason", this.stopReason);
                    this.stopReason = sr;
                    if ("max_tokens".equals(sr)) {
                        this.truncatedByLength = true;
                    }
                }
                JSONObject usage = ev.optJSONObject("usage");
                if (usage != null) {
                    this.completionTokens = usage.optInt("output_tokens", this.completionTokens);
                }
            } else if ("message_stop".equals(type)) {
                out.addAll(finish());
            } else if ("error".equals(type)) {
                JSONObject err = ev.optJSONObject("error");
                throw new JSONException("Anthropic error: " + (err != null ? err.optString("message", err.toString()) : ev.toString()));
            }
            return out;
        }

        public List<JSONObject> finish() throws JSONException {
            List<JSONObject> out = new ArrayList<JSONObject>();
            if (this.finished) {
                return out;
            }
            this.finished = true;
            JSONArray parts = new JSONArray();
            for (ToolAcc acc : this.tools.values()) {
                if (!acc.name.isEmpty()) {
                    String origName = this.sanitizer.toOriginalName(acc.name);
                    JSONObject parsedArgs = PolStreamAdapter.parseToolArgsSafe(acc.json.toString());
                    ToolRouter.UnwrappedCall unwrapped = ToolRouter.tryUnwrapCall(origName, parsedArgs);
                    if (unwrapped != null) {
                        origName = unwrapped.name;
                        parsedArgs = unwrapped.args;
                    }
                    parts.put(new JSONObject().put("functionCall", new JSONObject()
                            .put("id", acc.id)
                            .put("name", origName)
                            .put("args", parsedArgs)));
                }
            }
            JSONObject chunk = new JSONObject().put("candidates", new JSONArray().put(new JSONObject()
                    .put("index", 0)
                    .put("content", new JSONObject().put("role", "model").put("parts", parts))
                    .put("finishReason", this.truncatedByLength ? "MAX_TOKENS" : "STOP")));
            if (this.promptTokens > 0 || this.completionTokens > 0) {
                chunk.put("usageMetadata", PolProtocol.buildUsage(this.promptTokens, this.completionTokens, this.cachedTokens));
            }
            out.add(chunk);
            return out;
        }
    }
}
