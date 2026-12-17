package android.os;
public final class ServiceManager {public static IBinder current;public static IBinder getService(String name){return "voicerecognition".equals(name)?current:null;}}
