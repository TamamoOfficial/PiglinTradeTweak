package com.tamamo.piglintradetweak;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config, read lazily so edits take effect without a restart.
 *
 * <h2>Hot reload</h2>
 * <p>Every getter goes through {@link ModConfigSpec.ConfigValue#get()}, which re-reads the underlying NightConfig
 * document as soon as the value cache is cleared. NeoForge clears that cache when the config is loaded or
 * reloaded, and {@link PiglinTradeConfigEvents} additionally watches the file on disk, so editing
 * {@code config/piglintradetweak-common.toml} while the game runs is picked up within a second.</p>
 *
 * <h2>In-game editing</h2>
 * <p>The values are also editable from the NeoForge mod list screen ("Config" button), which writes through
 * {@link ModConfigSpec.ConfigValue#set(Object)}; that fires the same reload path.</p>
 */
public final class PiglinTradeConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue BABIES_IGNORE_GOLD;
    private static final ModConfigSpec.IntValue MAX_INGOTS_PER_PICKUP;
    private static final ModConfigSpec.BooleanValue ONE_ROLL_PER_INGOT;
    private static final ModConfigSpec.IntValue ADMIRE_TICKS;
    private static final ModConfigSpec.BooleanValue STAND_STILL;
    private static final ModConfigSpec.IntValue WANDER_LOCK_TICKS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        // Every entry gets an explicit translation key, so the lang file layout is fully under our control
        // (NeoForge otherwise derives keys from the last path element only).
        builder.comment("Baby piglins stop picking up gold ingots on their own.")
                .translation("piglintradetweak.config.section.babies")
                .push("babies");
        BABIES_IGNORE_GOLD = builder
                .comment(
                        "true = babies never pick up gold from the ground (so they can no longer admire it",
                        "and let it vanish). /item ... container.N still fills their inventory.")
                .translation("piglintradetweak.config.babies.ignoreGoldIngots")
                .define("ignoreGoldIngots", true);
        builder.pop();

        builder.comment("Adult piglins barter whole stacks of gold at once.")
                .translation("piglintradetweak.config.section.adults")
                .push("adults");
        MAX_INGOTS_PER_PICKUP = builder
                .comment("How many gold ingots are scooped up from one item entity. Range 1-64 (vanilla stack).")
                .translation("piglintradetweak.config.adults.maxIngotsPerPickup")
                .defineInRange("maxIngotsPerPickup", 64, 1, 64);
        ONE_ROLL_PER_INGOT = builder
                .comment(
                        "true = one independent piglin bartering loot roll per ingot held, so 20 ingots pay",
                        "out 20 rolls and a full stack 64. false = vanilla single roll per transaction.")
                .translation("piglintradetweak.config.adults.oneRollPerIngot")
                .define("oneRollPerIngot", true);
        ADMIRE_TICKS = builder
                .comment("How long the piglin admires the gold before paying out, in ticks. 119 = vanilla 6 seconds.")
                .translation("piglintradetweak.config.adults.admireTicks")
                .defineInRange("admireTicks", 119, 20, 1200);
        builder.pop();

        builder.comment("Movement while bartering.")
                .translation("piglintradetweak.config.section.movement")
                .push("movement");
        STAND_STILL = builder
                .comment(
                        "true = a piglin holding gold stands still while bartering instead of wandering off,",
                        "and keeps standing still for wanderLockTicks after the barter state ends.")
                .translation("piglintradetweak.config.movement.standStillWhileBartering")
                .define("standStillWhileBartering", true);
        WANDER_LOCK_TICKS = builder
                .comment("Ticks of forced standstill after the barter state ends. 40 = 2 seconds, 0 disables.")
                .translation("piglintradetweak.config.movement.wanderLockTicks")
                .defineInRange("wanderLockTicks", 40, 0, 400);
        builder.pop();

        SPEC = builder.build();
    }

    private PiglinTradeConfig() {}

    // ---------------------------------------------------------------- readers

    public static boolean babiesIgnoreGold() {
        return bool(BABIES_IGNORE_GOLD, true);
    }

    public static int maxIngotsPerPickup() {
        return integer(MAX_INGOTS_PER_PICKUP, 64);
    }

    public static boolean oneRollPerIngot() {
        return bool(ONE_ROLL_PER_INGOT, true);
    }

    public static int admireTicks() {
        return integer(ADMIRE_TICKS, 119);
    }

    public static boolean standStill() {
        return bool(STAND_STILL, true);
    }

    public static int wanderLockTicks() {
        return integer(WANDER_LOCK_TICKS, 40);
    }

    // --------------------------------------------------------------- mutators

    /** Writes a value back to the in-memory spec; {@link #save()} persists it to disk. */
    public static void setBabiesIgnoreGold(boolean value) {
        BABIES_IGNORE_GOLD.set(value);
    }

    public static void setMaxIngotsPerPickup(int value) {
        MAX_INGOTS_PER_PICKUP.set(value);
    }

    public static void setOneRollPerIngot(boolean value) {
        ONE_ROLL_PER_INGOT.set(value);
    }

    public static void setAdmireTicks(int value) {
        ADMIRE_TICKS.set(value);
    }

    public static void setStandStill(boolean value) {
        STAND_STILL.set(value);
    }

    public static void setWanderLockTicks(int value) {
        WANDER_LOCK_TICKS.set(value);
    }

    public static void save() {
        try {
            SPEC.save();
        } catch (RuntimeException ignored) {
            // Not loaded yet (e.g. very early startup): nothing to persist.
        }
    }

    /** One-line summary for logging and chat feedback. */
    public static String describe() {
        return "babiesIgnoreGold=" + babiesIgnoreGold()
                + ", maxIngotsPerPickup=" + maxIngotsPerPickup()
                + ", oneRollPerIngot=" + oneRollPerIngot()
                + ", admireTicks=" + admireTicks()
                + ", standStill=" + standStill()
                + ", wanderLockTicks=" + wanderLockTicks();
    }

    public static boolean isLoaded() {
        return loaded;
    }

    static void markLoaded() {
        loaded = true;
    }

    private static volatile boolean loaded;

    /** Config values are only valid once FML has loaded the file; fall back to the default before that. */
    private static boolean bool(ModConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int integer(ModConfigSpec.IntValue value, int fallback) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
