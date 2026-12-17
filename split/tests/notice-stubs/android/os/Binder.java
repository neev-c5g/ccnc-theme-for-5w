package android.os;
public class Binder {private static int uid;public static int getCallingUid(){return uid;}public static void setCallingUidForTest(int value){uid=value;}}
