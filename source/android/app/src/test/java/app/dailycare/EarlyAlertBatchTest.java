package app.dailycare;
import org.junit.Test;import static org.junit.Assert.*;import org.json.*;import java.util.*;
public class EarlyAlertBatchTest {
 @Test public void equalTimeAlertsAreReturnedTogether()throws Exception{JSONObject s=new PlanTest().state();s.put("groups",new JSONArray());JSONObject first=EarlyAlerts.nextEarly(s,new PlanTest().morning()-86400000L);assertNotNull(first);JSONArray all=first.getJSONArray("simultaneous");for(int i=0;i<all.length();i++)assertEquals(first.getLong("at"),all.getJSONObject(i).getLong("at"));boolean found=false;long now=new PlanTest().morning()-86400000L;for(int i=0;i<20;i++){JSONObject next=EarlyAlerts.nextEarly(s,now);if(next.getJSONArray("simultaneous").length()>=2){found=true;break;}now=next.getLong("at");}assertTrue("Both routines must survive a shared early-alert timestamp",found);}
 @Test public void randomExtraNeverDuplicatesMandatoryLead(){for(int i=0;i<100000;i++){int lead=EarlyAlerts.randomExtraLead("slot"+i);assertTrue(lead>=5&&lead<=1440);assertTrue(lead!=30&&lead!=60&&lead!=1440);}}
}
