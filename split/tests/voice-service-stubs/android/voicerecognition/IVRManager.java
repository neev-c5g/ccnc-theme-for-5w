package android.voicerecognition;
import android.os.IBinder;
public interface IVRManager {
 int getVRStatus()throws Exception;
 final class Stub {public static IVRManager current;public static IVRManager asInterface(IBinder binder){return current;}}
}
