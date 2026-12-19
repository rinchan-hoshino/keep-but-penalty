package dev.rinchan.keepbutpenalty.policy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DurabilityPenaltyPolicyTest {
    @Test
    void percentModeComputesRoundedLossWithMinOneFloor() {
        assertEquals(156, DurabilityPenaltyPolicy.computeLoss(1561, 0.10D));
        assertEquals(1, DurabilityPenaltyPolicy.computeLoss(5, 0.01D));
        assertEquals(0, DurabilityPenaltyPolicy.computeLoss(500, 0.0D));
    }

    @Test
    void deterministicSetDamageBelowMaxDamage() {
        DurabilityPenaltyPolicy.Outcome out = DurabilityPenaltyPolicy.evaluate(
                100, 1561, 0.10D, true, false);
        assertEquals(DurabilityPenaltyPolicy.Action.SET_DAMAGE, out.action());
        assertEquals(256, out.nextDamage());
    }

    @Test
    void elytraAlwaysClampsAtMaxDamageMinusOne() {
        DurabilityPenaltyPolicy.Outcome out = DurabilityPenaltyPolicy.evaluate(
                420, 432, 0.10D, true, true);
        assertEquals(DurabilityPenaltyPolicy.Action.SET_DAMAGE, out.action());
        assertEquals(431, out.nextDamage());

        DurabilityPenaltyPolicy.Outcome alreadyBrokenWing = DurabilityPenaltyPolicy.evaluate(
                431, 432, 0.10D, true, true);
        assertEquals(DurabilityPenaltyPolicy.Action.NONE, alreadyBrokenWing.action());
    }

    @Test
    void allowBreakFalseClampsAtOneDurabilityRemaining() {
        DurabilityPenaltyPolicy.Outcome out = DurabilityPenaltyPolicy.evaluate(
                240, 250, 0.50D, false, false);
        assertEquals(DurabilityPenaltyPolicy.Action.SET_DAMAGE, out.action());
        assertEquals(249, out.nextDamage());

        DurabilityPenaltyPolicy.Outcome alreadyAtFloor = DurabilityPenaltyPolicy.evaluate(
                249, 250, 0.50D, false, false);
        assertEquals(DurabilityPenaltyPolicy.Action.NONE, alreadyAtFloor.action());
    }

    @Test
    void allowBreakTrueTriggersStandardHurtAndBreakAndSkipsAlreadyBroken() {
        DurabilityPenaltyPolicy.Outcome out = DurabilityPenaltyPolicy.evaluate(
                240, 250, 0.50D, true, false);
        assertEquals(DurabilityPenaltyPolicy.Action.HURT_AND_BREAK, out.action());
        assertEquals(249, out.nextDamage());
        assertEquals(250 * 16, out.breakDamageAmount());

        // Already at or above maxDamage (e.g. broken state from an anti-break mod) -> skip cleanly
        DurabilityPenaltyPolicy.Outcome alreadyBroken = DurabilityPenaltyPolicy.evaluate(
                250, 250, 0.50D, true, false);
        assertEquals(DurabilityPenaltyPolicy.Action.NONE, alreadyBroken.action());
    }

    @Test
    void zeroPercentProducesNoAction() {
        DurabilityPenaltyPolicy.Outcome out = DurabilityPenaltyPolicy.evaluate(
                100, 1561, 0.0D, true, false);
        assertEquals(DurabilityPenaltyPolicy.Action.NONE, out.action());
    }
}
