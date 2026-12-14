package app.dailycare;
import org.junit.Test;import static org.junit.Assert.*;
public class RestoreActionTest {
 @Test public void rearmOnlyForExpectedSystemEvents(){assertTrue(RestoreReceiver.restores("android.intent.action.BOOT_COMPLETED"));assertTrue(RestoreReceiver.restores("android.intent.action.MY_PACKAGE_REPLACED"));assertTrue(RestoreReceiver.restores("android.intent.action.TIME_SET"));assertTrue(RestoreReceiver.restores("android.intent.action.TIMEZONE_CHANGED"));assertTrue(RestoreReceiver.restores("android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"));assertFalse(RestoreReceiver.restores(null));assertFalse(RestoreReceiver.restores("unrelated.action"));}
}
