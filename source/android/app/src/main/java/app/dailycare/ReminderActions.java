package app.dailycare;

import android.content.*;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;

/** Durable native actions shared by notification buttons and the alarm screen.
 * The native revision prevents an already-open WebView overwriting background actions. */
public final class ReminderActions {
    static final String CHANGED="app.dailycare.STATE_CHANGED";
    static final long RING_MS=60_000L;
    static final int MAX_AUTO_SNOOZES=3;
    static JSONObject snapshot(Context c)throws Exception{
        synchronized(Reminders.class){SharedPreferences p=c.getSharedPreferences(Reminders.PREF,0);
            return new JSONObject().put("state",p.contains("state")?Reminders.state(c):JSONObject.NULL).put("revision",p.getLong("revision",0));}
    }
    static JSONObject commitWeb(Context c,String json,long expected)throws Exception{
        synchronized(Reminders.class){SharedPreferences p=c.getSharedPreferences(Reminders.PREF,0);
            if(p.getLong("revision",0)!=expected)return snapshot(c).put("ok",false).put("conflict",true);
            JSONObject s=new JSONObject(json);persist(c,s);Reminders.refresh(c,true);return snapshot(c).put("ok",true);}
    }
    static void persist(Context c,JSONObject s)throws Exception{
        SharedPreferences p=c.getSharedPreferences(Reminders.PREF,0);
        Reminders.write(c,p.edit().putString("state",s.toString()).putLong("revision",p.getLong("revision",0)+1));
    }
    static String instant(long at){SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US);f.setTimeZone(TimeZone.getTimeZone("UTC"));return f.format(new Date(at));}
    static int snoozeMinutes(JSONObject s){int n=s.optJSONObject("settings")==null?15:s.optJSONObject("settings").optInt("snooze",15);return n==5||n==10||n==15||n==30||n==60?n:15;}
    static JSONObject object(JSONObject s,String field)throws Exception{JSONObject o=s.optJSONObject(field);if(o==null){o=new JSONObject();s.put(field,o);}return o;}
    static JSONObject shown(Context c,String key)throws Exception{return new JSONObject(c.getSharedPreferences(Reminders.PREF,0).getString("shown","{}")).optJSONObject(key);}
    static JSONObject routine(JSONObject s,String rid)throws Exception{JSONArray rs=s.getJSONArray("routines");for(int i=0;i<rs.length();i++){JSONObject r=rs.getJSONObject(i);if(rid.equals(r.optString("id")))return r;}return null;}
    /** Apply only live, shown occurrences. Stale/repeated buttons are harmless. */
    static boolean apply(Context c,String key,String action,String member)throws Exception{
        synchronized(Reminders.class){
            JSONObject e=shown(c,key);if(e==null)return false;
            JSONObject s=Reminders.state(c);boolean changed=mutate(s,e,action,member,System.currentTimeMillis());
            if(!changed)return false;
            persist(c,s);
            // Save succeeds before any sound/notification is dismissed.
            boolean partial="record".equals(action)&&e.optJSONArray("occurrences")!=null&&e.getJSONArray("occurrences").length()>1;
            if(partial){Set<String> complete=Plan.complete(s);for(int n=0;n<e.getJSONArray("occurrences").length();n++)if(!complete.contains(e.getJSONArray("occurrences").getString(n))){Reminders.refresh(c,true);c.sendBroadcast(new Intent(CHANGED).setPackage(c.getPackageName()));return true;}}
            clearShown(c,key);
            RingService.resolved(key);
            c.getSystemService(android.app.NotificationManager.class).cancel(key,0);
            Reminders.refresh(c,true);
            c.sendBroadcast(new Intent(CHANGED).setPackage(c.getPackageName()));
            return true;
        }
    }
    static boolean mutate(JSONObject s,JSONObject e,String action,String member,long now)throws Exception{
        String key=e.optString("key");JSONArray members=e.optJSONArray("occurrences");
        if(members==null||members.length()==0)return false;
        Set<String> done=Plan.complete(s);List<String> live=new ArrayList<>();
        for(int i=0;i<members.length();i++){
            String k=members.getString(i);if(done.contains(k))continue;
            if(members.length()>1&&s.optJSONObject("snoozes")!=null&&s.getJSONObject("snoozes").optLong(k,0)>now)continue;
            if(member!=null&&!member.isEmpty()&&!member.equals(k))continue;
            if(k.startsWith("__water__|")){if(!WaterCare.recorded(s,k)&&WaterCare.enabled(s)&&WaterCare.total(s,k.split("\\|")[1])<WaterCare.goal(s))live.add(k);continue;}
            String[] p=k.split("\\|");if(p.length!=3)continue;JSONObject r=routine(s,p[0]);
            if(r!=null&&!r.optBoolean("archived")&&r.optBoolean("remind",true))live.add(k);
        }
        if(live.isEmpty())return false;
        // A shared alarm requires explicit member choices; never mass-record medicines.
        if("record".equals(action)&&members.length()>1&&(member==null||member.isEmpty()))return false;
        if("record".equals(action)){
            JSONArray logs=s.getJSONArray("logs");
            for(String k:live){String[] p=k.split("\\|");
                if("__water__".equals(p[0])){WaterCare.record(s,WaterCare.cup(s),now,k);object(s,"snoozes").remove(k);object(s,"autoSnoozes").remove(k);continue;}
                JSONObject r=Plan.snapshot(routine(s,p[0]),p[1]);int target=r.optJSONArray("times")==null?1:r.getJSONArray("times").length();
                logs.put(new JSONObject().put("id",UUID.randomUUID().toString()).put("key",k).put("routineId",p[0]).put("name",r.optString("name")).put("type",r.optString("type")).put("amount",r.opt("amount")==null?"":r.opt("amount")).put("date",p[1]).put("scheduled",p[2]).put("status","recorded").put("reported",instant(now)).put("created",instant(now)).put("targetCount",target).put("source","notification"));
                object(s,"snoozes").remove(k);object(s,"autoSnoozes").remove(k);
            }
        }else if("snooze".equals(action)||"auto".equals(action)){
            JSONObject counts=object(s,"autoSnoozes");int count=counts.optInt(key,0);
            if("auto".equals(action)&&count>=MAX_AUTO_SNOOZES)return true; // silence, never claim completion
            if("auto".equals(action))counts.put(key,count+1);else counts.remove(key);
            for(String k:live)object(s,"snoozes").put(k,now+snoozeMinutes(s)*60_000L);
        }else if(!"dismiss".equals(action))return false;
        return true;
    }
    static void clearShown(Context c,String key)throws Exception{
        SharedPreferences p=c.getSharedPreferences(Reminders.PREF,0);JSONObject shown=new JSONObject(p.getString("shown","{}"));shown.remove(key);Reminders.write(c,p.edit().putString("shown",shown.toString()));
    }
    static String label(JSONObject e){String t=e.optString("type");if("water".equals(t))return "Record drink";if("cream".equals(t)||"gel".equals(t)||"patch".equals(t))return "Mark applied";if("injection".equals(t)||"drops".equals(t)||"spray".equals(t)||"inhaler".equals(t))return "Record use";if(Arrays.asList("tablet","capsule","liquid","other").contains(t))return "Mark taken";return "Mark done";}
}
