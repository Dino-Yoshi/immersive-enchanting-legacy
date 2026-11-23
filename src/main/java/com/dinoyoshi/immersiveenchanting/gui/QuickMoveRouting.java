package com.dinoyoshi.immersiveenchanting.gui;

/** Picks the table slot a shift-clicked stack from the player's inventory goes to. */
final class QuickMoveRouting {

  private QuickMoveRouting() {}

  static Destination destinationFor(boolean enchantable, boolean enchantingFuel) {
    if (enchantable) {
      return Destination.TOOL;
    }
    if (enchantingFuel) {
      return Destination.FUEL;
    }
    return Destination.COST;
  }

  enum Destination {
    TOOL(0),
    FUEL(1),
    COST(2);

    private final int slot;

    Destination(int slot) {
      this.slot = slot;
    }

    int slot() {
      return slot;
    }
  }
}
