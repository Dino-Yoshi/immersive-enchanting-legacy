package com.dinoyoshi.immersiveenchanting.structure;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Decides whether a candidate site is valid for a library type. Slope is not checked. */
public final class SiteRules {

  static final double END_MIN_DISTANCE = 1024;

  /** Why a candidate was accepted or refused. PASS is the only accepting verdict. */
  public enum Verdict {
    PASS,
    WATER_OR_LAVA,
    STRUCTURE,
    WRONG_BIOME,
    TOO_CLOSE,
    NOT_END_STONE
  }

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
    return verdict(type, facts) == Verdict.PASS;
  }

  public static Verdict verdict(LibraryType type, SiteFacts facts) {
    if (facts.waterOrLava()) {
      return Verdict.WATER_OR_LAVA;
    }
    if (facts.structureOverlap()) {
      return Verdict.STRUCTURE;
    }
    switch (type) {
      case DESERT:
      case JUNGLE:
        return allowsBiome(type, facts.centreBiome()) ? Verdict.PASS : Verdict.WRONG_BIOME;
      case END:
        if (facts.distanceFromOrigin() < END_MIN_DISTANCE) {
          return Verdict.TOO_CLOSE;
        }
        return facts.endStoneUnderCentre() ? Verdict.PASS : Verdict.NOT_END_STONE;
      default:
        return Verdict.WRONG_BIOME;
    }
  }

  /** Whether a biome id, such as "minecraft:desert", is one a desert or jungle library may use. */
  public static boolean allowsBiome(LibraryType type, String biome) {
    switch (type) {
      case DESERT:
        return DESERT_BIOMES.contains(biome);
      case JUNGLE:
        return JUNGLE_BIOMES.contains(biome);
      default:
        return false;
    }
  }
}
