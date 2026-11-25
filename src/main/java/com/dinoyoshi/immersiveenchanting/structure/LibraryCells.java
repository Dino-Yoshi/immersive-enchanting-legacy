package com.dinoyoshi.immersiveenchanting.structure;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/**
 * The verdict each candidate of a grid cell earned when its chunk generated. A candidate's verdict
 * is final once it is known, and an unknown verdict means its chunk has not generated under the
 * mod. Saved per dimension.
 */
public final class LibraryCells extends WorldSavedData {

  public static final String NAME = "immersiveenchanting_library_cells";

  private static final String CELLS = "cells";
  private static final String TYPE = "type";
  private static final String X = "x";
  private static final String Z = "z";
  private static final String VERDICTS = "verdicts";

  private final Map<String, Verdicts> cells = new HashMap<>();

  /** Needed by the world's storage, which builds the data by name and then reads it back. */
  public LibraryCells(String name) {
    super(name);
  }

  /** The cell data of the world's dimension, created empty when the world has none. */
  public static LibraryCells of(World world) {
    MapStorage storage = world.getPerWorldStorage();
    WorldSavedData data = storage.getOrLoadData(LibraryCells.class, NAME);
    if (data == null) {
      data = new LibraryCells(NAME);
      storage.setData(NAME, data);
    }
    return (LibraryCells) data;
  }

  /**
   * The first candidate that passes, once every candidate before it is known to fail. Returns empty
   * while an earlier candidate is unknown, and when no candidate passes. A null entry is an unknown
   * verdict.
   */
  public static OptionalInt firstPassing(SiteRules.Verdict[] verdicts) {
    for (int i = 0; i < verdicts.length; i++) {
      if (verdicts[i] == null) {
        return OptionalInt.empty();
      }
      if (verdicts[i] == SiteRules.Verdict.PASS) {
        return OptionalInt.of(i);
      }
    }
    return OptionalInt.empty();
  }

  /**
   * Stores the verdict of one candidate of a cell. A verdict that is already known is kept, since
   * it never changes.
   */
  public void record(
      LibraryType type, int cellX, int cellZ, int candidate, SiteRules.Verdict verdict) {
    Verdicts known =
        cells.computeIfAbsent(key(type, cellX, cellZ), k -> new Verdicts(cellX, cellZ, type));
    if (known.verdicts[candidate] == null) {
      known.verdicts[candidate] = verdict;
      markDirty();
    }
  }

  /** The verdicts of a cell's candidates in order, with null for each unknown one. */
  public SiteRules.Verdict[] verdicts(LibraryType type, int cellX, int cellZ) {
    Verdicts known = cells.get(key(type, cellX, cellZ));
    if (known == null) {
      return new SiteRules.Verdict[LibraryGrid.CANDIDATES_PER_CELL];
    }
    return known.verdicts.clone();
  }

  private static String key(LibraryType type, int cellX, int cellZ) {
    return type.id() + ":" + cellX + ":" + cellZ;
  }

  @Override
  public void readFromNBT(NBTTagCompound nbt) {
    cells.clear();
    NBTTagList list = nbt.getTagList(CELLS, 10);
    for (int i = 0; i < list.tagCount(); i++) {
      NBTTagCompound tag = list.getCompoundTagAt(i);
      LibraryType type = LibraryType.byId(tag.getString(TYPE));
      int cellX = tag.getInteger(X);
      int cellZ = tag.getInteger(Z);
      Verdicts known = new Verdicts(cellX, cellZ, type);
      NBTTagList verdicts = tag.getTagList(VERDICTS, 8);
      for (int k = 0; k < verdicts.tagCount() && k < known.verdicts.length; k++) {
        String name = verdicts.getStringTagAt(k);
        known.verdicts[k] = name.isEmpty() ? null : SiteRules.Verdict.valueOf(name);
      }
      cells.put(key(type, cellX, cellZ), known);
    }
  }

  @Override
  public NBTTagCompound writeToNBT(NBTTagCompound compound) {
    NBTTagList list = new NBTTagList();
    for (Verdicts known : cells.values()) {
      NBTTagCompound tag = new NBTTagCompound();
      tag.setString(TYPE, known.type.id());
      tag.setInteger(X, known.cellX);
      tag.setInteger(Z, known.cellZ);
      NBTTagList verdicts = new NBTTagList();
      for (SiteRules.Verdict verdict : known.verdicts) {
        verdicts.appendTag(new NBTTagString(verdict == null ? "" : verdict.name()));
      }
      tag.setTag(VERDICTS, verdicts);
      list.appendTag(tag);
    }
    compound.setTag(CELLS, list);
    return compound;
  }

  /** The verdicts of one cell. */
  private static final class Verdicts {
    final int cellX;
    final int cellZ;
    final LibraryType type;
    final SiteRules.Verdict[] verdicts = new SiteRules.Verdict[LibraryGrid.CANDIDATES_PER_CELL];

    Verdicts(int cellX, int cellZ, LibraryType type) {
      this.cellX = cellX;
      this.cellZ = cellZ;
      this.type = type;
    }
  }
}
