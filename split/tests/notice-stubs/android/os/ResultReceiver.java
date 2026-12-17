package android.os; public class ResultReceiver {public ResultReceiver(Handler h){} public void send(int c,Bundle b){onReceiveResult(c,b);} protected void onReceiveResult(int c,Bundle b){} }
