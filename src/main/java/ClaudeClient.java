import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class ClaudeClient {
    private static final String API_URL = "https://api.anthropic.com/v1/messages";
    private static final String MODEL = "claude-haiku-5-5";
    private static final String SYSTEM_PROMPT =
            "あなたは音声で会話するアシスタントです。話し言葉のタメ口で、2〜3文の短さで答えてください。"
            + "箇条書きや記号、絵文字は使わないでください。";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();
    private final ArrayNode history = mapper.createArrayNode(); // 会話の履歴
    private final String apiKey;

    public ClaudeClient() {
        apiKey = System.getenv("ANTHROPIC_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("環境変数 ANTHROPIC_API_KEY が見つかりません");
        }
    }

    public String ask(String userText) throws Exception {
        history.addObject().put("role", "user").put("content", userText);

        ObjectNode body = mapper.createObjectNode();
        body.put("model", MODEL);
        body.put("max_tokens", 300);
        body.put("system", SYSTEM_PROMPT);
        body.set("messages", history);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() != 200) {
            throw new RuntimeException("Claude API 失敗: " + res.statusCode() + " " + res.body());
        }

        // 返ってきたJSONから、文章の部分だけ取り出す
        JsonNode json = mapper.readTree(res.body());
        StringBuilder reply = new StringBuilder();
        for (JsonNode block : json.path("content")) {
            if ("text".equals(block.path("type").asText())) {
                reply.append(block.path("text").asText());
            }
        }

        history.addObject().put("role", "assistant").put("content", reply.toString());
        return reply.toString();
    }
}