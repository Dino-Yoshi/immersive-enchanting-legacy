package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SiteRulesTest {

  @Test
  void desertAcceptsDesertAndDesertHills() {
    assertTrue(SiteRules.allows(LibraryType.DESERT, dry("minecraft:desert")));
    assertTrue(SiteRules.allows(LibraryType.DESERT, dry("minecraft:desert_hills")));
  }

  @Test
  void desertRefusesAJungleBiome() {
    assertFalse(SiteRules.allows(LibraryType.DESERT, dry("minecraft:jungle")));
  }

  @Test
  void jungleAcceptsJungleHillsAndJungleEdge() {
    assertTrue(SiteRules.allows(LibraryType.JUNGLE, dry("minecraft:jungle")));
    assertTrue(SiteRules.allows(LibraryType.JUNGLE, dry("minecraft:jungle_hills")));
    assertTrue(SiteRules.allows(LibraryType.JUNGLE, dry("minecraft:jungle_edge")));
  }

  @Test
  void jungleRefusesADesertBiome() {
    assertFalse(SiteRules.allows(LibraryType.JUNGLE, dry("minecraft:desert")));
  }

  @Test
  void waterOrLavaSurfaceIsRefusedForEveryType() {
    for (LibraryType type : LibraryType.values()) {
      assertFalse(SiteRules.allows(type, wet(type)));
    }
  }

  @Test
  void endRefusesACentreInside1024Blocks() {
    assertFalse(SiteRules.allows(LibraryType.END, endSite(1023.9, true, false)));
    assertTrue(SiteRules.allows(LibraryType.END, endSite(1024.0, true, false)));
  }

  @Test
  void endRefusesACentreWithoutEndStone() {
    assertFalse(SiteRules.allows(LibraryType.END, endSite(2000, false, false)));
  }

  @Test
  void endIgnoresTheBiome() {
    SiteFacts plainsFarOut = new SiteFacts("minecraft:plains", false, 2000, true, false);

    assertTrue(SiteRules.allows(LibraryType.END, plainsFarOut));
  }

  @Test
  void vanillaStructureOverlapIsRefusedForEveryType() {
    for (LibraryType type : LibraryType.values()) {
      assertFalse(SiteRules.allows(type, overlapping(type)));
    }
  }

  @Test
  void verdictNamesTheReasonForARefusal() {
    assertEquals(
        SiteRules.Verdict.PASS, SiteRules.verdict(LibraryType.DESERT, dry("minecraft:desert")));
    assertEquals(
        SiteRules.Verdict.WATER_OR_LAVA,
        SiteRules.verdict(LibraryType.DESERT, wet(LibraryType.DESERT)));
    assertEquals(
        SiteRules.Verdict.STRUCTURE,
        SiteRules.verdict(LibraryType.JUNGLE, overlapping(LibraryType.JUNGLE)));
    assertEquals(
        SiteRules.Verdict.WRONG_BIOME,
        SiteRules.verdict(LibraryType.JUNGLE, dry("minecraft:desert")));
    assertEquals(
        SiteRules.Verdict.TOO_CLOSE, SiteRules.verdict(LibraryType.END, endSite(100, true, false)));
    assertEquals(
        SiteRules.Verdict.NOT_END_STONE,
        SiteRules.verdict(LibraryType.END, endSite(2000, false, false)));
  }

  private static SiteFacts dry(String biome) {
    return new SiteFacts(biome, false, 0, false, false);
  }

  private static SiteFacts wet(LibraryType type) {
    return new SiteFacts(baseBiome(type), true, 2000, true, false);
  }

  private static SiteFacts overlapping(LibraryType type) {
    return new SiteFacts(baseBiome(type), false, 2000, true, true);
  }

  private static SiteFacts endSite(double distance, boolean endStone, boolean overlap) {
    return new SiteFacts("minecraft:end", false, distance, endStone, overlap);
  }

  private static String baseBiome(LibraryType type) {
    switch (type) {
      case DESERT:
        return "minecraft:desert";
      case JUNGLE:
        return "minecraft:jungle";
      default:
        return "minecraft:end";
    }
  }
}
