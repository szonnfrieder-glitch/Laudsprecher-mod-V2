package de.speaker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

public class SpeakerClient implements ClientModInitializer {
    private Config config;
    private Spotify spotify;
    private BlockPos activeDesk;   // Pult, das gerade spielt
    private BlockPos selectedDesk; // Pult zum Koppeln
    private Level activeLevel, selectedLevel;
    private int ticks, lastVolume = -1;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        spotify = new Spotify(text -> {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> message(text));
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Spotify.equalizer(0, 0));

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos().immutable();
            BlockState state = level.getBlockState(pos);
            boolean isDesk = state.is(SpeakerMod.DESK);
            boolean isSpeaker = state.is(SpeakerMod.SPEAKER);
            if (!isDesk && !isSpeaker) return InteractionResult.PASS;

            if (player.getMainHandItem().is(SpeakerMod.CABLE)) {
                if (isDesk) {
                    selectedDesk = main(pos, state);
                    selectedLevel = level;
                    message("Pult gewaehlt. Jetzt Lautsprecher anklicken.");
                } else if (selectedDesk == null || selectedLevel != level) {
                    message("Klicke zuerst das DJ-Pult an.");
                } else {
                    Config.Desk desk = desk(level, selectedDesk);
                    if (desk.speakers.remove(pos.asLong())) {
                        message("Lautsprecher getrennt.");
                    } else {
                        desk.speakers.add(pos.asLong());
                        message("Lautsprecher gekoppelt (" + desk.speakers.size() + ").");
                    }
                    config.save();
                }
                return InteractionResult.SUCCESS;
            }
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;

            if (isDesk) {
                activeDesk = main(pos, state);
                activeLevel = level;
                lastVolume = -1;
                Minecraft.getInstance().gui.setScreen(new DeskScreen(config, desk(level, activeDesk), spotify));
            } else if (player.isSecondaryUseActive()) {
                spotify.next();
            } else {
                spotify.toggle();
            }
            return InteractionResult.SUCCESS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (activeDesk == null || ++ticks % 10 != 0) return;
            if (mc.player == null || mc.level != activeLevel
                    || (mc.level.isLoaded(activeDesk) && !mc.level.getBlockState(activeDesk).is(SpeakerMod.DESK))) {
                activeDesk = null;
                spotify.pause();
                spotify.volume(100);
                Spotify.equalizer(0, 0);
                return;
            }
            Config.Desk desk = desk(mc.level, activeDesk);
            // Abstand zum naechsten gekoppelten Lautsprecher, ohne Kopplung zum Pult
            double nearest = Double.MAX_VALUE;
            for (long packed : desk.speakers) {
                BlockPos p = BlockPos.of(packed);
                if (mc.level.isLoaded(p) && !mc.level.getBlockState(p).is(SpeakerMod.SPEAKER)) continue;
                nearest = Math.min(nearest, distance(mc, p));
            }
            if (nearest == Double.MAX_VALUE) nearest = distance(mc, activeDesk);
            int volume = (int) Math.round(desk.volume * Math.max(0, 1 - nearest / desk.range));
            if (Math.abs(volume - lastVolume) >= 2 || (volume == 0 && lastVolume != 0)) {
                lastVolume = volume;
                spotify.volume(volume);
            }
        });
    }

    private static double distance(Minecraft mc, BlockPos p) {
        double dx = mc.player.getX() - (p.getX() + 0.5);
        double dy = mc.player.getY() - (p.getY() + 0.5);
        double dz = mc.player.getZ() - (p.getZ() + 0.5);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Ein Doppelpult hat nur eine Einstellung: die der LEFT-Haelfte. */
    private static BlockPos main(BlockPos pos, BlockState state) {
        return state.getValue(DeskBlock.PART) == ChestType.RIGHT
                ? pos.relative(DeskBlock.partnerDirection(state)) : pos;
    }

    private Config.Desk desk(Level level, BlockPos pos) {
        return config.desks.computeIfAbsent(level.dimension() + "|" + pos.asLong(), k -> new Config.Desk());
    }

    private static void message(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[DJ] " + text));
    }
}
