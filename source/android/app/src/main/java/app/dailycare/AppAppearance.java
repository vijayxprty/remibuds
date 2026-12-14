package app.dailycare;
import android.content.Context;import android.content.res.Configuration;import org.json.JSONObject;
/** Shared appearance policy for the WebView and the native alarm surface. */
final class AppAppearance {
 static boolean systemNight(Context c){return (c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
 static boolean resolve(String mode,boolean system){return "night".equals(mode)||!"day".equals(mode)&&system;}
 static boolean night(Context c){String mode="system";try{JSONObject settings=Reminders.state(c).optJSONObject("settings");if(settings!=null)mode=settings.optString("appearance","system");}catch(Exception ignored){}return resolve(mode,systemNight(c));}
 static int background(boolean night){return night?0xff101f2c:0xfff2f7fa;}
}
