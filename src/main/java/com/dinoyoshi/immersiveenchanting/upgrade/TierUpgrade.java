package com.dinoyoshi.immersiveenchanting.upgrade;

/** One tier upgrade: the enchantment it starts from, the one it gives, and the level it gives. */
public final class TierUpgrade {

  private final String fromId;
  private final String toId;
  private final int resultLevel;

  public TierUpgrade(String fromId, String toId, int resultLevel) {
    this.fromId = fromId;
    this.toId = toId;
    this.resultLevel = resultLevel;
  }

  public String fromId() {
    return fromId;
  }

  public String toId() {
    return toId;
  }

  public int resultLevel() {
    return resultLevel;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof TierUpgrade)) {
      return false;
    }
    TierUpgrade that = (TierUpgrade) other;
    return fromId.equals(that.fromId) && toId.equals(that.toId) && resultLevel == that.resultLevel;
  }

  @Override
  public int hashCode() {
    return (fromId.hashCode() * 31 + toId.hashCode()) * 31 + resultLevel;
  }

  @Override
  public String toString() {
    return fromId + " -> " + toId + " at " + resultLevel;
  }
}
