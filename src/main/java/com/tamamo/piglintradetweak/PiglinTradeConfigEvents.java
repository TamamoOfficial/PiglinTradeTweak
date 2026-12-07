package com.tamamo.piglintradetweak;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;

/**
 * Logs every config load/reload so the console shows which values took effect.
 *
 * <p>Reloads themselves are triggered by NeoForge: either by its built-in file watcher when the TOML changes
 * on disk, by {@code /reload} on a server, or by the in-game config screen writing a value. All of those end
 * up in {@link ModConfigEvent.Reloading}, which is what this listens to.</p>
 */
@EventBusSubscriber(modid = PiglinTradeTweak.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class PiglinTradeConfigEvents {
    private PiglinTradeConfigEvents() {}

    @SubscribeEvent
    public static void onLoading(ModConfigEvent.Loading event) {
        if (!isOurs(event)) {
            return;
        }

        PiglinTradeConfig.markLoaded();
        PiglinTradeConfigWatcher.announce("loaded");
    }

    @SubscribeEvent
    public static void onReloading(ModConfigEvent.Reloading event) {
        if (!isOurs(event)) {
            return;
        }

        PiglinTradeConfig.markLoaded();
        PiglinTradeConfigWatcher.announce("reloaded");
    }

    private static boolean isOurs(ModConfigEvent event) {
        String modId = event.getConfig().getModId();
        return PiglinTradeTweak.MOD_ID.equals(modId);
    }
}
