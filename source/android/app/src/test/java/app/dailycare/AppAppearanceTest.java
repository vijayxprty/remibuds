package app.dailycare;
import org.junit.Test;import static org.junit.Assert.*;
public class AppAppearanceTest {
 @Test public void explicitChoiceOverridesSystem(){assertFalse(AppAppearance.resolve("day",true));assertTrue(AppAppearance.resolve("night",false));}
 @Test public void systemAndLegacyFollowDevice(){assertTrue(AppAppearance.resolve("system",true));assertFalse(AppAppearance.resolve("system",false));assertTrue(AppAppearance.resolve("unknown",true));assertFalse(AppAppearance.resolve(null,false));}
}
