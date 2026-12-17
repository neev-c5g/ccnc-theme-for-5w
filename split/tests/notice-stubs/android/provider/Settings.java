package android.provider; import android.content.ContentResolver;
public class Settings {public static class System {public static volatile int splitState=-1;public static int getInt(ContentResolver r,String key,int fallback){return splitState;}}}
