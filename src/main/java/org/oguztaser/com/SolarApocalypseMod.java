package org.oguztaser.com;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(SolarApocalypseMod.MOD_ID)
public class SolarApocalypseMod {
    public static final String MOD_ID = "solar_apocalypse";
    private static final Logger LOGGER = LogUtils.getLogger();

    public SolarApocalypseMod() {
        // Bu eski yöntem bir uyarı verse de, modun çökmesini engeller ve en stabil yöntemdir.
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // ApocalypseManager'ı Forge'a manuel olarak tanıtarak olayları dinlemesini garantiliyoruz.
        MinecraftForge.EVENT_BUS.register(ApocalypseManager.class);
        
        // Bu sınıf içindeki olayları dinlemek için (varsa).
        MinecraftForge.EVENT_BUS.register(this);

        LOGGER.info("Gunes Kiyameti modu basariyla yuklendi!");
    }
}
