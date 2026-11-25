package com.dinoyoshi.immersiveenchanting.structure;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Decides whether a candidate site is valid for a library type. Slope is not checked. */
public final class SiteRules {

  static final double END_MIN_DISTANCE = 1024;

  private static final Set<String> DESERT_BIOMES =
      Collections.unmodifiableSet(
          new HashSet<>(Arrays.asList("minecraft:desert", "minecraft:desert_hills")));
  private static final Set<String> JUNGLE_BIOMES =
      Collections.unmodifiableSet(
          new HashSet<>(
              Arrays.asList(
                  "minecraft:jungle", "minecraft:jungle_hills", "minecraft:jungle_edge")));

  private SiteRules() {}

  public static boolean allows(LibraryType type, SiteFacts facts) {
    if (facts.waterOrLava() || facts.structureOverlap()) {
      return false;
    }
    switch (type) {
      case DESERT:
        return DESERT_BIOMES.contains(facts.centreBiome());
      case JUNGLE:
        return JUNGLE_BIOMES.contains(facts.centreBiome());
      case END:
        return facts.distanceFromOrigin() >= END_MIN_DISTANCE && facts.endStoneUnderCentre();
      default:
        return false;
    }
  }
}
