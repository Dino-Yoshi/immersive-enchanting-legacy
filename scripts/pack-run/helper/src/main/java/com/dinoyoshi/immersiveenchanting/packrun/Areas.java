package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

/**
 * The areas the pack run generates. Each is a grid of chunk targets around a block position from
 * the area list, and each area type is a kind of chest the pack's generators make.
 */
final class Areas {

  private static final int SIDE = 6;
  private static final int SPACING = 3;

  /** How far an area reaches from its centre along each axis, in blocks. */
  private static final int REACH = 160;

  /** The type of a village's chests, which the village square gives before any fixed area. */
  private static final String VILLAGE = "village";

  private static final Area[] AREAS = {
    new Area("rogue", -1500, -650),
    new Area("rogue", -1450, -1350),
    new Area("rogue", -2180, -1440),
    new Area("doom", -1860, -1235),
    new Area("doom", -1810, -1990),
    new Area("doom", -2010, -1710),
    new Area("doom", -1190, -1100),
    new Area("rc", -1911, -1687),
  };

  private Areas() {}

  /** A chunk the run asks for, and the area type it belongs to. */
  static final class Target {
    final String type;
    final int chunkX;
    final int chunkZ;

    Target(String type, int chunkX, int chunkZ) {
      this.type = type;
      this.chunkX = chunkX;
      this.chunkZ = chunkZ;
    }
  }

  /** Every target of every area, in the order the run asks for them. */
  static List<Target> targets() {
    List<Target> targets = new ArrayList<>();
    for (Area area : AREAS) {
      int x0 = area.chunkX() - SPACING * SIDE / 2;
      int z0 = area.chunkZ() - SPACING * SIDE / 2;
      for (int i = 0; i < SIDE; i++) {
        for (int j = 0; j < SIDE; j++) {
          targets.add(new Target(area.type, x0 + SPACING * i, z0 + SPACING * j));
        }
      }
    }
    return targets;
  }

  /**
   * The type of the nearest area that reaches the block position, or null when no area does. The
   * areas overlap, so the nearest is an approximation.
   */
  static String typeAt(int blockX, int blockZ) {
    String type = null;
    long best = Long.MAX_VALUE;
    for (Area area : AREAS) {
      long dx = blockX - area.blockX;
      long dz = blockZ - area.blockZ;
      long distance = dx * dx + dz * dz;
      if (Math.abs(dx) <= REACH && Math.abs(dz) <= REACH && distance < best) {
        best = distance;
        type = area.type;
      }
    }
    return type;
  }

  /** The type of a position in the village's square, else the type of its fixed area. */
  static String typeAt(BlockPos pos, Villages.Square village) {
    if (village != null && village.contains(pos)) {
      return VILLAGE;
    }
    return typeAt(pos.getX(), pos.getZ());
  }

  private static final class Area {
    final String type;
    final int blockX;
    final int blockZ;

    Area(String type, int blockX, int blockZ) {
      this.type = type;
      this.blockX = blockX;
      this.blockZ = blockZ;
    }

    int chunkX() {
      return Math.floorDiv(blockX, 16);
    }

    int chunkZ() {
      return Math.floorDiv(blockZ, 16);
    }
  }
}
