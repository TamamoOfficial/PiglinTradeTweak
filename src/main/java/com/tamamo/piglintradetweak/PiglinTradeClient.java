package com.tamamo.piglintradetweak;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client half: adds a "Config" button for this mod in the mod list.
 *
 * <p>NeoForge's built-in {@link ConfigurationScreen} renders any {@code ModConfigSpec} automatically and
 * writes changes through {@code ConfigValue#set(...)}, which the runtime reads on next use - the same hot
 * path the file watcher takes. Separated into its own {@code @Mod} so the server never loads client classes.</p>
 */
@Mod(value = PiglinTradeTweak.MOD_ID, dist = Dist.CLIENT)
public final class PiglinTradeClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(PiglinTradeTweak.MOD_ID + "/client");

    public PiglinTradeClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                (mod, parent) -> new ConfigurationScreen(mod, parent));
        LOGGER.debug("Registered in-game config screen");
    }
}
