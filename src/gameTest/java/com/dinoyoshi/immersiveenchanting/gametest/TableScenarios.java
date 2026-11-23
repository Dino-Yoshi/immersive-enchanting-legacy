package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Scenarios for the table GUI, its inventory and what breaking the table does to it. */
final class TableScenarios {

  private static final int TOOL = 0;
  private static final int FUEL = 1;
  private static final int COST = 2;
  private static final net.minecraft.item.Item CACTUS = Item.getItemFromBlock(Blocks.CACTUS);

  private TableScenarios() {}

  static List<Scenario> all() {
    return new ArrayList<>(
        Arrays.asList(
            new Scenario("open-table", TableScenarios::openTable),
            new Scenario("load-tool-slot", TableScenarios::loadToolSlot),
            new Scenario("shift-click-routing", TableScenarios::shiftClickRouting),
            new Scenario("table-persists", TableScenarios::tablePersists),
            new Scenario("break-drops", TableScenarios::breakDrops),
            new Scenario("table-item-renderer", TableScenarios::tableItemRenderer)));
  }

  /** Right-clicking a vanilla table opens the mod's screen, and the vanilla screen never opens. */
  private static String openTable(Harness h) throws Exception {
    BlockPos table = new BlockPos(20, 4, 0);
    placeTable(h, table);
    openTable(h, table);
    h.check(
        h.onClient(() -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        "the table did not open the mod's screen");
    h.check(
        h.onClient(() -> !(Minecraft.getMinecraft().currentScreen instanceof GuiEnchantment)),
        "the vanilla enchanting screen opened");
    h.check(
        h.onClient(
            () -> {
              Container menu = Minecraft.getMinecraft().player.openContainer;
              return menu instanceof EnchantingTableMenu
                  && ((EnchantingTableMenu) menu).getToolSlot() != null
                  && ((EnchantingTableMenu) menu).getFuelSlot() != null
                  && ((EnchantingTableMenu) menu).getCostSlot() != null;
            }),
        "the open menu does not have the three table slots");
    h.screenshot("open-table");
    closeScreen(h);
    String nodes = NodeScenarios.referenceNodes(h);
    return "right-click opens the mod's screen with three table slots, never the vanilla one; "
        + nodes;
  }

  /** Sword, lapis and cactus are placed into the tool, fuel and cost slots by clicking. */
  private static String loadToolSlot(Harness h) throws Exception {
    BlockPos table = new BlockPos(24, 4, 0);
    giveLoadout(h);
    placeTable(h, table);
    openTable(h, table);

    moveFromPlayer(h, table, Items.DIAMOND_SWORD, TOOL);
    moveFromPlayer(h, table, Items.DYE, FUEL);
    moveFromPlayer(h, table, CACTUS, COST);
    awaitTableSlots(h, table);
    h.screenshot("load-tool-slot");
    closeScreen(h);
    return "sword, lapis and cactus are in the tool, fuel and cost slots";
  }

  /** Shift-click sends each stack to its own table slot. */
  private static String shiftClickRouting(Harness h) throws Exception {
    BlockPos table = new BlockPos(28, 4, 0);
    giveLoadout(h);
    placeTable(h, table);
    openTable(h, table);

    shiftClickFromPlayer(h, Items.DIAMOND_SWORD);
    awaitSlot(h, table, TOOL, Items.DIAMOND_SWORD);
    shiftClickFromPlayer(h, Items.DYE);
    awaitSlot(h, table, FUEL, Items.DYE);
    shiftClickFromPlayer(h, CACTUS);
    awaitSlot(h, table, COST, CACTUS);
    closeScreen(h);
    return "shift-click sends the sword to the tool slot, lapis to fuel and cactus to cost";
  }

  /** Items stay in the table after the screen closes, after a reload and when reopened. */
  private static String tablePersists(Harness h) throws Exception {
    BlockPos table = new BlockPos(32, 4, 0);
    giveLoadout(h);
    placeTable(h, table);
    openTable(h, table);
    moveFromPlayer(h, table, Items.DIAMOND_SWORD, TOOL);
    moveFromPlayer(h, table, Items.DYE, FUEL);
    moveFromPlayer(h, table, CACTUS, COST);
    awaitTableSlots(h, table);
    closeScreen(h);

    openTable(h, table);
    h.check(
        h.onClient(() -> menuItem(TOOL)) == Items.DIAMOND_SWORD,
        "the reopened table lost the sword");
    closeScreen(h);

    h.reloadWorld();
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    awaitTableSlots(h, table);
    h.awaitUntil(
        "the client to have the reloaded table items",
        false,
        () -> clientSlotItem(table, TOOL) == Items.DIAMOND_SWORD,
        400);
    return "table items survive closing, a world reload and reach the client";
  }

  /** Breaking the table drops its stored items and empties the table. */
  private static String breakDrops(Harness h) throws Exception {
    BlockPos table = new BlockPos(36, 4, 0);
    giveLoadout(h);
    placeTable(h, table);
    openTable(h, table);
    moveFromPlayer(h, table, Items.DIAMOND_SWORD, TOOL);
    moveFromPlayer(h, table, Items.DYE, FUEL);
    moveFromPlayer(h, table, CACTUS, COST);
    awaitTableSlots(h, table);
    closeScreen(h);

    boolean broken = h.onServer(() -> h.serverPlayer().interactionManager.tryHarvestBlock(table));
    h.check(broken, "the survival player could not break the table");
    h.check(
        h.onServer(() -> Harness.world().getBlockState(table).getBlock() == Blocks.AIR),
        "the table is still there after it was broken");

    List<ItemStack> dropped = h.onServer(() -> droppedAround(table));
    h.check(containsItem(dropped, Items.DIAMOND_SWORD), "no sword dropped: " + dropped);
    h.check(containsItem(dropped, Items.DYE), "no lapis dropped: " + dropped);
    h.check(containsItem(dropped, CACTUS), "no cactus dropped: " + dropped);
    h.check(dropped.size() == 3, "unexpected drops: " + dropped);
    h.check(
        h.onServer(
            () -> TableInventoryCapability.get(Harness.world().getTileEntity(table)) == null),
        "the table still holds an inventory after it was broken");
    return "breaking the table drops the sword, lapis and cactus and clears the table";
  }

  /** The stored tool floats above the table once the book has opened on the client. */
  private static String tableItemRenderer(Harness h) throws Exception {
    BlockPos table = new BlockPos(60, 4, 0);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.0, 180F, 15F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    h.onServer(
        () -> {
          TileEntity tile = Harness.world().getTileEntity(table);
          inventory(Harness.world(), table).setStack(TOOL, new ItemStack(Items.DIAMOND_SWORD));
          ModPackets.broadcastTableInventory(tile);
          return null;
        });
    awaitSlot(h, table, TOOL, Items.DIAMOND_SWORD);

    h.awaitUntil("the client book to open", false, () -> clientBookSpread(table) >= 0.95F, 400);
    h.check(
        clientSlotItem(table, TOOL) == Items.DIAMOND_SWORD,
        "the client lost the sword in the tool slot");
    h.screenshot("table-item-renderer");
    return "the sword is in the client table as the book opens, and the frame is captured";
  }

  // Setup.

  /** A clean inventory with a diamond sword, 10 lapis (dye 4) and 10 cactus. */
  private static void giveLoadout(Harness h) throws Exception {
    String player = h.clientPlayerName();
    h.runServerCommand("clear " + player);
    h.runServerCommand("give " + player + " minecraft:diamond_sword 1 0");
    h.runServerCommand("give " + player + " minecraft:dye 10 4");
    h.runServerCommand("give " + player + " minecraft:cactus 10 0");
    h.awaitUntil(
        "the loadout to reach the client",
        false,
        () -> clientInventoryIndex(CACTUS) >= 0 && clientInventoryIndex(Items.DYE) >= 0,
        200);
  }

  private static void placeTable(Harness h, BlockPos table) throws Exception {
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
  }

  /** Right-clicks the table, as a player does, and waits for the mod's screen to open. */
  private static void openTable(Harness h, BlockPos table) throws Exception {
    EnumActionResult result = h.rightClick(table, EnumFacing.UP, 0.5, 1.0, 0.5);
    h.check(result == EnumActionResult.SUCCESS, "the right-click was not handled: " + result);
    h.awaitUntil(
        "the table screen to open",
        false,
        () -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen,
        200);
  }

  private static void closeScreen(Harness h) throws Exception {
    h.onClient(
        () -> {
          Minecraft.getMinecraft().player.closeScreen();
          return null;
        });
    h.awaitUntil(
        "the table screen to close",
        false,
        () -> !(Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        200);
  }

  // Clicking, the way a player does.

  /** Picks the item up from the player's inventory, then clicks the table slot to put it down. */
  private static void moveFromPlayer(
      Harness h, BlockPos table, net.minecraft.item.Item item, int tableSlot) throws Exception {
    int from = containerSlotOf(h, item);
    click(h, from, 0, ClickType.PICKUP);
    click(h, tableSlot, 0, ClickType.PICKUP);
    awaitSlot(h, table, tableSlot, item);
  }

  private static void shiftClickFromPlayer(Harness h, net.minecraft.item.Item item)
      throws Exception {
    click(h, containerSlotOf(h, item), 0, ClickType.QUICK_MOVE);
  }

  private static void click(Harness h, int slot, int button, ClickType type) throws Exception {
    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          mc.playerController.windowClick(
              mc.player.openContainer.windowId, slot, button, type, mc.player);
          return null;
        });
  }

  /** The container slot of the first client inventory stack of this item, in the table menu. */
  private static int containerSlotOf(Harness h, net.minecraft.item.Item item) throws Exception {
    int inventorySlot = clientInventoryIndex(item);
    h.check(inventorySlot >= 0, "the player has no " + item.getRegistryName());
    return inventorySlot < 9 ? 30 + inventorySlot : inventorySlot - 6;
  }

  private static int clientInventoryIndex(net.minecraft.item.Item item) {
    net.minecraft.entity.player.InventoryPlayer inventory =
        Minecraft.getMinecraft().player.inventory;
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      if (inventory.getStackInSlot(slot).getItem() == item) {
        return slot;
      }
    }
    return -1;
  }

  // Observation.

  private static void awaitTableSlots(Harness h, BlockPos table) throws Exception {
    awaitSlot(h, table, TOOL, Items.DIAMOND_SWORD);
    awaitSlot(h, table, FUEL, Items.DYE);
    awaitSlot(h, table, COST, CACTUS);
  }

  /** Waits until the server and the client both show the item in the table slot. */
  private static void awaitSlot(Harness h, BlockPos table, int slot, net.minecraft.item.Item item)
      throws Exception {
    h.awaitUntil(
        "the server table slot " + slot + " to hold " + item.getRegistryName(),
        true,
        () -> serverSlotItem(table, slot) == item,
        200);
    h.awaitUntil(
        "the client table slot " + slot + " to hold " + item.getRegistryName(),
        false,
        () -> clientSlotItem(table, slot) == item,
        200);
  }

  private static net.minecraft.item.Item serverSlotItem(BlockPos table, int slot) {
    IEnchantingTableInventory inventory = inventory(Harness.world(), table);
    return inventory == null ? null : inventory.getStack(slot).getItem();
  }

  private static float clientBookSpread(BlockPos table) {
    TileEntity tile = Minecraft.getMinecraft().world.getTileEntity(table);
    return tile instanceof TileEntityEnchantmentTable
        ? ((TileEntityEnchantmentTable) tile).bookSpread
        : 0F;
  }

  private static net.minecraft.item.Item clientSlotItem(BlockPos table, int slot) {
    IEnchantingTableInventory inventory = inventory(Minecraft.getMinecraft().world, table);
    return inventory == null ? null : inventory.getStack(slot).getItem();
  }

  /** The item in a table slot of the open menu, as the client's screen shows it. */
  private static net.minecraft.item.Item menuItem(int slot) {
    Container menu = Minecraft.getMinecraft().player.openContainer;
    Slot tableSlot = menu.getSlot(slot);
    return tableSlot.getStack().getItem();
  }

  private static IEnchantingTableInventory inventory(World world, BlockPos table) {
    TileEntity tile = world.getTileEntity(table);
    return TableInventoryCapability.get(tile);
  }

  private static List<ItemStack> droppedAround(BlockPos table) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem item :
        Harness.world()
            .getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(table).grow(2.0))) {
      stacks.add(item.getItem().copy());
      item.setDead();
    }
    return stacks;
  }

  private static boolean containsItem(List<ItemStack> stacks, net.minecraft.item.Item item) {
    for (ItemStack stack : stacks) {
      if (stack.getItem() == item) {
        return true;
      }
    }
    return false;
  }
}
