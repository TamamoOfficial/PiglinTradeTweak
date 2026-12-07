package com.tamamo.piglintradetweak;

/**
 * Duck interface implemented by {@code PiglinMixin}.
 *
 * <p>Carries the two pieces of per-piglin state the mixins need but vanilla has no field for:</p>
 * <ul>
 *   <li>how many gold ingots the current barter holds (so the payout can roll that many times),</li>
 *   <li>whether the piglin was bartering on the previous tick (to detect that the state <em>ended</em>).</li>
 * </ul>
 */
public interface PiglinBarterState {
    /** Ingots consumed by the barter that is being paid out right now, 0 when unknown. */
    int piglintradetweak$getBarterIngots();

    void piglintradetweak$setBarterIngots(int ingots);

    /** True when the piglin was in the barter state during the previous server AI step. */
    boolean piglintradetweak$wasBartering();

    void piglintradetweak$setWasBartering(boolean bartering);
}
