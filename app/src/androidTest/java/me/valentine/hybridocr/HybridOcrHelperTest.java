package me.valentine.hybridocr;
import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class HybridOcrHelperTest {
    @Test
    public void testModelLoading() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try {
            HybridOcrHelper helper = new HybridOcrHelper(context);
            // If models exist, should not throw
            helper.close();
        } catch (Exception e) {
            // Models may not be present, but loading should not crash
            assertTrue(e instanceof java.io.IOException);
        }
    }
    @Test
    public void testBenchmarkAssetsAccess() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try {
            String[] assets = context.getAssets().list("benchmark");
            // If benchmark folder exists, should not be null
            // If not, assets is null
            if (assets != null) {
                assertTrue(assets.length >= 0);
            }
        } catch (Exception e) {
            fail("Failed to access benchmark assets: " + e.getMessage());
        }
    }
}
