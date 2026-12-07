package com.tamamo.piglintradetweak.mixin;

import com.tamamo.piglintradetweak.PiglinBarter;
import com.tamamo.piglintradetweak.PiglinBarterState;
import com.tamamo.piglintradetweak.PiglinTradeConfig;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bartering changes on {@link PiglinAi}.
 *
 * <p>Vanilla flow: {@code wantsToPickup} decides what a piglin may grab, {@code pickUpItem} moves a single
 * item to the off hand and starts a 6 s admire, then {@code stopHoldingOffHandItem} clears the off hand and
 * calls {@code getBarterResponseItems} for one single loot roll.</p>
 */
@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
    /**
     * Requirement 1: baby piglins never pick up gold ingots. Returning {@code false} also keeps the
     * {@code NEAREST_VISIBLE_WANTED_ITEM} memory empty, which is what makes a baby walk over to an ingot and
     * admire it in the first place - so no more dropped gold vanishing into a toddler.
     */
    @Inject(method = "wantsToPickup", at = @At("HEAD"), cancellable = true)
    private static void piglintradetweak$babiesIgnoreGold(Piglin piglin, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (PiglinTradeConfig.babiesIgnoreGold() && piglin.isBaby() && stack.isPiglinCurrency()) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Requirement 2: an adult piglin scoops up a whole stack of ingots (up to the configured maximum) in one
     * go instead of a single ingot, and holds all of them in the off hand while admiring.
     */
    @Inject(method = "pickUpItem", at = @At("HEAD"), cancellable = true)
    private static void piglintradetweak$pickUpWholeStack(Piglin piglin, ItemEntity itemEntity, CallbackInfo ci) {
        ItemStack offered = itemEntity.getItem();
        if (!piglin.isAdult() || !offered.isPiglinCurrency()) {
            return; // food, nuggets, equipment and baby pickups keep vanilla behaviour
        }

        int want = Math.min(offered.getCount(), PiglinTradeConfig.maxIngotsPerPickup());
        if (want <= 0) {
            return;
        }

        ItemStack taken = offered.split(want);

        // Broadcast the pickup first (take() no-ops on a removed entity), then update the item entity.
        piglin.take(itemEntity, taken.getCount());
        if (offered.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setItem(offered);
        }

        // Same bookkeeping as the vanilla single item path, just with the whole stack.
        piglin.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        piglin.getNavigation().stop();
        piglin.getBrain().eraseMemory(MemoryModuleType.TIME_TRYING_TO_REACH_ADMIRE_ITEM);
        piglin.setItemSlot(EquipmentSlot.OFFHAND, taken);
        piglin.setGuaranteedDrop(EquipmentSlot.OFFHAND);
        ((PiglinBarterState) piglin).piglintradetweak$setBarterIngots(taken.getCount());
        piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ADMIRING_ITEM, true, PiglinTradeConfig.admireTicks());
        ci.cancel();
    }

    /**
     * Records how many ingots the barter is worth. The off hand is the authoritative source: the stack
     * pickup path puts the whole stack there, and right clicking the piglin replaces it with a single ingot -
     * so the count is always exactly what is about to be paid for.
     */
    @Inject(method = "stopHoldingOffHandItem", at = @At("HEAD"))
    private static void piglintradetweak$captureBarterCount(Piglin piglin, boolean payingOut, CallbackInfo ci) {
        ItemStack offhand = piglin.getOffhandItem();
        PiglinBarterState state = (PiglinBarterState) piglin;

        if (payingOut && piglin.isAdult() && !offhand.isEmpty() && offhand.isPiglinCurrency()) {
            state.piglintradetweak$setBarterIngots(offhand.getCount());
        } else {
            // Gold is dropped without a payout (hurt, zombification, ...): forget the pending count so it
            // cannot leak into the next barter.
            state.piglintradetweak$setBarterIngots(0);
        }
    }

    /**
     * Makes the admire duration configurable for every entry path (stack pickup and right click alike),
     * instead of vanilla's hard coded 119 ticks.
     */
    @Inject(method = "admireGoldItem", at = @At("HEAD"), cancellable = true)
    private static void piglintradetweak$configurableAdmireTicks(net.minecraft.world.entity.LivingEntity piglin, CallbackInfo ci) {
        piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ADMIRING_ITEM, true, PiglinTradeConfig.admireTicks());
        ci.cancel();
    }

    /**
     * Requirement 2 (payout): one independent piglin bartering loot roll per ingot held, so 20 ingots pay out
     * 20 rolls and a full stack pays out 64. The ingots themselves are consumed and vanish, exactly like
     * vanilla - they never enter the piglin inventory.
     */
    @Inject(method = "getBarterResponseItems", at = @At("HEAD"), cancellable = true)
    private static void piglintradetweak$oneRollPerIngot(Piglin piglin, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (!PiglinTradeConfig.oneRollPerIngot()) {
            return;
        }

        PiglinBarterState state = (PiglinBarterState) piglin;
        int ingots = state.piglintradetweak$getBarterIngots();
        state.piglintradetweak$setBarterIngots(0);

        cir.setReturnValue(PiglinBarter.rollBarterLoot(piglin, Math.max(ingots, 1)));
    }
}
