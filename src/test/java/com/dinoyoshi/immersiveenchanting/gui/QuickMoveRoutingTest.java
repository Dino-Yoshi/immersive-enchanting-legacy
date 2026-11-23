package com.dinoyoshi.immersiveenchanting.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dinoyoshi.immersiveenchanting.gui.QuickMoveRouting.Destination;
import org.junit.jupiter.api.Test;

class QuickMoveRoutingTest {

  @Test
  void enchantableItemGoesToTheToolSlot() {
    assertEquals(Destination.TOOL, QuickMoveRouting.destinationFor(true, false));
  }

  @Test
  void enchantableFuelGoesToTheToolSlotFirst() {
    assertEquals(Destination.TOOL, QuickMoveRouting.destinationFor(true, true));
  }

  @Test
  void enchantingFuelGoesToTheFuelSlot() {
    assertEquals(Destination.FUEL, QuickMoveRouting.destinationFor(false, true));
  }

  @Test
  void anythingElseGoesToTheCostSlot() {
    assertEquals(Destination.COST, QuickMoveRouting.destinationFor(false, false));
  }
}
