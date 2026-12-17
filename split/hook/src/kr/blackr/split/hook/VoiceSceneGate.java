package kr.blackr.split.hook;

/**
 * Which voice screens get the custom look (the user 2026-12-16 23:15). The stock voice app tags each screen
 * fragment "Scene_…" and makes a new VoiceHandlerActivity per voice session (car log 23:13:56 / 23:14:11).
 * Only the listening screens are custom; from the first other scene (route list, "이 장소로 안내할까요?",
 * search, …) the rest of that session is stock, also after "이전" goes back to the main scene.
 */
final class VoiceSceneGate {
    private boolean stock;
    static boolean listening(String scene){return "Scene_MAINMENU".equals(scene)||"Scene_PARTIAL_RESULT".equals(scene);}
    /** A screen fragment started. True when this one hands the session to stock. */
    boolean scene(String scene){
        if(scene==null || !scene.startsWith("Scene_") || listening(scene) || stock)return false;
        if(notice(scene)){notice=true;return false;}
        stock=true;return true;
    }
    boolean stock(){return stock;}
    /**
     * the user 2026-12-17: "지원하지 않는 기능입니다." (Scene_NO_RECOG_EXIT, car log 11:29:58) is only one sentence before
     * voice closes. It keeps the custom look (the sentence in the pill) and the ccNC bar stays.
     */
    static boolean notice(String scene){return "Scene_NO_RECOG_EXIT".equals(scene);}
    private boolean notice;
    boolean notice(){return notice && !stock;}
    /** The sentence never arrived: the stock screen shows it after all. */
    void giveToStock(){stock=true;}
}
