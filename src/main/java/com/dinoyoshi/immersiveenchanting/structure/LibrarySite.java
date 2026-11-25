package com.dinoyoshi.immersiveenchanting.structure;

import java.util.Random;
import net.minecraft.util.Rotation;

/**
 * A candidate or chosen library spot: a chunk position and a rotation.
 *
 * <p>The library's origin is the block (chunkX * 16, chunkZ * 16). The footprint is 19 by 21 blocks
 * (x by z) before rotation, and a 90 degree rotation swaps the two. The centre is the origin plus
 * half of the rotated footprint, rounded down.
 */
public final class LibrarySite {

  static final int FOOTPRINT_X = 19;
  static final int FOOTPRINT_Z = 21;

  private static final int ROTATION_SALT = 7919;
  private static final Rotation[] ROTATIONS = {
    Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90
  };

  private final int chunkX;
  private final int chunkZ;
  private final Rotation rotation;

  public LibrarySite(int chunkX, int chunkZ, Rotation rotation) {
    this.chunkX = chunkX;
    this.chunkZ = chunkZ;
    this.rotation = rotation;
  }

  public int chunkX() {
    return chunkX;
  }

  public int chunkZ() {
    return chunkZ;
  }

  public Rotation rotation() {
    return rotation;
  }

  public int centreX() {
    return chunkX * 16 + sizeX(rotation) / 2;
  }

  public int centreZ() {
    return chunkZ * 16 + sizeZ(rotation) / 2;
  }

  /** The rotation a site gets from its world seed, library type and chunk position. */
  static Rotation rotationFor(long seed, LibraryType type, int chunkX, int chunkZ) {
    Random random =
        new Random(LibraryGrid.seedFor(seed, chunkX, chunkZ, type.salt() + ROTATION_SALT));
    return ROTATIONS[random.nextInt(ROTATIONS.length)];
  }

  /** The rotation for 0, 90, 180 or 270 degrees, or null for any other value. */
  public static Rotation rotationOf(int degrees) {
    switch (degrees) {
      case 0:
        return Rotation.NONE;
      case 90:
        return Rotation.CLOCKWISE_90;
      case 180:
        return Rotation.CLOCKWISE_180;
      case 270:
        return Rotation.COUNTERCLOCKWISE_90;
      default:
        return null;
    }
  }

  /** The degrees, 0, 90, 180 or 270, of a rotation. */
  public static int degreesOf(Rotation rotation) {
    switch (rotation) {
      case CLOCKWISE_90:
        return 90;
      case CLOCKWISE_180:
        return 180;
      case COUNTERCLOCKWISE_90:
        return 270;
      default:
        return 0;
    }
  }

  /** The footprint's size along x once rotated. */
  public static int sizeX(Rotation rotation) {
    return swapsAxes(rotation) ? FOOTPRINT_Z : FOOTPRINT_X;
  }

  /** The footprint's size along z once rotated. */
  public static int sizeZ(Rotation rotation) {
    return swapsAxes(rotation) ? FOOTPRINT_X : FOOTPRINT_Z;
  }

  private static boolean swapsAxes(Rotation rotation) {
    return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
  }
}
