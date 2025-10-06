package org.oguztaser.com;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SolarApocalypseMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        // ApocalypseManager'dan mevcut kıyamet seviyesini alıyoruz.
        int level = ApocalypseManager.getApocalypseLevel();
        if (level <= 0) {
            return;
        }

        float red = event.getRed();
        float green = event.getGreen();
        float blue = event.getBlue();

        // 10. seviyede tam kırmızıya ulaşsın.
        float lerpFactor = Math.min(level / 10.0F, 1.0F); 

        // Hedef renk: Kan kırmızısı
        red += (1.0F - red) * lerpFactor;
        green -= (green - 0.1F) * lerpFactor;
        blue -= (blue - 0.1F) * lerpFactor;

        event.setRed(red);
        event.setGreen(green);
        event.setBlue(blue);
    }
}
