package dev.rinchan.keepbutpenalty.state;

public interface PlayerPenaltyAccess {
    PendingRespawnState keepButPenalty$getPendingRespawn();

    void keepButPenalty$setPendingRespawn(PendingRespawnState state);
}
