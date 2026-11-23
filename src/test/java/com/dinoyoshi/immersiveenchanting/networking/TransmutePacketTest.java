package com.dinoyoshi.immersiveenchanting.networking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class TransmutePacketTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String LOOTING = "minecraft:looting";

  @Test
  void newEnchantmentIsChosenFromEnabledOnesNotOnTheShelves() {
    assertEquals(
        Arrays.asList(LOOTING),
        TransmutePacket.targetCandidates(
            Arrays.asList(SHARPNESS, UNBREAKING, LOOTING), Arrays.asList(SHARPNESS, UNBREAKING)));
  }

  @Test
  void newEnchantmentFallsBackToAllEnabledOnesWhenTheShelvesCoverThemAll() {
    assertEquals(
        Arrays.asList(SHARPNESS, UNBREAKING),
        TransmutePacket.targetCandidates(
            Arrays.asList(SHARPNESS, UNBREAKING), Arrays.asList(SHARPNESS, UNBREAKING)));
  }

  @Test
  void noCandidatesWhenNothingIsEnabled() {
    assertEquals(
        Collections.emptyList(),
        TransmutePacket.targetCandidates(
            Collections.<String>emptyList(), Arrays.asList(SHARPNESS)));
  }
}
