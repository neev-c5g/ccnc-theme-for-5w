package splitbar;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.nio.charset.Charset;
import org.json.JSONObject;

/** HMG registration is a candidate hint; it does not prove hooks or a visible bar. */
public final class ThemeModStatusReader {
    public enum State { ENABLED, DISABLED_OR_ABSENT, UNKNOWN }
    private static final int LIMIT=131072;
    private static final String STATE_FILE="/data/hmgapi/public/state.json";
    private static final String MOD_ID="new-gen-theme-for-5w";
    private ThemeModStatusReader() {}
    public static State read(){return inspect(false);}
    public static boolean installed(){return inspect(true)==State.ENABLED;}
    private static State inspect(boolean presenceOnly) {
        try {
            FileInputStream input=new FileInputStream(STATE_FILE);
            try {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] chunk=new byte[4096];int n;
                while((n=input.read(chunk))!=-1){if(bytes.size()+n>LIMIT)return State.UNKNOWN;bytes.write(chunk,0,n);}
                String json=new String(bytes.toByteArray(),Charset.forName("UTF-8"));
                if(presenceOnly){
                    JSONObject mods=new JSONObject(json).optJSONObject("mods");
                    return mods!=null&&mods.optJSONObject(MOD_ID)!=null?State.ENABLED:State.DISABLED_OR_ABSENT;
                }
                return parse(json);
            } finally {input.close();}
        }catch(Exception ignored){return State.UNKNOWN;}catch(LinkageError ignored){return State.UNKNOWN;}
    }
    public static State parse(String json) {
        try {
            if(json==null||json.length()>LIMIT)return State.UNKNOWN;
            JSONObject mods=new JSONObject(json).optJSONObject("mods");if(mods==null)return State.UNKNOWN;
            if(!mods.has(MOD_ID))return State.DISABLED_OR_ABSENT;
            JSONObject mod=mods.optJSONObject(MOD_ID);if(mod==null)return State.UNKNOWN;
            Object enabled=mod.opt("enabled");
            if(Boolean.TRUE.equals(enabled))return State.ENABLED;
            if(Boolean.FALSE.equals(enabled))return State.DISABLED_OR_ABSENT;
            return State.UNKNOWN;
        }catch(Exception ignored){return State.UNKNOWN;}
    }
}
