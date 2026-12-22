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

public class VoicevoxSpeaker {
    private static final String BASE = "http://localhost:50021";
    private final HttpClient http = HttpClient.newHttpClient();
    private final int speakerId;

    public VoicevoxSpeaker(int speakerId) {
        this.speakerId = speakerId;
    }

    public void speak(String text) throws Exception {
        // 1. 読み方のデータ（JSON）を作ってもらう
        String q = URLEncoder.encode(text, StandardCharsets.UTF_8);
        HttpRequest queryReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/audio_query?text=" + q + "&speaker=" + speakerId))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        HttpResponse<String> queryRes = http.send(queryReq, HttpResponse.BodyHandlers.ofString());
        if (queryRes.statusCode() != 200) {
            throw new RuntimeException("audio_query 失敗: " + queryRes.statusCode());
        }

        // 2. 音声（WAV）にしてもらう
        HttpRequest synthReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/synthesis?speaker=" + speakerId))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(queryRes.body(), StandardCharsets.UTF_8))
                .build();
        HttpResponse<byte[]> synthRes = http.send(synthReq, HttpResponse.BodyHandlers.ofByteArray());
        if (synthRes.statusCode() != 200) {
            throw new RuntimeException("synthesis 失敗: " + synthRes.statusCode());
        }

        // 3. 再生して、終わるまで待つ
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(synthRes.body()))) {
            Clip clip = AudioSystem.getClip();
            clip.open(in);
            clip.start();
            Thread.sleep(clip.getMicrosecondLength() / 1000 + 300);
            clip.close();
        }
    }
}