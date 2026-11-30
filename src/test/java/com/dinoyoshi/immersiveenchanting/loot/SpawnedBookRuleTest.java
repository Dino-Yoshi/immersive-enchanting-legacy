package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.loot.SpawnedBookRule.Facts;
import org.junit.jupiter.api.Test;

class SpawnedBookRuleTest {

  @Test
  void bookSpawnedAtTheMobSpotDuringItsDropEventFollowsMode() {
    assertTrue(follows(spawnedAtDeath()));
  }

  @Test
  void noOpenDropEventMeansNoFollow() {
    assertFalse(follows(Facts.noFrame()));
  }

  @Test
  void bookInAnotherWorldDoesNotFollow() {
    assertFalse(follows(new Facts(true, false, true, true, true, false, false)));
  }

  @Test
  void bookAlreadyInAChunkDoesNotFollow() {
    assertFalse(follows(new Facts(true, true, false, true, true, false, false)));
  }

  @Test
  void bookOffTheMobSpotDoesNotFollow() {
    assertFalse(follows(new Facts(true, true, true, false, true, false, false)));
  }

  @Test
  void carriedOrEqualBookDoesNotFollow() {
    assertFalse(follows(new Facts(true, true, true, true, false, false, false)));
  }

  @Test
  void thrownBookDoesNotFollow() {
    assertFalse(follows(new Facts(true, true, true, true, true, true, false)));
  }

  @Test
  void bookAfterAnotherDeathDoesNotFollow() {
    assertFalse(follows(new Facts(true, true, true, true, true, false, true)));
  }

  @Test
  void bookNotPostedByForgeDoesNotFollowMode() {
    assertFalse(SpawnedBookRule.followsMode(spawnedAtDeath(), () -> false));
  }

  @Test
  void postingIsNotAskedWhenAnotherFactAlreadyFails() {
    boolean[] asked = {false};
    SpawnedBookRule.followsMode(
        new Facts(true, true, true, true, true, false, true),
        () -> {
          asked[0] = true;
          return true;
        });
    assertFalse(asked[0]);
  }

  private static boolean follows(Facts facts) {
    return SpawnedBookRule.followsMode(facts, () -> true);
  }

  private static Facts spawnedAtDeath() {
    return new Facts(true, true, true, true, true, false, false);
  }
}
