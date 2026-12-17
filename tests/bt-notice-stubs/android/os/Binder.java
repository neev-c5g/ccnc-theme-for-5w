package android.os; public class Binder {public static volatile int uid=1000,pid=123; public static int getCallingUid(){return uid;}public static int getCallingPid(){return pid;}}
