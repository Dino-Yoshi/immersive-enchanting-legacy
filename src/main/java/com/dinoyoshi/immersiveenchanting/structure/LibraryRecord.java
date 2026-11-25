package com.dinoyoshi.immersiveenchanting.structure;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;

/**
 * A library saved in a world: its type, the footprint's minimum corner, its rotation and whether it
 * has been pasted. A pending record keeps the origin it was created with until it is built, and the
 * built record holds the height taken at the build.
 */
public final class LibraryRecord {

  /** Whether a library has been pasted yet. */
  public enum State {
    PENDING,
    BUILT
  }

  private static final String TYPE = "type";
  private static final String X = "x";
  private static final String Y = "y";
  private static final String Z = "z";
  private static final String ROTATION = "rotation";
  private static final String STATE = "state";

  private final LibraryType type;
  private final BlockPos origin;
  private final Rotation rotation;
  private final State state;

  public LibraryRecord(LibraryType type, BlockPos origin, Rotation rotation) {
    this(type, origin, rotation, State.PENDING);
  }

  private LibraryRecord(LibraryType type, BlockPos origin, Rotation rotation, State state) {
    this.type = type;
    this.origin = origin;
    this.rotation = rotation;
    this.state = state;
  }

  public LibraryType type() {
    return type;
  }

  /** The footprint's minimum corner. The y is the floor height once the library is built. */
  public BlockPos origin() {
    return origin;
  }

  public Rotation rotation() {
    return rotation;
  }

  public State state() {
    return state;
  }

  /** This record with the built state and the height taken at the build. */
  LibraryRecord built(BlockPos builtOrigin) {
    return new LibraryRecord(type, builtOrigin, rotation, State.BUILT);
  }

  NBTTagCompound toNbt() {
    NBTTagCompound tag = new NBTTagCompound();
    tag.setString(TYPE, type.id());
    tag.setInteger(X, origin.getX());
    tag.setInteger(Y, origin.getY());
    tag.setInteger(Z, origin.getZ());
    tag.setString(ROTATION, rotation.name());
    tag.setString(STATE, state.name());
    return tag;
  }

  static LibraryRecord fromNbt(NBTTagCompound tag) {
    return new LibraryRecord(
        LibraryType.byId(tag.getString(TYPE)),
        new BlockPos(tag.getInteger(X), tag.getInteger(Y), tag.getInteger(Z)),
        Rotation.valueOf(tag.getString(ROTATION)),
        State.valueOf(tag.getString(STATE)));
  }
}
