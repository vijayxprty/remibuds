package app.dailycare;
import android.content.*;
public class RestoreReceiver extends BroadcastReceiver {
 static boolean restores(String action){return "android.intent.action.BOOT_COMPLETED".equals(action)||"android.intent.action.MY_PACKAGE_REPLACED".equals(action)||"android.intent.action.TIME_SET".equals(action)||"android.intent.action.TIMEZONE_CHANGED".equals(action)||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action);}
 public void onReceive(Context c,Intent i){if(i==null||!restores(i.getAction()))return;try{CrashReports.install(c);}catch(Throwable ignored){}try{Reminders.restore(c);}catch(Throwable ignored){}try{EarlyAlerts.reschedule(c);}catch(Throwable ignored){}}
}
