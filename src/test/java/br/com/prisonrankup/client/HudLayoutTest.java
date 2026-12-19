package br.com.prisonrankup.client;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HudLayoutTest {
    @Test void defaultFitsGameplayWithoutFollowingAnOversizedGui(){
        assertEquals(1,HudLayout.pixelScale(856,480,0));assertEquals(1,HudLayout.pixelScale(1280,720,0));assertEquals(2,HudLayout.pixelScale(1920,1080,0));
        assertTrue(HudLayout.WIDTH<856*.25);assertTrue(HudLayout.HEIGHT<480*.21);
    }
    @Test void explicitScaleStillFitsSmallerWindows(){assertEquals(1,HudLayout.pixelScale(320,240,3));assertEquals(3,HudLayout.pixelScale(1920,1080,3));}
}
