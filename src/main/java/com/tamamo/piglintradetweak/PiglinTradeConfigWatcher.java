package com.tamamo.piglintradetweak;

import java.nio.file.Path;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.config.ModConfigs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reports where the config file lives and how to reload it.
 *
 * <h2>Why there is no file watcher here</h2>
 * <p>NeoForge already watches every TOML config file with {@code NightConfig}'s {@code FileWatcher} and
 * re-reads it when the file changes on disk (it is only disabled when the launcher sets
 * {@code -Dfml.disableConfigWatcher}). Its handler re-loads exactly one {@link ModConfig}, clears the
 * {@code ConfigValue} caches and fires {@code ModConfigEvent.Reloading}. A second, hand-rolled watcher
 * would therefore be redundant - and the only API available for it, {@code ConfigTracker.loadConfigs(COMMON)},
 * reloads the common configs of <em>every</em> installed mod, which is not something a single mod should do.</p>
 *
 * <p>So hot reload is provided by NeoForge, and this class only adds the human-facing bits: the log line
 * that tells the player the new values, and the path printed by {@code /piglintweak}.</p>
 */
public final class PiglinTradeConfigWatcher {
    private static final Logger LOGGER = LoggerFactory.getLogger(PiglinTradeTweak.MOD_ID + "/config");

    private PiglinTradeConfigWatcher() {}

    /** Absolute path of {@code config/piglintradetweak-common.toml}. */
    static Path filePath() {
        try {
            for (ModConfig config : ModConfigs.getConfigSet(ModConfig.Type.COMMON)) {
                if (PiglinTradeTweak.MOD_ID.equals(config.getModId())) {
                    return config.getFullPath();
                }
            }
        } catch (RuntimeException ignored) {
            // Config system not up yet (early startup / datagen).
        }

        return null;
    }

    /** Friendly hint appended to the "/piglintweak" listing. */
    static String reloadHint() {
        return "Edit the file (or use /piglintweak ...) - changes apply immediately, no restart needed.";
    }

    /** Logs the settings that are now in effect. Called from the config load/reload events. */
    static void announce(String phase) {
        LOGGER.info("Config {}: {}", phase, PiglinTradeConfig.describe());
    }
}
