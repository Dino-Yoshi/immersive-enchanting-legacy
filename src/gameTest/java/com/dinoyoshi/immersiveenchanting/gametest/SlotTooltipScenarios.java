package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

/** Scenarios for hovering item slots of the enchanting table: which item's tooltip is drawn. */
final class SlotTooltipScenarios {

  private static final int LAPIS_META = 4;
  private static final int PLAYER_SLOTS_START = 3;

  private SlotTooltipScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("slot-tooltip-inventory", SlotTooltipScenarios::inventory),
        new Scenario("slot-tooltip-tool-slot", SlotTooltipScenarios::toolSlot),
        new Scenario("slot-tooltip-empty-slot", SlotTooltipScenarios::emptySlot));
  }

  /** Hovering a lapis stack in the player's inventory draws the lapis tooltip. */
  private static String inventory(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3700);
    EnchantingScenarios.openTable(h, table);
    List<ItemStack> shown = hover(h, SlotTooltipScenarios::lapisInInventory);
    h.check(contains(shown, Items.DYE, LAPIS_META), "hovering the lapis drew " + describe(shown));
    EnchantingScenarios.closeScreen(h);
    return "hovering an inventory item draws its tooltip";
  }

  /** Hovering the sword in the tool slot draws the sword's tooltip. */
  private static String toolSlot(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3720);
    EnchantScenarios.give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    List<ItemStack> shown = hover(h, EnchantScenarios::tool);
    h.check(
        contains(shown, Items.DIAMOND_SWORD, 0), "hovering the tool slot drew " + describe(shown));
    EnchantingScenarios.closeScreen(h);
    return "hovering the tool slot draws the tool's tooltip";
  }

  /** Hovering the empty fuel slot draws no item tooltip. */
  private static String emptySlot(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3740);
    EnchantingScenarios.openTable(h, table);
    List<ItemStack> shown = hover(h, EnchantScenarios::fuel);
    h.check(shown.isEmpty(), "hovering the empty fuel slot drew " + describe(shown));
    EnchantingScenarios.closeScreen(h);
    return "hovering an empty slot draws no item tooltip";
  }

  /** Draws the table twice, the second time with the cursor over the slot, as a mouse does. */
  private static List<ItemStack> hover(Harness h, Function<EnchantingTableMenu, Slot> target)
      throws Exception {
    return h.onClient(
        () -> {
          EnchantingTableScreen screen = EnchantScenarios.screen();
          Slot slot = target.apply(EnchantScenarios.clientMenu());
          int x = screen.originX() + slot.xPos + 8;
          int y = screen.originY() + slot.yPos + 8;
          ItemTooltipRecorder.clear();
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          return ItemTooltipRecorder.stacks();
        });
  }

  private static Slot lapisInInventory(EnchantingTableMenu menu) {
    for (int i = PLAYER_SLOTS_START; i < menu.inventorySlots.size(); i++) {
      Slot slot = menu.getSlot(i);
      ItemStack stack = slot.getStack();
      if (stack.getItem() == Items.DYE && stack.getMetadata() == LAPIS_META) {
        return slot;
      }
    }
    throw new IllegalStateException("no lapis in the player's inventory");
  }

  private static boolean contains(List<ItemStack> stacks, Item item, int meta) {
    for (ItemStack stack : stacks) {
      if (stack.getItem() == item && stack.getMetadata() == meta) {
        return true;
      }
    }
    return false;
  }

  private static String describe(List<ItemStack> stacks) {
    if (stacks.isEmpty()) {
      return "no item tooltip";
    }
    StringBuilder names = new StringBuilder();
    for (ItemStack stack : stacks) {
      names.append(names.length() == 0 ? "" : ", ").append(stack.getItem().getRegistryName());
    }
    return names.toString();
  }
}
