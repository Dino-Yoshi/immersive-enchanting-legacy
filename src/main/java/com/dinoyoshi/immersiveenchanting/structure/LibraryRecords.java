package com.dinoyoshi.immersiveenchanting.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** The libraries recorded in one dimension, saved with that dimension's data. */
public final class LibraryRecords extends WorldSavedData {

  public static final String NAME = "immersiveenchanting_libraries";

  private static final String LIBRARIES = "libraries";

  private final List<LibraryRecord> records = new ArrayList<>();

  /** Needed by the world's storage, which builds the data by name and then reads it back. */
  public LibraryRecords(String name) {
    super(name);
  }

  /** The records of the world's dimension, created empty when the world has none. */
  public static LibraryRecords of(World world) {
    MapStorage storage = world.getPerWorldStorage();
    WorldSavedData data = storage.getOrLoadData(LibraryRecords.class, NAME);
    if (data == null) {
      data = new LibraryRecords(NAME);
      storage.setData(NAME, data);
    }
    return (LibraryRecords) data;
  }

  /**
   * Records a new library and marks the data for saving. A site that already has a record of the
   * same type keeps that record, so one site never holds two libraries. Returns the record at the
   * site.
   */
  public LibraryRecord add(LibraryRecord record) {
    LibraryRecord existing = find(record.type(), record.origin());
    if (existing != null) {
      return existing;
    }
    records.add(record);
    markDirty();
    return record;
  }

  /**
   * The record of this type at the origin's x and z, whatever its y, or null when none is recorded
   * there. The y of a pending record is not final, so it is left out of the match.
   */
  public LibraryRecord find(LibraryType type, BlockPos origin) {
    for (LibraryRecord record : records) {
      BlockPos at = record.origin();
      if (record.type() == type && at.getX() == origin.getX() && at.getZ() == origin.getZ()) {
        return record;
      }
    }
    return null;
  }

  /** Every record in the dimension, in the order they were added. */
  public List<LibraryRecord> all() {
    return Collections.unmodifiableList(new ArrayList<>(records));
  }

  /**
   * Replaces a pending record with its built form, at the origin the build chose, and marks the
   * data for saving. Does nothing if the record is not in this dimension.
   */
  public void markBuilt(LibraryRecord pending, BlockPos origin) {
    for (int i = 0; i < records.size(); i++) {
      if (records.get(i) == pending) {
        records.set(i, pending.built(origin));
        markDirty();
        return;
      }
    }
  }

  @Override
  public void readFromNBT(NBTTagCompound nbt) {
    records.clear();
    NBTTagList list = nbt.getTagList(LIBRARIES, 10);
    for (int i = 0; i < list.tagCount(); i++) {
      records.add(LibraryRecord.fromNbt(list.getCompoundTagAt(i)));
    }
  }

  @Override
  public NBTTagCompound writeToNBT(NBTTagCompound compound) {
    NBTTagList list = new NBTTagList();
    for (LibraryRecord record : records) {
      list.appendTag(record.toNbt());
    }
    compound.setTag(LIBRARIES, list);
    return compound;
  }
}
