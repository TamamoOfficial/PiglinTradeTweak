package com.tamamo.piglintradetweak.mixin;

import com.tamamo.piglintradetweak.PiglinBarter;
import com.tamamo.piglintradetweak.PiglinBarterState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Piglin side changes.
 *
 * <ul>
 *   <li>Exposes the 8 slot piglin inventory to {@code /item ... container.N}, so a baby piglin can still be
 *       handed gold by command even though it refuses to pick any up from the ground.</li>
 *   <li>Tracks the barter state across ticks and keeps the piglin from wandering while it barters.</li>
 * </ul>
 */
@Mixin(Piglin.class)
public abstract class PiglinMixin implements PiglinBarterState {
    @Unique
    private int piglintradetweak$barterIngots;

    @Unique
    private boolean piglintradetweak$wasBartering;

    /**
     * {@code /item replace entity @n[type=piglin] container.0..7 with gold_ingot} writes into the piglin
     * inventory. Vanilla {@code Piglin} never overrides {@code getSlot}, so those ids answered
     * {@link SlotAccess#NULL} and the command failed with "no such slot".
     *
     * <p>Equipment ids (98 mainhand, 99 offhand, 100-105 armour) are mapped the same way
     * {@code LivingEntity#getSlot} does it, so existing commands keep working unchanged.</p>
     */
    /**
     * Merged into {@code Piglin} as an override of {@code Entity#getSlot}.
     *
     * <p>No {@code @Override} here on purpose: the mixin class itself does not extend {@code Entity}, the
     * annotation would not compile. Mixin merges this method into the target, where it does override.</p>
     */
    public SlotAccess getSlot(int slot) {
        Piglin self = (Piglin) (Object) this;

        if (slot >= 0 && slot < self.getInventory().getContainerSize()) {
            return SlotAccess.forContainer(self.getInventory(), slot);
        }

        EquipmentSlot equipment = piglintradetweak$equipmentSlot(slot);
        if (equipment == null) {
            // Entity#getSlot answers SlotAccess.NULL for everything else, which is what we want here.
            return SlotAccess.NULL;
        }

        if (equipment == EquipmentSlot.HEAD || equipment == EquipmentSlot.MAINHAND || equipment == EquipmentSlot.OFFHAND) {
            return SlotAccess.forEquipmentSlot(self, equipment);
        }

        return SlotAccess.forEquipmentSlot(
                self,
                equipment,
                stack -> stack.isEmpty() || self.getEquipmentSlotForItem(stack) == equipment);
    }

    /** Mirror of {@code LivingEntity#getEquipmentSlot(int)}. */
    @Unique
    private static EquipmentSlot piglintradetweak$equipmentSlot(int slot) {
        if (slot == 100 + EquipmentSlot.HEAD.getIndex()) {
            return EquipmentSlot.HEAD;
        } else if (slot == 100 + EquipmentSlot.CHEST.getIndex()) {
            return EquipmentSlot.CHEST;
        } else if (slot == 100 + EquipmentSlot.LEGS.getIndex()) {
            return EquipmentSlot.LEGS;
        } else if (slot == 100 + EquipmentSlot.FEET.getIndex()) {
            return EquipmentSlot.FEET;
        } else if (slot == 98) {
            return EquipmentSlot.MAINHAND;
        } else if (slot == 99) {
            return EquipmentSlot.OFFHAND;
        } else if (slot == 105) {
            return EquipmentSlot.BODY;
        }

        return null;
    }

    /**
     * Requirement 3: no strolling while bartering, and a short standstill (default 2 s) after the barter
     * state ends.
     *
     * <p>{@code customServerAiStep} runs the brain and then the movement controls. Clearing the walk target
     * before and after the tick - plus stopping the navigation - means no behaviour can actually move the
     * piglin, without having to rebuild any of its behaviour lists (which would drift out of sync with other
     * mods that also touch them).</p>
     */
    @Inject(method = "customServerAiStep", at = @At("HEAD"))
    private void piglintradetweak$beforeBrainTick(CallbackInfo ci) {
        PiglinBarter.enforceStandStill((Piglin) (Object) this);
    }

    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void piglintradetweak$afterBrainTick(CallbackInfo ci) {
        Piglin self = (Piglin) (Object) this;
        boolean bartering = PiglinBarter.isBartering(self);

        if (this.piglintradetweak$wasBartering && !bartering) {
            PiglinBarter.markBarterEnded(self);
        }

        PiglinBarter.enforceStandStill(self);
        this.piglintradetweak$wasBartering = bartering;
    }

    @Override
    public int piglintradetweak$getBarterIngots() {
        return this.piglintradetweak$barterIngots;
    }

    @Override
    public void piglintradetweak$setBarterIngots(int ingots) {
        this.piglintradetweak$barterIngots = ingots;
    }

    @Override
    public boolean piglintradetweak$wasBartering() {
        return this.piglintradetweak$wasBartering;
    }

    @Override
    public void piglintradetweak$setWasBartering(boolean bartering) {
        this.piglintradetweak$wasBartering = bartering;
    }
}
