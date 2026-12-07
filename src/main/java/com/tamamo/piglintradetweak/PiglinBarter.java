package com.tamamo.piglintradetweak;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Bartering helpers that are easier to express in plain Java than inside a mixin.
 *
 * <p>All state lives in vanilla places: {@link MemoryModuleType#ADMIRING_ITEM} marks the admire/barter
 * window, the off hand stack carries the ingots that were scooped up, and the only extra value is one
 * timestamp (when the post-barter wander lock expires) in the entity's persistent data.</p>
 */
public final class PiglinBarter {
    public static final String WANDER_LOCK_UNTIL = "piglintradetweak:WanderLockUntil";

    private PiglinBarter() {}

    // ------------------------------------------------------------------- state

    public static boolean isAdmiring(Piglin piglin) {
        return piglin.getBrain().hasMemoryValue(MemoryModuleType.ADMIRING_ITEM);
    }

    /**
     * True while the piglin is in the actual barter state: it admires gold that it already holds.
     *
     * <p>Vanilla sets {@code ADMIRING_ITEM} as soon as the piglin <em>sees</em> gold, before it has walked
     * over to pick it up, so the off hand check matters - while the ingot is still on the ground the piglin
     * must be allowed to path to it, once the stack is in hand it must not wander any more.</p>
     */
    public static boolean isBartering(Piglin piglin) {
        if (!isAdmiring(piglin)) {
            return false;
        }

        ItemStack offhand = piglin.getOffhandItem();
        return !offhand.isEmpty() && offhand.isPiglinCurrency();
    }

    // ------------------------------------------------------------- wander lock

    /**
     * Stands the piglin still while it is bartering and for a short moment (default 2 s) after the barter
     * state ended.
     *
     * <p>Every walking behaviour books itself by writing {@code WALK_TARGET}, and {@code MoveToTargetSink}
     * only starts a path on the following tick, so dropping that memory at the end of each server AI step
     * is enough to keep the piglin exactly where it stands - without having to rebuild any behaviour list
     * (which would drift out of sync with other mods). {@code navigation.stop()} additionally kills a path
     * that was already running.</p>
     */
    public static void enforceStandStill(Piglin piglin) {
        if (!PiglinTradeConfig.standStill()) {
            return;
        }

        if (!isBartering(piglin) && !isWanderLocked(piglin)) {
            return;
        }

        piglin.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        piglin.getNavigation().stop();
    }

    /** Stamps the wander lock. Called the tick the piglin leaves the barter state. */
    public static void markBarterEnded(Piglin piglin) {
        if (!PiglinTradeConfig.standStill()) {
            return;
        }

        int lock = PiglinTradeConfig.wanderLockTicks();
        if (lock <= 0) {
            return;
        }

        piglin.getPersistentData().putLong(WANDER_LOCK_UNTIL, piglin.level().getGameTime() + lock);
    }

    public static boolean isWanderLocked(Piglin piglin) {
        if (!PiglinTradeConfig.standStill() || PiglinTradeConfig.wanderLockTicks() <= 0) {
            return false;
        }

        long until = piglin.getPersistentData().getLong(WANDER_LOCK_UNTIL);
        return until > 0L && piglin.level().getGameTime() < until;
    }

    // ------------------------------------------------------------- the payout

    /**
     * Requirement 2: one independent piglin bartering loot roll per ingot held, so 20 ingots pay out 20
     * rolls and a full stack pays out 64. Uses the regular (non-raw) loot accessor so datapack loot
     * modifiers still run.
     */
    public static List<ItemStack> rollBarterLoot(Piglin piglin, int ingots) {
        int rolls = Math.max(1, Math.min(ingots, PiglinTradeConfig.maxIngotsPerPickup()));
        ServerLevel level = (ServerLevel)piglin.level();

        LootTable table = level.getServer()
                .reloadableRegistries()
                .getLootTable(BuiltInLootTables.PIGLIN_BARTERING);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, piglin)
                .create(LootContextParamSets.PIGLIN_BARTER);

        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < rolls; i++) {
            all.addAll(table.getRandomItems(params));
        }

        return all;
    }

    /**
     * Throws the payout at the player the piglin can see, or at a random nearby spot when nobody is in
     * sight - the same target choice vanilla makes.
     */
    public static void throwItems(Piglin piglin, List<ItemStack> stacks) {
        if (stacks.isEmpty()) {
            return;
        }

        Optional<Player> visible = piglin.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_PLAYER);
        Vec3 target;
        if (visible.isPresent()) {
            target = visible.get().position();
        } else {
            Vec3 random = LandRandomPos.getPos(piglin, 4, 2);
            target = random == null ? piglin.position() : random;
        }

        target = target.add(0.0, 1.0, 0.0);
        piglin.swing(InteractionHand.OFF_HAND);
        for (ItemStack stack : stacks) {
            BehaviorUtils.throwItem(piglin, stack, target);
        }
    }
}
