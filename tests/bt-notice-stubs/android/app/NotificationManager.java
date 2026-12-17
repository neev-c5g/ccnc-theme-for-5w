package android.app; public class NotificationManager { public volatile int posts; public volatile Notification last; public void notify(String tag,int id,Notification item){posts++;last=item;} }
