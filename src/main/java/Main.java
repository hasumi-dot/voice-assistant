public class Main {
    public static void main(String[] args) throws Exception {
        ClaudeClient claude = new ClaudeClient();
        VoicevoxSpeaker speaker = new VoicevoxSpeaker(3); // 好きなキャラの番号に変えてOK

        String reply = claude.ask("こんにちは。一言で自己紹介して。");
        System.out.println("Claude: " + reply);
        speaker.speak(reply);
    }
}