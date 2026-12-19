package dev.rinchan.keepbutpenalty.state;

/**
 * Snapshot of death-time penalties carried across ServerPlayer.restoreFrom
 * and applied/displayed cleanly after respawn packets are sent.
 */
public record PendingRespawnState(
        boolean active,
        boolean applyDebuffs,
        boolean hasHungerSnapshot,
        int beforeFoodLevel,
        float beforeSaturationLevel,
        int xpLost,
        int xpLostPercent,
        int itemsDamaged,
        int itemsBroken,
        int durabilityPercentDisplay
) {
    public static PendingRespawnState empty() {
        return new PendingRespawnState(false, false, false, 20, 5.0f, 0, 0, 0, 0, 0);
    }
}
