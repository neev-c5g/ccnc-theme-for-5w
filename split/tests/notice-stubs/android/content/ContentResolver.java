package android.content; import android.net.Uri; import android.os.Bundle;
public class ContentResolver {public volatile Bundle snapshot; public volatile Thread callThread; public Bundle call(Uri uri,String method,String arg,Bundle extras){callThread=Thread.currentThread();return snapshot;}}
