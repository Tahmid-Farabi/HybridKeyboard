package android.os;
public class Handler { public Handler(){} public Handler(Looper l){} public void handleMessage(Message m){} public boolean sendMessageDelayed(Message m,long d){return true;} public void removeMessages(int w,Object o){} public boolean post(Runnable r){return true;} public boolean postDelayed(Runnable r,long d){return true;} public void removeCallbacks(Runnable r){} }
