package app.dailycare;

import android.app.*;import android.content.*;import android.content.pm.ServiceInfo;import android.os.*;import org.json.*;import java.util.*;

/** One alarm surface, with a queue for simultaneous routines. The service is the
 * sole sound owner; opening an alarm screen never restarts its one-minute timer. */
public class RingService extends Service {
    static final String ACTION_START="app.dailycare.RING_START";
    static final int NOTIF_ID=1001;
    static final long CAP_MS=ReminderActions.RING_MS;
    private static RingService instance;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final LinkedHashMap<String,JSONObject> queue=new LinkedHashMap<>();
    private String currentKey="";
    private PowerManager.WakeLock ringWake;
    private void releaseWake(){try{if(ringWake!=null&&ringWake.isHeld())ringWake.release();}catch(Throwable ignored){}ringWake=null;}
    private final Runnable timeout=()->{
        String key=currentKey;
        try{if(!ReminderActions.apply(this,key,"auto",null))resolved(key);}
        catch(Throwable e){RingSound.stop();resolved(key);Reminders.error(this,"Automatic snooze could not be saved. Open Remibuds to review.");}
    };
    static boolean capElapsed(long start,long now){return now-start>=CAP_MS;}
    static boolean start(Context c,JSONObject e){try{
        Intent i=new Intent(c,RingService.class).setAction(ACTION_START).putExtra("entry",e.toString());
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);return true;
    }catch(Throwable e2){Reminders.recordRingServiceFailure(c,e2);return false;}}
    static void resolved(String key){RingService service=instance;if(service!=null)service.handler.post(()->{
        service.queue.remove(key);
        if(key.equals(service.currentKey)){service.handler.removeCallbacks(service.timeout);RingSound.stopIfOwned(RingSound.OWNER_SERVICE);service.currentKey="";service.next();}
    });}
    static void stopIfShowing(Context c,String key){resolved(key);}
    static void stop(Context c,boolean keep){RingService service=instance;if(service!=null)service.handler.post(()->{service.queue.clear();service.currentKey="";RingSound.stopIfOwned(RingSound.OWNER_SERVICE);service.stopSelf();});}
    @Override public void onCreate(){super.onCreate();instance=this;}
    @Override public int onStartCommand(Intent intent,int flags,int startId){try{
        JSONObject e=new JSONObject(intent==null?"{}":intent.getStringExtra("entry"));String key=e.optString("key");if(key.isEmpty()){stopSelf();return START_NOT_STICKY;}
        // Rehydrate unresolved entries if Android restarted our process between alarms.
        JSONObject shown=new JSONObject(getSharedPreferences(Reminders.PREF,0).getString("shown","{}"));
        for(Iterator<String> it=shown.keys();it.hasNext();){String k=it.next();JSONObject other=shown.getJSONObject(k);if(other.optBoolean("ring")&&System.currentTimeMillis()-other.optLong("at")<86400000L)queue.put(k,other);}
        queue.put(key,e);
        if(currentKey.isEmpty())next();
    }catch(Throwable e){failed(e);}return START_NOT_STICKY;}
    private void next(){try{
        if(queue.isEmpty()){releaseWake();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return;}
        JSONObject e=queue.values().iterator().next();currentKey=e.getString("key");
        Notification n=Reminders.buildNotification(this,e,true);
        if(Build.VERSION.SDK_INT>=29)startForeground(NOTIF_ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(NOTIF_ID,n);
        releaseWake();ringWake=((PowerManager)getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Remibuds:alarmMinute");ringWake.acquire(CAP_MS+10_000L);
        RingSound.play(this,Reminders.state(this),RingSound.OWNER_SERVICE);
        handler.removeCallbacks(timeout);handler.postDelayed(timeout,CAP_MS);
    }catch(Throwable e){failed(e);}}
    private void failed(Throwable error){
        Reminders.recordRingServiceFailure(this,error);handler.removeCallbacks(timeout);releaseWake();RingSound.stopIfOwned(RingSound.OWNER_SERVICE);
        for(JSONObject pending:queue.values())try{Reminders.fallback(this,pending);}catch(Throwable ignored){}
        queue.clear();currentKey="";stopSelf();
    }
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);releaseWake();RingSound.stopIfOwned(RingSound.OWNER_SERVICE);try{stopForeground(STOP_FOREGROUND_REMOVE);}catch(Throwable ignored){}if(instance==this)instance=null;super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
