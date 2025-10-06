package org.oguztaser.com;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ApocalypseManager {

    private static int apocalypseTimer = 0;
    private static int apocalypseLevel = 0;
    private static final int TIME_PER_LEVEL = 20 * 60 * 1; // Her seviye 5 dakika

    // --- YENİ SÜPERNOVA DEĞİŞKENLERİ ---
    private static boolean supernovaActive = false;
    private static BlockPos supernovaCenter = null;
    private static int currentY = 0;
    private static final int SUPERNOVA_RADIUS = 128; // Patlama yarıçapı (128 blok = 8 chunk)

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
            if (overworld == null) {
                return;
            }

            // --- YENİ: Ağır çekim yıkım aktifse, onu işle ---
            if (supernovaActive) {
                processSupernovaDestruction(overworld);
            }

            apocalypseTimer++;

            if (apocalypseTimer >= TIME_PER_LEVEL) {
                apocalypseTimer = 0;
                apocalypseLevel++;
                announceApocalypseLevel(event.getServer());

                if (apocalypseLevel > 13) {
                    resetApocalypse(event.getServer());
                }
            }
            
            applyApocalypseEffects(overworld);
        }
    }

    private static void applyApocalypseEffects(ServerLevel world) {
        if (apocalypseLevel <= 0) return;
        if (supernovaActive) return; // Yıkım sırasında diğer efektleri durdur

        for (ServerPlayer player : world.players()) {
            if (apocalypseLevel >= 1 && world.getGameTime() % 100 == 0) {
                player.getFoodData().addExhaustion(2.0F);
            }
            if (apocalypseLevel >= 4 && world.isDay() && world.canSeeSky(player.blockPosition())) {
                player.setSecondsOnFire(2);
            }
        }

        if (world.getGameTime() % 20 == 0) {
            for (ServerPlayer player : world.players()) {
                applyWorldEffectsAroundPlayer(player, world);
            }
        }
        
        if (apocalypseLevel >= 13 && apocalypseTimer == 1) {
            // Süpernovayı anında patlatmak yerine, ağır çekim yıkımı BAŞLAT
            triggerSupernova(world);
        }
    }

    // --- YENİ: Ağır çekim yıkımı işleyen metot ---
    private static void processSupernovaDestruction(ServerLevel world) {
        if (currentY < world.getMinBuildHeight()) {
            supernovaActive = false; // Yıkım tamamlandı
            System.out.println("Supernova destruction complete.");
            return;
        }

        System.out.println("Destroying layer Y: " + currentY);
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

        int startX = supernovaCenter.getX() - SUPERNOVA_RADIUS;
        int endX = supernovaCenter.getX() + SUPERNOVA_RADIUS;
        int startZ = supernovaCenter.getZ() - SUPERNOVA_RADIUS;
        int endZ = supernovaCenter.getZ() + SUPERNOVA_RADIUS;

        // Her tick'te bir katmanı tamamen yok et
        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                mutablePos.set(x, currentY, z);
                // Sadece hava bloğu olmayanları sil (performans için)
                if (!world.getBlockState(mutablePos).isAir()) {
                    world.setBlock(mutablePos, Blocks.AIR.defaultBlockState(), 2 | 16); // Bayraklar hızlı blok güncellemesi için
                }
            }
        }
        currentY--; // Bir sonraki katmana geç
    }

    // --- DEĞİŞTİRİLDİ: Süpernova metodu artık yıkımı başlatıyor ---
    private static void triggerSupernova(ServerLevel world) {
        // Sadece bir oyuncu varsa onun pozisyonunu merkez al, yoksa dünyanın merkezini
        supernovaCenter = world.players().isEmpty() ? new BlockPos(0, 0, 0) : world.players().get(0).blockPosition();
        
        // Yıkıma en üstten başla
        currentY = world.getMaxBuildHeight() - 1;
        supernovaActive = true;
        
        // Anında patlama yerine sadece dünyayı karart
        world.getServer().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, world.getServer());
        world.setDayTime(18000);

        Component message = Component.literal("Gunes coktu... Yeryuzu parcalaniyor!");
        world.getServer().getPlayerList().broadcastSystemMessage(message, false);
    }
    
    // --- Diğer metotlar değişmedi ---
    private static void applyWorldEffectsAroundPlayer(ServerPlayer player, ServerLevel world) {
        if (apocalypseLevel < 2) return;
        RandomSource random = world.getRandom();
        BlockPos center = player.blockPosition();
        int radius = 24;
        for (int i = 0; i < 20; i++) { 
            BlockPos currentPos = center.offset(random.nextInt(radius * 2) - radius, random.nextInt(radius) - (radius/2), random.nextInt(radius * 2) - radius);
            BlockState currentState = world.getBlockState(currentPos);
            if (currentState.isAir()) continue;
            if (apocalypseLevel >= 2 && (currentState.is(BlockTags.LEAVES) || currentState.is(Blocks.WATER))) world.setBlock(currentPos, Blocks.AIR.defaultBlockState(), 3);
            if (apocalypseLevel >= 3 && currentState.is(Blocks.GRASS_BLOCK)) {
                 world.setBlock(currentPos, Blocks.DIRT.defaultBlockState(), 3);
                 BlockPos firePos = currentPos.above();
                 if (world.getBlockState(firePos).isAir()) world.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
            }
            if (apocalypseLevel >= 6 && currentState.is(Blocks.STONE)) world.setBlock(currentPos, Blocks.NETHERRACK.defaultBlockState(), 3);
        }
    }

    private static void announceApocalypseLevel(MinecraftServer server) {
        Component message = Component.literal("Gunes Kiyameti Seviye " + apocalypseLevel + " basladi!");
        server.getPlayerList().broadcastSystemMessage(message, false);
    }
    
    private static void resetApocalypse(MinecraftServer server) {
        supernovaActive = false; // Reset sırasında yıkımı da durdur
        apocalypseLevel = 0;
        apocalypseTimer = 0;
        Component message = Component.literal("Dayandin ve kazandin! Ama kiyamet yeniden basliyor...");
        server.getPlayerList().broadcastSystemMessage(message, false);
    }
    
    public static int getApocalypseLevel() {
        return apocalypseLevel;
    }
}

