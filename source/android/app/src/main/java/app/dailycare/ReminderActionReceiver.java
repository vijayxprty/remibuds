package app.dailycare;
import android.content.*;
/** Buttons execute here, not through an activity or WebView. */
public class ReminderActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        try{if(i!=null)ReminderActions.apply(c,i.getStringExtra("key"),i.getStringExtra("action"),null);}
        catch(Throwable e){CrashReports.record(c,"reminder action",e);Reminders.error(c,"Could not save this action. Open Remibuds to try again.");}
    }
}
