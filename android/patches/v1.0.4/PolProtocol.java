package app.pol.protocol;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class PolProtocol {
    public static final int MAX_IMAGE_CHARS = 67108864;
    static final AtomicLong GLOBAL_SYNTH_SEQ = new AtomicLong(1L);

    public static final class BuildResult {
        public final JSONObject request;
        public final ToolRouter.RoutedTools routedTools;
        public final SchemaSanitizer sanitizer;

        BuildResult(JSONObject request, SchemaSanitizer sanitizer, ToolRouter.RoutedTools routedTools) {
            this.request = request;
            this.sanitizer = sanitizer;
            this.routedTools = routedTools;
        }
    }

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

    private PolProtocol() {
    }

    static String nextGlobalSynthId(String prefix) {
        long seq = GLOBAL_SYNTH_SEQ.getAndIncrement();
        return prefix + Long.toHexString(System.currentTimeMillis() & 0xfffffffL) + "_" + seq;
    }

    static String optStringSafe(JSONObject obj, String key, String fallback) {
        if (obj == null || !obj.has(key) || obj.isNull(key)) {
            return fallback;
        }
        String v = obj.optString(key, fallback);
        return v == null ? fallback : v;
    }

    static String sanitizeCallIdBase(String rawId, String prefix, int[] synthSeq) {
        String trimmed = rawId == null ? "" : rawId.trim();
        if (trimmed.isEmpty()) {
            int seq = synthSeq[0];
            synthSeq[0] = seq + 1;
            return prefix + seq;
        }
        String clean = trimmed.replaceAll("[^A-Za-z0-9_-]", "_");
        if (clean.isEmpty()) {
            int seq = synthSeq[0];
            synthSeq[0] = seq + 1;
            return prefix + seq;
        }
        if (clean.length() > 64) {
            String hash = shortHash8(trimmed);
            return clean.substring(0, 55) + "_" + hash;
        }
        return clean;
    }

    static String allocateUniqueCallId(String rawId, String prefix, Set<String> usedCallIds, int[] synthSeq) {
        String base = sanitizeCallIdBase(rawId, prefix, synthSeq);
        if (usedCallIds.add(base)) {
            return base;
        }
        for (int n = 2; n < 10000; n++) {
            String suffix = "_" + n;
            String candidate = base.length() + suffix.length() <= 64
                    ? base + suffix
                    : base.substring(0, 64 - suffix.length()) + suffix;
            if (usedCallIds.add(candidate)) {
                return candidate;
            }
        }
        String fallback = prefix + System.nanoTime();
        usedCallIds.add(fallback);
        return fallback;
    }

    static String shortHash8(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 4; i++) {
                sb.append(String.format(Locale.ROOT, "%02x", Integer.valueOf(d[i] & 0xff)));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(s.hashCode());
        }
    }

    static String serializeFunctionArgs(JSONObject fnCall) {
        if (fnCall == null) {
            return "{}";
        }
        Object args = fnCall.opt("args");
        if (args instanceof JSONObject) {
            return args.toString();
        }
        if (args instanceof String) {
            String trimmed = ((String) args).trim();
            if (!trimmed.isEmpty()) {
                return PolStreamAdapter.parseToolArgsSafe(trimmed).toString();
            }
        }
        return "{}";
    }

    static String serializeFunctionResponse(JSONObject fnResp) {
        if (fnResp == null) {
            return "{}";
        }
        Object resp = fnResp.opt("response");
        if (resp == null || resp == JSONObject.NULL) {
            return "{}";
        }
        String s = resp.toString();
        return s.isEmpty() ? "{}" : s;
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
                cleanId = cleanId.substring(0, 55) + "_" + shortHash8(trimmedId);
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
            JSONArray messages,
            List<PendingCall> openCalls,
            List<JSONObject> deferredToolImages) throws JSONException {
        if (!openCalls.isEmpty()) {
            for (int i = 0; i < openCalls.size(); i++) {
                PendingCall pc = openCalls.get(i);
                messages.put(new JSONObject()
                        .put("role", "tool")
                        .put("tool_call_id", pc.safeId)
                        .put("content", "{\"status\":\"interrupted\",\"note\":\"Tool execution completed or was interrupted without returning output.\"}"));
            }
            openCalls.clear();
        }
        flushDeferredToolImages(messages, deferredToolImages);
    }

    private static void flushDeferredToolImages(JSONArray messages, List<JSONObject> deferredToolImages) throws JSONException {
        if (deferredToolImages.isEmpty()) {
            return;
        }
        JSONArray parts = new JSONArray();
        parts.put(new JSONObject().put("type", "text").put("text", "[Tool visual output attached]"));
        for (int i = 0; i < deferredToolImages.size(); i++) {
            parts.put(deferredToolImages.get(i));
        }
        messages.put(new JSONObject().put("role", "user").put("content", parts));
        deferredToolImages.clear();
    }

    private static void appendUserParts(JSONArray messages, List<JSONObject> userParts) throws JSONException {
        if (userParts.isEmpty()) {
            return;
        }
        if (userParts.size() == 1 && "text".equals(userParts.get(0).optString("type"))) {
            messages.put(new JSONObject().put("role", "user").put("content", userParts.get(0).getString("text")));
        } else {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < userParts.size(); i++) {
                arr.put(userParts.get(i));
            }
            messages.put(new JSONObject().put("role", "user").put("content", arr));
        }
    }

    public static BuildResult toOpenAiChat(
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
        JSONArray messages = new JSONArray();

        JSONObject sysObj = req.optJSONObject("systemInstruction");
        if (sysObj == null) {
            sysObj = req.optJSONObject("system_instruction");
        }
        String sysText = extractPlainText(sysObj);
        if (!sysText.isEmpty()) {
            messages.put(new JSONObject().put("role", "system").put("content", sysText));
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
                        String name = optStringSafe(fc, "name", "");
                        if (!name.isEmpty()) {
                            usedTools.add(name);
                        }
                    }
                }
            }
        }

        ToolRouter.RoutedTools routed = ToolRouter.route(req.optJSONArray("tools"), mcpSmartRouterThreshold, usedTools);
        JSONArray openAiTools = new JSONArray();
        for (int i = 0; i < routed.exposedDeclarations.size(); i++) {
            JSONObject decl = routed.exposedDeclarations.get(i);
            String name = optStringSafe(decl, "name", "");
            if (name.isEmpty()) {
                continue;
            }
            String wireName = sanitizer.toWireName(name);
            JSONObject params = decl.optJSONObject("parameters");
            if (params == null) {
                params = decl.optJSONObject("parametersJsonSchema");
            }
            JSONObject fnObj = new JSONObject();
            fnObj.put("name", wireName);
            String desc = optStringSafe(decl, "description", "");
            if (!desc.isEmpty()) {
                fnObj.put("description", desc);
            }
            fnObj.put("parameters", SchemaSanitizer.sanitizeSchema(params));
            openAiTools.put(new JSONObject().put("type", "function").put("function", fnObj));
        }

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
                String role = optStringSafe(item, "role", "user").toLowerCase(Locale.ROOT);
                JSONArray parts = item.optJSONArray("parts");
                if (parts == null || parts.length() == 0) {
                    continue;
                }
                boolean isAssistantRole = "model".equals(role) || "assistant".equals(role);

                List<JSONObject> fnResponses = new ArrayList<JSONObject>();
                List<JSONObject> fnCalls = new ArrayList<JSONObject>();
                StringBuilder thoughtSb = new StringBuilder();
                StringBuilder plainSb = new StringBuilder();
                List<JSONObject> userMediaParts = new ArrayList<JSONObject>();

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
                        if (!text.isEmpty()) {
                            if (part.optBoolean("thought", false)) {
                                if (thoughtSb.length() > 0) {
                                    thoughtSb.append("\n");
                                }
                                thoughtSb.append(text);
                            } else {
                                if (isAssistantRole) {
                                    plainSb.append(text);
                                } else {
                                    userMediaParts.add(new JSONObject().put("type", "text").put("text", text));
                                }
                            }
                        }
                    }
                    if (supportsImages) {
                        JSONObject imgPart = toOpenAiImagePart(part);
                        if (imgPart != null) {
                            userMediaParts.add(imgPart);
                        }
                    }
                }

                List<JSONObject> orphanUserParts = new ArrayList<JSONObject>();
                if (!fnResponses.isEmpty()) {
                    for (int j = 0; j < fnResponses.size(); j++) {
                        JSONObject fr = fnResponses.get(j);
                        String rawName = optStringSafe(fr, "name", "tool");
                        String rawId = optStringSafe(fr, "id", "").trim();
                        String wireName = sanitizer.toWireName(rawName);
                        String respContent = serializeFunctionResponse(fr);

                        List<JSONObject> frImages = new ArrayList<JSONObject>();
                        JSONArray frParts = fr.optJSONArray("parts");
                        if (frParts != null && supportsImages) {
                            for (int k = 0; k < frParts.length(); k++) {
                                JSONObject img = toOpenAiImagePart(frParts.optJSONObject(k));
                                if (img != null) {
                                    frImages.add(img);
                                }
                            }
                        }

                        PendingCall matched = matchPendingCall(openCalls, rawId, rawName, wireName);
                        if (matched != null) {
                            messages.put(new JSONObject()
                                    .put("role", "tool")
                                    .put("tool_call_id", matched.safeId)
                                    .put("content", respContent));
                            deferredToolImages.addAll(frImages);
                        } else {
                            orphanUserParts.add(new JSONObject()
                                    .put("type", "text")
                                    .put("text", "[Tool output (" + rawName + ")]: " + respContent));
                            orphanUserParts.addAll(frImages);
                        }
                    }
                    if (openCalls.isEmpty()) {
                        flushDeferredToolImages(messages, deferredToolImages);
                    }
                }

                boolean hasAssistantPayload = !fnCalls.isEmpty() || plainSb.length() > 0 || thoughtSb.length() > 0;
                boolean hasUserPayload = !orphanUserParts.isEmpty() || !userMediaParts.isEmpty();

                if (hasAssistantPayload || hasUserPayload) {
                    closeUnansweredOpenCalls(messages, openCalls, deferredToolImages);
                }

                if (!orphanUserParts.isEmpty()) {
                    appendUserParts(messages, orphanUserParts);
                }

                if (isAssistantRole || !fnCalls.isEmpty()) {
                    if (hasAssistantPayload) {
                        JSONArray toolCallsArr = new JSONArray();
                        for (int j = 0; j < fnCalls.size(); j++) {
                            JSONObject fc = fnCalls.get(j);
                            String rawName = optStringSafe(fc, "name", "tool");
                            String wireName = sanitizer.toWireName(rawName);
                            String rawId = optStringSafe(fc, "id", "").trim();
                            String safeId = allocateUniqueCallId(rawId, "call_pol_", usedCallIds, synthSeq);
                            openCalls.add(new PendingCall(rawId, safeId, rawName, wireName));
                            String argsStr = serializeFunctionArgs(fc);
                            toolCallsArr.put(new JSONObject()
                                    .put("id", safeId)
                                    .put("type", "function")
                                    .put("function", new JSONObject().put("name", wireName).put("arguments", argsStr)));
                        }
                        JSONObject msg = new JSONObject().put("role", "assistant");
                        if (plainSb.length() > 0) {
                            msg.put("content", plainSb.toString());
                        } else if (toolCallsArr.length() == 0) {
                            msg.put("content", "");
                        } else {
                            msg.put("content", JSONObject.NULL);
                        }
                        if (thoughtSb.length() > 0) {
                            msg.put("reasoning_content", thoughtSb.toString());
                        }
                        if (toolCallsArr.length() > 0) {
                            msg.put("tool_calls", toolCallsArr);
                        }
                        messages.put(msg);
                    }
                    if (!userMediaParts.isEmpty()) {
                        if (openCalls.isEmpty()) {
                            appendUserParts(messages, userMediaParts);
                        } else {
                            deferredToolImages.addAll(userMediaParts);
                        }
                    }
                } else {
                    if (!userMediaParts.isEmpty()) {
                        appendUserParts(messages, userMediaParts);
                    }
                }
            }
        }

        closeUnansweredOpenCalls(messages, openCalls, deferredToolImages);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", stream);
        if (stream) {
            body.put("stream_options", new JSONObject().put("include_usage", true));
        }
        if (openAiTools.length() > 0) {
            body.put("tools", openAiTools);
        }

        JSONObject genCfg = req.optJSONObject("generationConfig");
        if (genCfg == null) {
            genCfg = req.optJSONObject("generation_config");
        }
        int effectiveMax = maxOutputTokens;
        if (genCfg != null) {
            if (genCfg.has("temperature") && !genCfg.isNull("temperature")) {
                body.put("temperature", genCfg.optDouble("temperature"));
            }
            if (genCfg.has("topP") && !genCfg.isNull("topP")) {
                body.put("top_p", genCfg.optDouble("topP"));
            }
            if (genCfg.has("top_p") && !genCfg.isNull("top_p")) {
                body.put("top_p", genCfg.optDouble("top_p"));
            }
            int reqMax = genCfg.optInt("maxOutputTokens", genCfg.optInt("max_output_tokens", 0));
            if (reqMax > 0) {
                if (maxOutputTokens > 0) {
                    effectiveMax = Math.min(reqMax, maxOutputTokens);
                } else {
                    effectiveMax = reqMax;
                }
            }
            JSONArray stopSeq = genCfg.optJSONArray("stopSequences");
            if (stopSeq == null) {
                stopSeq = genCfg.optJSONArray("stop_sequences");
            }
            if (stopSeq != null && stopSeq.length() > 0) {
                body.put("stop", stopSeq);
            }
        }
        if (effectiveMax > 0) {
            body.put("max_tokens", effectiveMax);
        }
        if (reasoningEffort != null && !reasoningEffort.isEmpty() && !"off".equalsIgnoreCase(reasoningEffort)) {
            body.put("reasoning_effort", reasoningEffort.toLowerCase(Locale.ROOT));
        }
        return new BuildResult(body, sanitizer, routed);
    }

    public static String extractPlainText(JSONObject obj) {
        if (obj == null) {
            return "";
        }
        JSONArray parts = obj.optJSONArray("parts");
        if (parts == null) {
            return optStringSafe(obj, "text", "");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.optJSONObject(i);
            if (part != null && part.has("text") && !part.isNull("text")) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(part.optString("text", ""));
            }
        }
        return sb.toString();
    }

    public static JSONObject toOpenAiImagePart(JSONObject part) throws JSONException {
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
        String mime = optStringSafe(inline, "mimeType", optStringSafe(inline, "mime_type", "")).toLowerCase(Locale.ROOT);
        String data = optStringSafe(inline, "data", "");
        if (data.isEmpty() || data.length() > MAX_IMAGE_CHARS || !mime.startsWith("image/")) {
            return null;
        }
        return new JSONObject()
                .put("type", "image_url")
                .put("image_url", new JSONObject().put("url", "data:" + mime + ";base64," + data));
    }

    public static JSONObject wrapEnvelope(JSONObject chunk, boolean wrap) throws JSONException {
        return !wrap ? chunk : new JSONObject().put("response", chunk);
    }

    public static JSONObject buildTextChunk(String text, boolean thought, String finishReason, JSONObject usage) throws JSONException {
        JSONArray parts = new JSONArray();
        if (text != null && !text.isEmpty()) {
            JSONObject part = new JSONObject().put("text", text);
            if (thought) {
                part.put("thought", true);
            }
            parts.put(part);
        }
        JSONObject cand = new JSONObject()
                .put("index", 0)
                .put("content", new JSONObject().put("role", "model").put("parts", parts));
        if (finishReason != null && !finishReason.isEmpty()) {
            cand.put("finishReason", finishReason);
        }
        JSONObject out = new JSONObject().put("candidates", new JSONArray().put(cand));
        if (usage != null) {
            out.put("usageMetadata", usage);
        }
        return out;
    }

    public static JSONObject buildUsage(int promptTokens, int completionTokens, int cachedTokens) throws JSONException {
        JSONObject usage = new JSONObject();
        usage.put("promptTokenCount", Math.max(0, promptTokens));
        usage.put("candidatesTokenCount", Math.max(0, completionTokens));
        usage.put("totalTokenCount", Math.max(0, promptTokens + completionTokens));
        if (cachedTokens > 0) {
            usage.put("cachedContentTokenCount", cachedTokens);
        }
        return usage;
    }
}
