import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class Main {
    static final String BASE = "http://localhost:50021";
    static final int SPEAKER = 3; // 話者ID（3はずんだもん ノーマル）

    public static void main(String[] args) throws Exception {
        String text = "こんにちは。Javaから喋っています。";
        HttpClient client = HttpClient.newHttpClient();

        // 1. 文章から「読み方のデータ」（JSON）を作ってもらう
        String q = URLEncoder.encode(text, StandardCharsets.UTF_8);
        HttpRequest queryReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/audio_query?text=" + q + "&speaker=" + SPEAKER))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        HttpResponse<String> queryRes = client.send(queryReq, HttpResponse.BodyHandlers.ofString());
        if (queryRes.statusCode() != 200) {
            throw new RuntimeException("audio_query 失敗: " + queryRes.statusCode());
        }

        // 2. そのJSONを渡して、音声（WAV）にしてもらう
        HttpRequest synthReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/synthesis?speaker=" + SPEAKER))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(queryRes.body(), StandardCharsets.UTF_8))
                .build();
        HttpResponse<byte[]> synthRes = client.send(synthReq, HttpResponse.BodyHandlers.ofByteArray());
        if (synthRes.statusCode() != 200) {
            throw new RuntimeException("synthesis 失敗: " + synthRes.statusCode());
        }

        // 3. 受け取ったWAVを再生
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(synthRes.body()))) {
            Clip clip = AudioSystem.getClip();
            clip.open(in);
            clip.start();
            Thread.sleep(clip.getMicrosecondLength() / 1000 + 300);
            clip.close();
        }
    }
}