package app.dailycare;

import android.app.*;import android.os.*;import android.content.*;import android.graphics.Color;import android.view.*;import android.widget.*;import org.json.*;

/** A native alarm surface, not the app's WebView. Actions persist and finish it. */
public class AlarmActivity extends Activity {
    private String key="";private boolean listening=false;
    private final BroadcastReceiver changes=new BroadcastReceiver(){public void onReceive(Context c,Intent i){render();}};
    @Override public void onCreate(Bundle b){super.onCreate(b);if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);key=getIntent().getStringExtra("careKey");render();}
    @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);key=i.getStringExtra("careKey");render();}
    @Override public void onStart(){super.onStart();IntentFilter f=new IntentFilter(ReminderActions.CHANGED);if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(changes,f);listening=true;render();}
    @Override public void onStop(){if(listening){unregisterReceiver(changes);listening=false;}super.onStop();}
    int dp(int n){return (int)(getResources().getDisplayMetrics().density*n);}
    TextView text(String value,int sp){TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTextColor(Color.rgb(7,60,80));t.setPadding(0,dp(12),0,dp(12));return t;}
    void button(LinearLayout l,String title,String action,String member){Button b=new Button(this);b.setText(title);b.setMinHeight(dp(56));l.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->{try{if(ReminderActions.apply(this,key,action,member)){render();}else Toast.makeText(this,"This reminder is no longer pending.",Toast.LENGTH_SHORT).show();}catch(Throwable e){Toast.makeText(this,"Could not save. Please try again.",Toast.LENGTH_LONG).show();}});}
    void render(){try{
        JSONObject e=ReminderActions.shown(this,key);if(e==null){finishAndRemoveTask();return;}
        JSONObject s=Reminders.state(this);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(255,251,242));LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(28),dp(40),dp(28),dp(28));l.setBackgroundColor(Color.rgb(255,251,242));scroll.addView(l);setContentView(scroll);
        l.addView(text("Remibuds",18));l.addView(text(e.optString("title","Reminder"),30));l.addView(text(e.optString("body"),18));
        JSONArray members=e.optJSONArray("occurrences");java.util.Set<String> done=Plan.complete(s);
        if(members!=null&&members.length()>1){for(int i=0;i<members.length();i++){String m=members.getString(i);if(done.contains(m)||s.optJSONObject("snoozes")!=null&&s.getJSONObject("snoozes").optLong(m,0)>System.currentTimeMillis())continue;JSONObject r=ReminderActions.routine(s,m.split("\\|")[0]);if(r!=null)button(l,"Record: "+r.optString("name"),"record",m);}}
        else button(l,ReminderActions.label(e),"record",null);
        button(l,"Snooze "+ReminderActions.snoozeMinutes(s)+" minutes","snooze",null);button(l,"Dismiss alarm","dismiss",null);
        l.addView(text("Rings for 1 minute, then snoozes automatically up to 3 times.",14));
    }catch(Throwable e){finishAndRemoveTask();}}
    @Override public void onBackPressed(){try{ReminderActions.apply(this,key,"dismiss",null);}catch(Throwable ignored){}finishAndRemoveTask();}
}
