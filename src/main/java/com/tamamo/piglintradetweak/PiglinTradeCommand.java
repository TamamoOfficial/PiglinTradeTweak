package com.tamamo.piglintradetweak;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /piglintweak ...} - inspect and change the settings from inside the game.
 *
 * <p>Every setter writes the value into the live spec, persists the TOML and takes effect immediately: the
 * runtime reads all settings through {@link PiglinTradeConfig} each time it needs them.</p>
 *
 * <p>All feedback goes through translation keys ({@code command.piglintradetweak.*}) so the messages follow
 * the client language; the raw config keys stay untranslated on purpose, so what is printed matches what the
 * player sees in {@code piglintradetweak-common.toml}.</p>
 */
@EventBusSubscriber(modid = PiglinTradeTweak.MOD_ID)
public final class PiglinTradeCommand {
    private static final String PREFIX = "command." + PiglinTradeTweak.MOD_ID + ".";

    private PiglinTradeCommand() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("piglintweak")
                        .requires(source -> source.hasPermission(2))
                        .executes(PiglinTradeCommand::show)
                        .then(Commands.literal("babies")
                                .then(Commands.literal("ignoreGold")
                                        .then(Commands.argument("value", BoolArgumentType.bool())
                                                .executes(ctx -> setBool(ctx, BoolArgumentType.getBool(ctx, "value"),
                                                        PiglinTradeConfig::setBabiesIgnoreGold, "babies.ignoreGoldIngots")))))
                        .then(Commands.literal("adults")
                                .then(Commands.literal("maxIngotsPerPickup")
                                        .then(Commands.argument("value", IntegerArgumentType.integer(1, 64))
                                                .executes(ctx -> setInt(ctx, IntegerArgumentType.getInteger(ctx, "value"),
                                                        PiglinTradeConfig::setMaxIngotsPerPickup, "adults.maxIngotsPerPickup"))))
                                .then(Commands.literal("oneRollPerIngot")
                                        .then(Commands.argument("value", BoolArgumentType.bool())
                                                .executes(ctx -> setBool(ctx, BoolArgumentType.getBool(ctx, "value"),
                                                        PiglinTradeConfig::setOneRollPerIngot, "adults.oneRollPerIngot"))))
                                .then(Commands.literal("admireTicks")
                                        .then(Commands.argument("value", IntegerArgumentType.integer(20, 1200))
                                                .executes(ctx -> setInt(ctx, IntegerArgumentType.getInteger(ctx, "value"),
                                                        PiglinTradeConfig::setAdmireTicks, "adults.admireTicks")))))
                        .then(Commands.literal("movement")
                                .then(Commands.literal("standStill")
                                        .then(Commands.argument("value", BoolArgumentType.bool())
                                                .executes(ctx -> setBool(ctx, BoolArgumentType.getBool(ctx, "value"),
                                                        PiglinTradeConfig::setStandStill, "movement.standStillWhileBartering"))))
                                .then(Commands.literal("wanderLockTicks")
                                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 400))
                                                .executes(ctx -> setInt(ctx, IntegerArgumentType.getInteger(ctx, "value"),
                                                        PiglinTradeConfig::setWanderLockTicks, "movement.wanderLockTicks"))))));
    }

    private static int show(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.translatable(PREFIX + "header"), false);

        line(ctx, "babies.ignoreGoldIngots", String.valueOf(PiglinTradeConfig.babiesIgnoreGold()));
        line(ctx, "adults.maxIngotsPerPickup", String.valueOf(PiglinTradeConfig.maxIngotsPerPickup()));
        line(ctx, "adults.oneRollPerIngot", String.valueOf(PiglinTradeConfig.oneRollPerIngot()));
        line(ctx, "adults.admireTicks",
                PiglinTradeConfig.admireTicks() + " (" + seconds(PiglinTradeConfig.admireTicks()) + "s)");
        line(ctx, "movement.standStillWhileBartering", String.valueOf(PiglinTradeConfig.standStill()));
        line(ctx, "movement.wanderLockTicks",
                PiglinTradeConfig.wanderLockTicks() + " (" + seconds(PiglinTradeConfig.wanderLockTicks()) + "s)");

        var path = PiglinTradeConfigWatcher.filePath();
        if (path != null) {
            source.sendSuccess(() -> Component.translatable(PREFIX + "file", path.toString()), false);
        }

        source.sendSuccess(() -> Component.translatable(PREFIX + "hint"), false);
        return 1;
    }

    private static String seconds(int ticks) {
        return String.format(java.util.Locale.ROOT, "%.2f", ticks / 20.0D);
    }

    private static void line(CommandContext<CommandSourceStack> ctx, String key, String value) {
        ctx.getSource().sendSuccess(() -> Component.translatable(PREFIX + "entry", key, value), false);
    }

    private static int setBool(CommandContext<CommandSourceStack> ctx, boolean value, java.util.function.Consumer<Boolean> setter, String key) {
        setter.accept(value);
        PiglinTradeConfig.save();
        ctx.getSource().sendSuccess(() -> Component.translatable(PREFIX + "set", key, value), true);
        return 1;
    }

    private static int setInt(CommandContext<CommandSourceStack> ctx, int value, java.util.function.IntConsumer setter, String key) {
        setter.accept(value);
        PiglinTradeConfig.save();
        ctx.getSource().sendSuccess(() -> Component.translatable(PREFIX + "set", key, value), true);
        return 1;
    }
}
