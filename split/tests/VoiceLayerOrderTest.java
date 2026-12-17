import java.util.*;

/**
 * Android 4.4 WindowManagerService.assignLayersLocked, bottom to top: a window whose base layer equals the
 * running base gets +5, any other base restarts the count. Car dumps 2026-12-17 00:01 (no mod) and 00:08 (mod):
 * the theme bar (TYPE_SYSTEM_ALERT, base 171000) between the navi and the voice window restarted the app count,
 * so voice (21000/21005) landed under the opaque map (21015). Re-adding the bar puts it after the app windows.
 */
public class VoiceLayerOrderTest {
    static Map<String,Integer> assign(String[] names,int[] bases){
        Map<String,Integer> out=new LinkedHashMap<>();int curBase=0,cur=0;
        for(int i=0;i<names.length;i++){
            if(bases[i]==curBase)cur+=5; else {curBase=cur=bases[i];}
            out.put(names[i],cur);
        }
        return out;
    }
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);System.out.println("ok: "+what);}
    public static void main(String[] a){
        int APP=21000,ALERT=171000;
        // No mod (00:01): map 21015, navi 21020, voice GL 21025, voice 21030 in the car dump.
        Map<String,Integer> stock=assign(new String[]{"launcher","navi-map","navi","voice-gl","voice"},new int[]{APP,APP,APP,APP,APP});
        check(stock.get("voice-gl")>stock.get("navi-map"),"stock: voice above the map");
        // Mod, bar left in place (00:08 dump): voice 21005 under map 21015.
        Map<String,Integer> left=assign(new String[]{"launcher","nemesis","navi-map","navi","ccnc_media","voice-gl","voice"},new int[]{APP,APP,APP,APP,ALERT,APP,APP});
        check(left.get("voice-gl")==21000 && left.get("voice")==21005,"bar in between: voice restarts at 21000/21005 (as the car)");
        check(left.get("voice-gl")<left.get("navi-map"),"bar in between: voice under the map (the bug)");
        // Mod, bar re-added after voice opened: bar goes after every app window.
        Map<String,Integer> fixed=assign(new String[]{"launcher","nemesis","navi-map","navi","voice-gl","voice","ccnc_media"},new int[]{APP,APP,APP,APP,APP,APP,ALERT});
        check(fixed.get("voice-gl")>fixed.get("navi") && fixed.get("voice")>fixed.get("navi"),"bar re-added: voice above the map");
        check(fixed.get("ccnc_media")==ALERT,"bar re-added: bar still above all apps");
        System.out.println("VoiceLayerOrderTest passed");
    }
}
