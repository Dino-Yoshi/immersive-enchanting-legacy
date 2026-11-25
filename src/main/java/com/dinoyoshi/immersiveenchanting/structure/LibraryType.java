package com.dinoyoshi.immersiveenchanting.structure;

/** The three Ancient Library types, with upstream's random_spread placement values. */
public enum LibraryType {
  DESERT("desert", 482739615, 50, 20),
  JUNGLE("jungle", 356890271, 50, 20),
  END("end", 917264038, 50, 20);

  private final String id;
  private final int salt;
  private final int spacing;
  private final int separation;

  LibraryType(String id, int salt, int spacing, int separation) {
    this.id = id;
    this.salt = salt;
    this.spacing = spacing;
    this.separation = separation;
  }

  /** The type with the given id, or null when no type has it. */
  public static LibraryType byId(String id) {
    for (LibraryType type : values()) {
      if (type.id.equals(id)) {
        return type;
      }
    }
    return null;
  }

  /** Lowercase name used by commands, such as "desert". */
  public String id() {
    return id;
  }

  public int salt() {
    return salt;
  }

  /** Grid cell size in chunks. */
  public int spacing() {
    return spacing;
  }

  /** Upstream's separation in chunks. Candidates are drawn from the window spacing - separation. */
  public int separation() {
    return separation;
  }
}
