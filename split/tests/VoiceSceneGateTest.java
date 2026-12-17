package kr.blackr.split.hook;

/** Replays the voice scene orders seen in the car logs (2026-12-16) through VoiceSceneGate. */
public final class VoiceSceneGateTest {
    static void require(boolean v,String why){if(!v)throw new AssertionError(why);}
    /** Returns, per scene, C (custom look) or S (stock). */
    static String run(String... scenes){
        VoiceSceneGate g=new VoiceSceneGate();StringBuilder out=new StringBuilder();
        for(String s:scenes){g.scene(s);out.append(g.stock()?'S':'C');}
        return out.toString();
    }
    public static void main(String[] a){
        // 23:13:56 "a single-result place": the route list must be stock.
        require(run("Scene_MAINMENU","Scene_PARTIAL_RESULT","Scene_NAVI_WAY_SELECT").equals("CCS"),"route list stock");
        // Place search list then "이 장소로 안내할까요?".
        require(run("Scene_MAINMENU","Scene_PARTIAL_RESULT","Scene_NAVI_LIST","Scene_NAVI_SELECT").equals("CCSS"),"list and guidance question stock");
        require(run("Scene_MAINMENU","Scene_PARTIAL_RESULT","Scene_NAVI_SELECT").equals("CCS"),"guidance question stock");
        // "이전" from the list back to the main scene: stays stock (no second voice UI over the stock one).
        require(run("Scene_MAINMENU","Scene_PARTIAL_RESULT","Scene_NAVI_LIST","Scene_MAINMENU","Scene_PARTIAL_RESULT","Scene_NAVI_LIST").equals("CCSSSS"),"back keeps stock");
        // Plain listening (weather, a command): custom the whole time.
        require(run("Scene_MAINMENU","Scene_PARTIAL_RESULT","Scene_MAINMENU","Scene_PARTIAL_RESULT").equals("CCCC"),"listening stays custom");
        // Server search screen counts as a result screen.
        require(run("Scene_LOCAL_VR_NAVI_FIND_SERVER","Scene_PARTIAL_RESULT").equals("SS"),"search screen stock");
        // Non-scene fragments are ignored.
        require(run("Scene_MAINMENU",null,"other").equals("CCC"),"non-scene ignored");
        // Each voice session is a new activity, so a new gate: the next session starts custom again.
        require(run("Scene_MAINMENU").equals("C"),"new session custom");
        System.out.println("VoiceSceneGateTest passed");
    }
}
