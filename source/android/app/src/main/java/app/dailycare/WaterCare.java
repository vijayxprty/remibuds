package app.dailycare;
import org.json.*;import java.util.*;
/** User-chosen hydration goal, never a medical prescription. Quiet scheduled water breaks. */
public final class WaterCare {
    static JSONObject prefs(JSONObject s){JSONObject h=s.optJSONObject("hydration");return h==null?new JSONObject():h;}
    static boolean enabled(JSONObject s){return prefs(s).optBoolean("enabled",false);}
    static int goal(JSONObject s){return Math.max(250,Math.min(5000,prefs(s).optInt("goalMl",2000)));}
    static int cup(JSONObject s){return Math.max(50,Math.min(1000,prefs(s).optInt("cupMl",250)));}
    static int total(JSONObject s,String date){int total=0;JSONArray logs=prefs(s).optJSONArray("entries");if(logs!=null)for(int i=0;i<logs.length();i++){JSONObject l=logs.optJSONObject(i);if(l!=null&&!l.optBoolean("undone")&&date.equals(l.optString("date")))total+=l.optInt("ml",0);}return total;}
    static boolean recorded(JSONObject s,String key){JSONArray logs=prefs(s).optJSONArray("entries");if(logs!=null)for(int i=0;i<logs.length();i++){JSONObject l=logs.optJSONObject(i);if(l!=null&&key.equals(l.optString("key"))&&!l.optBoolean("undone"))return true;}return false;}
    static void record(JSONObject s,int ml,long now,String key)throws Exception{
        JSONObject h=s.optJSONObject("hydration");if(h==null){h=new JSONObject();s.put("hydration",h);}JSONArray logs=h.optJSONArray("entries");if(logs==null){logs=new JSONArray();h.put("entries",logs);}
        for(int i=0;i<logs.length();i++)if(key.equals(logs.getJSONObject(i).optString("key")))return;
        Calendar c=Calendar.getInstance();c.setTimeInMillis(now);logs.put(new JSONObject().put("id",UUID.randomUUID().toString()).put("key",key).put("date",Plan.day(c)).put("ml",ml).put("at",ReminderActions.instant(now)));
    }
    static boolean canDeliver(JSONObject s,JSONObject e,long now){
        if(!enabled(s))return false;Calendar current=Calendar.getInstance();current.setTimeInMillis(now);String date=Plan.day(current),key=e.optString("key");String[] parts=key.split("\\|");
        int start=prefs(s).optInt("startHour",9),end=prefs(s).optInt("endHour",21),interval=Math.max(30,Math.min(180,prefs(s).optInt("intervalMinutes",60)));
        return parts.length==3&&date.equals(parts[1])&&current.get(Calendar.HOUR_OF_DAY)>=start&&current.get(Calendar.HOUR_OF_DAY)<end&&now-e.optLong("at",0)<interval*60000L&&!recorded(s,key)&&total(s,date)<goal(s);
    }
    static long notificationLifetime(JSONObject s,long now){Calendar end=Calendar.getInstance();end.setTimeInMillis(now);end.set(Calendar.HOUR_OF_DAY,Math.max(1,Math.min(24,prefs(s).optInt("endHour",21))));end.set(Calendar.MINUTE,0);end.set(Calendar.SECOND,0);end.set(Calendar.MILLISECOND,0);return Math.max(1,Math.min(end.getTimeInMillis()-now,Math.max(30,Math.min(180,prefs(s).optInt("intervalMinutes",60)))*60000L));}
    static void append(JSONObject s,long now,List<JSONObject> entries)throws Exception{
        if(!enabled(s))return;JSONObject h=prefs(s);int interval=Math.max(30,Math.min(180,h.optInt("intervalMinutes",60))),start=Math.max(0,Math.min(22,h.optInt("startHour",9))),end=Math.max(start+1,Math.min(24,h.optInt("endHour",21)));
        JSONObject snoozes=s.optJSONObject("snoozes");
        for(int d=0;d<3;d++){Calendar day=Calendar.getInstance();day.setTimeInMillis(now);day.add(Calendar.DATE,d);String date=Plan.day(day);if(total(s,date)>=goal(s))continue;
            for(int min=start*60;min<end*60;min+=interval){Calendar at=(Calendar)day.clone();at.set(Calendar.HOUR_OF_DAY,min/60);at.set(Calendar.MINUTE,min%60);at.set(Calendar.SECOND,0);at.set(Calendar.MILLISECOND,0);String time=String.format(Locale.US,"%02d:%02d",min/60,min%60),key="__water__|"+date+"|"+time;
                if(recorded(s,key))continue;long fire=snoozes==null?at.getTimeInMillis():snoozes.optLong(key,at.getTimeInMillis());if(fire<=now)continue;
                entries.add(new JSONObject().put("key",key).put("at",fire).put("title","Water break").put("body","A little sip for you and your buddy · "+total(s,date)+" / "+goal(s)+" ml recorded today.").put("type","water").put("quiet",true).put("occurrences",new JSONArray().put(key)).put("repeatMinutes",0));
            }
        }
    }
}
