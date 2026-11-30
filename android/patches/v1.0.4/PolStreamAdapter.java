package app.pol.protocol;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class PolStreamAdapter {
    public static final int MAX_ARGUMENTS = 67108864;
    private int cachedTokens;
    private int completionTokens;
    private boolean finished;
    private String lastFinishReason;
    private int promptTokens;
    private final SchemaSanitizer sanitizer;
    private boolean truncatedByLength;
    private final Map<Integer, ToolAcc> tools = new LinkedHashMap<Integer, ToolAcc>();
    private final StringBuilder accumulatedText = new StringBuilder();

    private static final class ToolAcc {
        final StringBuilder args = new StringBuilder();
        String id = "";
        String name = "";
    }

    public PolStreamAdapter(SchemaSanitizer sanitizer) {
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

    private ToolAcc getOrCreateTool(int index) {
        Integer key = Integer.valueOf(index);
        ToolAcc acc = this.tools.get(key);
        if (acc == null) {
            acc = new ToolAcc();
            this.tools.put(key, acc);
        }
        return acc;
    }

    public List<JSONObject> onChunk(String data) throws JSONException {
        List<JSONObject> out = new ArrayList<JSONObject>();
        if (data == null) {
            return out;
        }
        String trim = data.trim();
        if (trim.isEmpty() || "[DONE]".equals(trim)) {
            return finish();
        }
        JSONObject obj = new JSONObject(trim);
        JSONObject usage = obj.optJSONObject("usage");
        if (usage != null) {
            this.promptTokens = usage.optInt("prompt_tokens", this.promptTokens);
            this.completionTokens = usage.optInt("completion_tokens", this.completionTokens);
            JSONObject details = usage.optJSONObject("prompt_tokens_details");
            if (details != null) {
                this.cachedTokens = details.optInt("cached_tokens", this.cachedTokens);
            }
        }
        JSONArray choices = obj.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            if (usage != null && this.finished) {
                out.add(new JSONObject().put("usageMetadata", PolProtocol.buildUsage(this.promptTokens, this.completionTokens, this.cachedTokens)));
            }
            return out;
        }
        JSONObject choice = choices.optJSONObject(0);
        if (choice == null) {
            return out;
        }
        JSONObject delta = choice.optJSONObject("delta");
        if (delta == null) {
            delta = choice.optJSONObject("message");
        }
        if (delta != null) {
            String reasoning = firstNonEmpty(
                    PolProtocol.optStringSafe(delta, "reasoning_content", ""),
                    PolProtocol.optStringSafe(delta, "reasoning", ""),
                    PolProtocol.optStringSafe(delta, "thinking", ""));
            if (!reasoning.isEmpty()) {
                out.add(PolProtocol.buildTextChunk(reasoning, true, null, null));
            }
            if (delta.has("content") && !delta.isNull("content")) {
                String content = delta.optString("content", "");
                if (!content.isEmpty()) {
                    this.accumulatedText.append(content);
                    out.add(PolProtocol.buildTextChunk(content, false, null, null));
                }
            }
            JSONArray toolCalls = delta.optJSONArray("tool_calls");
            if (toolCalls != null) {
                for (int i = 0; i < toolCalls.length(); i++) {
                    JSONObject tc = toolCalls.optJSONObject(i);
                    if (tc == null) {
                        continue;
                    }
                    int idx = tc.optInt("index", i);
                    ToolAcc acc = getOrCreateTool(idx);
                    String id = PolProtocol.optStringSafe(tc, "id", "");
                    boolean repeatedSameId = !id.isEmpty() && id.equals(acc.id);
                    if (!id.isEmpty()) {
                        acc.id = id;
                    }
                    JSONObject fn = tc.optJSONObject("function");
                    if (fn != null) {
                        String nm = PolProtocol.optStringSafe(fn, "name", "");
                        if (!nm.isEmpty() && !(repeatedSameId && nm.equals(acc.name))) {
                            acc.name += nm;
                        }
                        String args = PolProtocol.optStringSafe(fn, "arguments", "");
                        if (!args.isEmpty() && acc.args.length() + args.length() <= MAX_ARGUMENTS) {
                            acc.args.append(args);
                        }
                    }
                }
            }
        }
        String finishReason = choice.isNull("finish_reason") ? "" : choice.optString("finish_reason", "");
        if (!finishReason.isEmpty()) {
            this.lastFinishReason = finishReason;
            if ("length".equalsIgnoreCase(finishReason) || "max_tokens".equalsIgnoreCase(finishReason)) {
                this.truncatedByLength = true;
            }
            out.addAll(emitTerminal(finishReason));
        }
        return out;
    }

    public List<JSONObject> finish() throws JSONException {
        if (this.finished) {
            return new ArrayList<JSONObject>();
        }
        String fr = this.lastFinishReason;
        if (fr == null) {
            fr = "stop";
        }
        return emitTerminal(fr);
    }

    private List<JSONObject> emitTerminal(String finishReason) throws JSONException {
        List<JSONObject> out = new ArrayList<JSONObject>();
        if (this.finished) {
            return out;
        }
        this.finished = true;
        JSONArray parts = new JSONArray();
        for (ToolAcc acc : this.tools.values()) {
            if (!acc.name.isEmpty()) {
                String callId = acc.id.isEmpty()
                        ? PolProtocol.nextGlobalSynthId("call_pol_")
                        : acc.id;
                String origName = this.sanitizer.toOriginalName(acc.name);
                JSONObject parsedArgs = parseToolArgsSafe(acc.args.toString());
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
                .put("finishReason", mapFinishReason(finishReason))));
        if (this.promptTokens > 0 || this.completionTokens > 0) {
            chunk.put("usageMetadata", PolProtocol.buildUsage(this.promptTokens, this.completionTokens, this.cachedTokens));
        }
        out.add(chunk);
        return out;
    }

    public static JSONObject parseToolArgsSafe(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return new JSONObject();
        }
        String trim = raw.trim();
        try {
            return new JSONObject(trim);
        } catch (Exception e) {
            try {
                int start = trim.indexOf('{');
                int end = trim.lastIndexOf('}');
                if (start >= 0 && end > start) {
                    return new JSONObject(trim.substring(start, end + 1));
                }
            } catch (Exception e2) {
            }
            try {
                return new JSONObject().put("_raw_truncated_args", trim);
            } catch (JSONException e3) {
                return new JSONObject();
            }
        }
    }

    private static String mapFinishReason(String finishReason) {
        if (finishReason == null) {
            return "STOP";
        }
        String lower = finishReason.toLowerCase(Locale.ROOT);
        if ("length".equals(lower) || "max_tokens".equals(lower)) {
            return "MAX_TOKENS";
        }
        if ("content_filter".equals(lower)) {
            return "SAFETY";
        }
        return "STOP";
    }

    private static String firstNonEmpty(String... vals) {
        for (String s : vals) {
            if (s != null && !s.isEmpty()) {
                return s;
            }
        }
        return "";
    }
}
