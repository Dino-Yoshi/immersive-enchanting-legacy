package com.dinoyoshi.immersiveenchanting.structure;

/**
 * What the world looks like at a candidate site, gathered by the caller and checked by SiteRules.
 */
public final class SiteFacts {

  private final String centreBiome;
  private final boolean waterOrLava;
  private final double distanceFromOrigin;
  private final boolean endStoneUnderCentre;
  private final boolean structureOverlap;

  /**
   * @param centreBiome biome id at the centre, such as "minecraft:desert"
   * @param waterOrLava whether the surface block at the centre is water or lava
   * @param distanceFromOrigin block distance from the world origin to the centre
   * @param endStoneUnderCentre whether end stone is under the centre
   * @param structureOverlap whether a vanilla structure overlaps the footprint
   */
  public SiteFacts(
      String centreBiome,
      boolean waterOrLava,
      double distanceFromOrigin,
      boolean endStoneUnderCentre,
      boolean structureOverlap) {
    this.centreBiome = centreBiome;
    this.waterOrLava = waterOrLava;
    this.distanceFromOrigin = distanceFromOrigin;
    this.endStoneUnderCentre = endStoneUnderCentre;
    this.structureOverlap = structureOverlap;
  }

  public String centreBiome() {
    return centreBiome;
  }

  public boolean waterOrLava() {
    return waterOrLava;
  }

  public double distanceFromOrigin() {
    return distanceFromOrigin;
  }

  public boolean endStoneUnderCentre() {
    return endStoneUnderCentre;
  }

  public boolean structureOverlap() {
    return structureOverlap;
  }
}
