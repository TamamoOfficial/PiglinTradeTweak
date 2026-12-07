package com.tamamo.piglintradetweak;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Piglin Trade Tweak.
 *
 * <p>Three changes to vanilla piglin bartering:</p>
 * <ol>
 *   <li>Baby piglins never pick up gold ingots on their own, so they no longer admire an ingot and let it
 *       vanish. They can still be given ingots with {@code /item ... container.N}, which writes straight
 *       into their 8 slot inventory.</li>
 *   <li>An adult piglin may scoop up a whole stack of up to 64 gold ingots at once and pays out one
 *       independent piglin bartering loot roll per ingot held (20 ingots -&gt; 20 rolls).</li>
 *   <li>While admiring/bartering the piglin stands still instead of strolling around, and stays put for a
 *       short delay (default 2 s) after the barter state ends before it may wander again.</li>
 * </ol>
 */
@Mod(PiglinTradeTweak.MOD_ID)
public class PiglinTradeTweak {
    public static final String MOD_ID = "piglintradetweak";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public PiglinTradeTweak(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, PiglinTradeConfig.SPEC);
        LOGGER.info("Piglin Trade Tweak ready - settings are hot-reloadable: {}", PiglinTradeConfig.describe());
    }
}
