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

public final class ResponsesProtocol {
    public static final int MAX_ARGS = 67108864;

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

    private ResponsesProtocol() {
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

    private static void closeUnansweredOpenCalls(
            JSONArray input,
            List<PendingCall> openCalls,
            List<JSONObject> deferredToolImages) throws JSONException {
        if (!openCalls.isEmpty()) {
            for (int i = 0; i < openCalls.size(); i++) {
                PendingCall pc = openCalls.get(i);
                input.put(new JSONObject()
                        .put("type", "function_call_output")
                        .put("call_id", pc.safeId)
                        .put("output", "{\"status\":\"interrupted\",\"note\":\"Tool execution completed or was interrupted without returning output.\"}"));
            }
            openCalls.clear();
        }
        flushDeferredToolImages(input, deferredToolImages);
    }

    private static void flushDeferredToolImages(JSONArray input, List<JSONObject> deferredToolImages) throws JSONException {
        if (deferredToolImages.isEmpty()) {
            return;
        }
        JSONArray content = new JSONArray();
        content.put(new JSONObject().put("type", "input_text").put("text", "[Tool visual output attached]"));
        for (int i = 0; i < deferredToolImages.size(); i++) {
            content.put(deferredToolImages.get(i));
        }
        input.put(new JSONObject().put("role", "user").put("content", content));
        deferredToolImages.clear();
    }

    private static void appendUserContent(JSONArray input, List<JSONObject> contentParts) throws JSONException {
        if (contentParts.isEmpty()) {
            return;
        }
        JSONArray arr = new JSONArray();
        for (int i = 0; i < contentParts.size(); i++) {
            arr.put(contentParts.get(i));
        }
        input.put(new JSONObject().put("role", "user").put("content", arr));
    }

    public static PolProtocol.BuildResult toResponsesRequest(
            JSONObject rawReq,
            String model,
            boolean stream,
            int maxOutputTokens,
            boolean supportsImages,
            String reasoningEffort,
            int mcpSmartRouterThreshold) throws JSONException {
        JSONObject req = rawReq;
        if (req.has("request") && req.optJSONObject("request") != null) {
            req = req.getJSONObject("request");
        }
        SchemaSanitizer sanitizer = new SchemaSanitizer();
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("stream", stream);

        JSONObject sysObj = req.optJSONObject("systemInstruction");
        if (sysObj == null) {
            sysObj = req.optJSONObject("system_instruction");
        }
        String sysText = PolProtocol.extractPlainText(sysObj);
        if (!sysText.isEmpty()) {
            body.put("instructions", sysText);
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
        JSONArray respTools = new JSONArray();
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
                    .put("type", "function")
                    .put("name", sanitizer.toWireName(name))
                    .put("parameters", SchemaSanitizer.sanitizeSchema(params));
            String desc = PolProtocol.optStringSafe(decl, "description", "");
            if (!desc.isEmpty()) {
                toolObj.put("description", desc);
            }
            respTools.put(toolObj);
        }
        if (respTools.length() > 0) {
            body.put("tools", respTools);
        }

        JSONArray input = new JSONArray();
        List<PendingCall> openCalls = new ArrayList<PendingCall>();
        List<JSONObject> deferredToolImages = new ArrayList<JSONObject>();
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
                StringBuilder assistantText = new StringBuilder();
                List<JSONObject> userContent = new ArrayList<JSONObject>();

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
                            if (isAssistantRole) {
                                assistantText.append(text);
                            } else {
                                userContent.add(new JSONObject().put("type", "input_text").put("text", text));
                            }
                        }
                    }
                    if (supportsImages) {
                        JSONObject img = toResponsesImage(part);
                        if (img != null) {
                            userContent.add(img);
                        }
                    }
                }

                List<JSONObject> orphanUserParts = new ArrayList<JSONObject>();
                if (!fnResponses.isEmpty()) {
                    for (int j = 0; j < fnResponses.size(); j++) {
                        JSONObject fr = fnResponses.get(j);
                        String rawName = PolProtocol.optStringSafe(fr, "name", "tool");
                        String rawId = PolProtocol.optStringSafe(fr, "id", "").trim();
                        String wireName = sanitizer.toWireName(rawName);
                        String outputStr = PolProtocol.serializeFunctionResponse(fr);

                        List<JSONObject> frImages = new ArrayList<JSONObject>();
                        JSONArray frParts = fr.optJSONArray("parts");
                        if (frParts != null && supportsImages) {
                            for (int k = 0; k < frParts.length(); k++) {
                                JSONObject img = toResponsesImage(frParts.optJSONObject(k));
                                if (img != null) {
                                    frImages.add(img);
                                }
                            }
                        }

                        PendingCall matched = matchPendingCall(openCalls, rawId, rawName, wireName);
                        if (matched != null) {
                            input.put(new JSONObject()
                                    .put("type", "function_call_output")
                                    .put("call_id", matched.safeId)
                                    .put("output", outputStr));
                            deferredToolImages.addAll(frImages);
                        } else {
                            orphanUserParts.add(new JSONObject()
                                    .put("type", "input_text")
                                    .put("text", "[Tool output (" + rawName + ")]: " + outputStr));
                            orphanUserParts.addAll(frImages);
                        }
                    }
                    if (openCalls.isEmpty()) {
                        flushDeferredToolImages(input, deferredToolImages);
                    }
                }

                boolean hasAssistantPayload = !fnCalls.isEmpty() || assistantText.length() > 0;
                boolean hasUserPayload = !orphanUserParts.isEmpty() || !userContent.isEmpty();

                if (hasAssistantPayload || hasUserPayload) {
                    closeUnansweredOpenCalls(input, openCalls, deferredToolImages);
                }

                if (!orphanUserParts.isEmpty()) {
                    appendUserContent(input, orphanUserParts);
                }

                if (isAssistantRole || !fnCalls.isEmpty()) {
                    if (assistantText.length() > 0) {
                        input.put(new JSONObject().put("role", "assistant").put("content", assistantText.toString()));
                    }
                    for (int j = 0; j < fnCalls.size(); j++) {
                        JSONObject fc = fnCalls.get(j);
                        String rawName = PolProtocol.optStringSafe(fc, "name", "tool");
                        String wireName = sanitizer.toWireName(rawName);
                        String rawId = PolProtocol.optStringSafe(fc, "id", "").trim();
                        String safeId = PolProtocol.allocateUniqueCallId(rawId, "call_resp_", usedCallIds, synthSeq);
                        openCalls.add(new PendingCall(rawId, safeId, rawName, wireName));
                        String argsStr = PolProtocol.serializeFunctionArgs(fc);
                        input.put(new JSONObject()
                                .put("type", "function_call")
                                .put("call_id", safeId)
                                .put("name", wireName)
                                .put("arguments", argsStr));
                    }
                    if (!userContent.isEmpty()) {
                        if (openCalls.isEmpty()) {
                            appendUserContent(input, userContent);
                        } else {
                            deferredToolImages.addAll(userContent);
                        }
                    }
                } else {
                    if (!userContent.isEmpty()) {
                        appendUserContent(input, userContent);
                    }
                }
            }
        }

        closeUnansweredOpenCalls(input, openCalls, deferredToolImages);

        body.put("input", input);
        if (maxOutputTokens > 0) {
            body.put("max_output_tokens", maxOutputTokens);
        }
        if (reasoningEffort != null && !reasoningEffort.isEmpty() && !"off".equalsIgnoreCase(reasoningEffort)) {
            body.put("reasoning", new JSONObject()
                    .put("effort", reasoningEffort.toLowerCase(Locale.ROOT))
                    .put("summary", "auto"));
        }
        return new PolProtocol.BuildResult(body, sanitizer, routed);
    }

    private static JSONObject toResponsesImage(JSONObject part) throws JSONException {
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
                .put("type", "input_image")
                .put("image_url", "data:" + mime + ";base64," + data);
    }

    public static final class Stream {
        private int cachedTokens;
        private int completionTokens;
        private boolean finished;
        private int promptTokens;
        private final SchemaSanitizer sanitizer;
        private boolean truncatedByLength;
        private final Map<String, ToolAcc> calls = new LinkedHashMap<String, ToolAcc>();
        private final StringBuilder accumulatedText = new StringBuilder();

        private static final class ToolAcc {
            final StringBuilder args = new StringBuilder();
            String callId = "";
            String name = "";
        }

        public Stream(SchemaSanitizer sanitizer) {
            this.sanitizer = sanitizer == null ? new SchemaSanitizer() : sanitizer;
        }

        public boolean isTruncatedByLength() {
            return this.truncatedByLength;
        }

        public boolean hasToolCalls() {
            return !this.calls.isEmpty();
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

        private ToolAcc getOrCreateCall(String itemId) {
            ToolAcc acc = this.calls.get(itemId);
            if (acc == null) {
                acc = new ToolAcc();
                this.calls.put(itemId, acc);
            }
            return acc;
        }

        public List<JSONObject> onEvent(String eventName, String data) throws JSONException {
            List<JSONObject> out = new ArrayList<JSONObject>();
            if (data == null || data.trim().isEmpty() || "[DONE]".equals(data.trim())) {
                return finish();
            }
            JSONObject ev = new JSONObject(data.trim());
            String type = ev.optString("type", eventName == null ? "" : eventName);
            if ("response.output_text.delta".equals(type)) {
                String delta = PolProtocol.optStringSafe(ev, "delta", "");
                if (!delta.isEmpty()) {
                    this.accumulatedText.append(delta);
                    out.add(PolProtocol.buildTextChunk(delta, false, null, null));
                }
            } else if ("response.reasoning_summary_text.delta".equals(type) || "response.reasoning.delta".equals(type)) {
                String delta = PolProtocol.optStringSafe(ev, "delta", "");
                if (!delta.isEmpty()) {
                    out.add(PolProtocol.buildTextChunk(delta, true, null, null));
                }
            } else if ("response.output_item.added".equals(type) || "response.output_item.done".equals(type)) {
                JSONObject item = ev.optJSONObject("item");
                if (item != null && "function_call".equals(item.optString("type"))) {
                    String itemId = PolProtocol.optStringSafe(item, "id", "item_" + this.calls.size());
                    ToolAcc acc = getOrCreateCall(itemId);
                    String cid = PolProtocol.optStringSafe(item, "call_id", "");
                    if (!cid.isEmpty()) {
                        acc.callId = cid;
                    } else if (acc.callId.isEmpty()) {
                        acc.callId = itemId;
                    }
                    String nm = PolProtocol.optStringSafe(item, "name", "");
                    if (!nm.isEmpty()) {
                        acc.name = nm;
                    }
                    String args = PolProtocol.optStringSafe(item, "arguments", "");
                    if (!args.isEmpty() && args.length() <= MAX_ARGS) {
                        if ("response.output_item.done".equals(type) || acc.args.length() == 0) {
                            acc.args.setLength(0);
                            acc.args.append(args);
                        }
                    }
                }
            } else if ("response.function_call_arguments.delta".equals(type)) {
                ToolAcc acc = getOrCreateCall(PolProtocol.optStringSafe(ev, "item_id", "item_0"));
                String delta = PolProtocol.optStringSafe(ev, "delta", "");
                if (!delta.isEmpty() && acc.args.length() + delta.length() <= MAX_ARGS) {
                    acc.args.append(delta);
                }
            } else if ("response.function_call_arguments.done".equals(type)) {
                ToolAcc acc = getOrCreateCall(PolProtocol.optStringSafe(ev, "item_id", "item_0"));
                String args = PolProtocol.optStringSafe(ev, "arguments", "");
                if (!args.isEmpty() && args.length() <= MAX_ARGS) {
                    acc.args.setLength(0);
                    acc.args.append(args);
                }
            } else if ("response.completed".equals(type) || "response.incomplete".equals(type)) {
                JSONObject resp = ev.optJSONObject("response");
                if (resp != null) {
                    JSONObject usage = resp.optJSONObject("usage");
                    if (usage != null) {
                        this.promptTokens = usage.optInt("input_tokens", this.promptTokens);
                        this.completionTokens = usage.optInt("output_tokens", this.completionTokens);
                        JSONObject details = usage.optJSONObject("input_tokens_details");
                        if (details != null) {
                            this.cachedTokens = details.optInt("cached_tokens", this.cachedTokens);
                        }
                    }
                    if ("response.incomplete".equals(type)) {
                        JSONObject inc = resp.optJSONObject("incomplete_details");
                        if (inc != null && "max_output_tokens".equals(inc.optString("reason"))) {
                            this.truncatedByLength = true;
                        }
                    }
                }
                out.addAll(finish());
            } else if ("response.failed".equals(type) || "error".equals(type)) {
                throw new JSONException("Responses API error: " + ev.optString("message", ev.toString()));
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
            for (ToolAcc acc : this.calls.values()) {
                if (!acc.name.isEmpty()) {
                    String callId = acc.callId.isEmpty()
                            ? PolProtocol.nextGlobalSynthId("call_resp_")
                            : acc.callId;
                    String origName = this.sanitizer.toOriginalName(acc.name);
                    JSONObject parsedArgs = PolStreamAdapter.parseToolArgsSafe(acc.args.toString());
                    ToolRouter.UnwrappedCall unwrapped = ToolRouter.tryUnwrapCall(origName, parsedArgs);
                    if (unwrapped != null) {
                        origName = unwrapped.name;
                        parsedArgs = unwrapped.args;
                    }
                    parts.put(new JSONObject().put("functionCall", new JSONObject()
                            .put("id", callId)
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
