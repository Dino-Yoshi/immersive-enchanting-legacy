package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/** Scenarios for replicating an Ancient Book at the table: what a success takes and drops. */
final class ReplicateScenarios {

  private static final String REPLICATE = "immersiveenchanting:replicate";
  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String SHARPNESS_BOOK = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final int XP_LEVELS = 10;
  private static final int TOOL_SLOT = 0;
  private static final int FUEL_SLOT = 1;
  private static final int COST_SLOT = 2;
  private static final int SETTLE_TICKS = 40;
  private static final double DROP_REACH = 3.0;

  private ReplicateScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("replicate", ReplicateScenarios::replicate),
        new Scenario("replicate-unaffordable", ReplicateScenarios::unaffordable));
  }

  /**
   * A Sharpness Ancient Book, 10 levels, a book and quill and a lapis: the node takes all of it,
   * drops the original and a replicated copy, and closes the table.
   */
  private static String replicate(Harness h) throws Exception {
    BlockPos table = setUp(h, 640, XP_LEVELS);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, Items.WRITABLE_BOOK, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitClientNode(h, REPLICATE, 1);

    NodeScenarios.Snapshot shown = NodeScenarios.hover(h, REPLICATE);
    String title = shown.title.replaceAll("§[0-9a-fk-or]", "");
    h.check(
        REPLICATE.equals(shown.tooltipBranch) && "Replicate".equals(title),
        "the replicate tooltip shows " + shown.tooltipBranch + " " + shown.title);
    NodeScenarios.screenshotWithHover(h, "replicate-node", shown.mouseX, shown.mouseY);

    EnchantScenarios.clickNode(h, REPLICATE, 1);
    awaitScreenClosed(h);
    h.awaitUntil(
        "the two copies to drop", true, () -> droppedEntities(table).size() == 2, SETTLE_TICKS * 5);

    List<ItemStack> copies = h.onServer(() -> droppedStacks(table));
    h.check(copies.size() == 2, "there are " + copies.size() + " dropped copies, not 2");
    int replicated = 0;
    for (ItemStack copy : copies) {
      h.check(copy.getItem() == ModItems.ANCIENT_BOOK, "a dropped copy is not an Ancient Book");
      h.check(
          EnchantmentUtil.getStoredEnchantment(copy) == Enchantments.SHARPNESS,
          "a dropped copy lost its Sharpness");
      h.check(copy.getCount() == 1, "a dropped copy has " + copy.getCount() + " books");
      if (EnchantmentUtil.isReplicated(copy)) {
        replicated++;
      }
    }
    h.check(replicated == 1, replicated + " dropped copies are replicated, not 1");

    h.check(experience(h) == 0, "experience is " + experience(h) + ", not 0");
    h.check(playerCount(h, Items.WRITABLE_BOOK, 0) == 0, "a book and quill was returned");
    ItemStack fuel = tableStack(h, table, FUEL_SLOT);
    h.check(
        fuel.getItem() == Items.DYE && fuel.getCount() == 9,
        "the table holds " + fuel.getCount() + " lapis, not 9");
    h.check(tableStack(h, table, COST_SLOT).isEmpty(), "the book and quill is still in the table");
    h.check(toolSlotEmpty(h, table), "the tool slot still holds an item");
    return "replicate drops the original and one replicated copy, takes 10 levels, a book and quill"
        + " and a lapis, and closes the table";
  }

  /** With 5 levels the node is refused: nothing is consumed or dropped and the table stays open. */
  private static String unaffordable(Harness h) throws Exception {
    BlockPos table = setUp(h, 660, 5);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, Items.WRITABLE_BOOK, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitClientNode(h, REPLICATE, 1);

    EnchantScenarios.clickNode(h, REPLICATE, 1);
    h.awaitTicks(SETTLE_TICKS);

    h.check(
        h.onClient(() -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        "the table closed although replicate was refused");
    h.check(
        h.onServer(() -> serverMenu(h).getToolSlot().getStack().getItem() == ModItems.ANCIENT_BOOK),
        "the Ancient Book left the tool slot");
    h.check(
        h.onServer(() -> droppedEntities(table).isEmpty()),
        "a copy dropped although replicate was refused");
    h.check(experience(h) == 5, "experience is " + experience(h) + ", not 5");
    h.check(
        h.onServer(() -> serverMenu(h).getFuelSlot().getStack().getCount()) == 10,
        "lapis was consumed");
    h.check(
        h.onServer(() -> serverMenu(h).getCostSlot().getStack().getCount()) == 1,
        "the book and quill was consumed");
    EnchantingScenarios.closeScreen(h);
    return "replicate with 5 levels is refused with nothing consumed or dropped";
  }

  /** Places the table and gives the player the Ancient Book, a book and quill, lapis and XP. */
  private static BlockPos setUp(Harness h, int x, int levels) throws Exception {
    BlockPos table = new BlockPos(x, 4, 0);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());

    String player = h.clientPlayerName();
    h.runServerCommand("clear " + player);
    h.onServer(
        () -> {
          EntityPlayerMP player1 = h.serverPlayer();
          player1.experienceLevel = 0;
          player1.addExperienceLevel(levels);
          return null;
        });
    EnchantScenarios.give(h, "minecraft:dye", Items.DYE, 4, 10);
    EnchantScenarios.give(h, "minecraft:writable_book", Items.WRITABLE_BOOK, 0, 1);
    h.runServerCommand("give " + player + " " + ANCIENT_BOOK + " 1 0 " + SHARPNESS_BOOK);
    h.awaitUntil(
        "the Ancient Book to reach the client",
        false,
        () ->
            Minecraft.getMinecraft()
                .player
                .inventory
                .hasItemStack(new ItemStack(ModItems.ANCIENT_BOOK)),
        200);
    return table;
  }

  private static void awaitScreenClosed(Harness h) throws Exception {
    h.awaitUntil(
        "the table screen to close",
        false,
        () -> !(Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        200);
  }

  private static List<EntityItem> droppedEntities(BlockPos table) {
    WorldServer world = Harness.world();
    AxisAlignedBB box = new AxisAlignedBB(table).grow(DROP_REACH);
    return new ArrayList<>(world.getEntitiesWithinAABB(EntityItem.class, box));
  }

  private static List<ItemStack> droppedStacks(BlockPos table) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem entity : droppedEntities(table)) {
      stacks.add(entity.getItem());
    }
    return stacks;
  }

  private static boolean toolSlotEmpty(Harness h, BlockPos table) throws Exception {
    return tableStack(h, table, TOOL_SLOT).isEmpty();
  }

  /** A copy of what the table holds in a slot, read from the server's table inventory. */
  private static ItemStack tableStack(Harness h, BlockPos table, int slot) throws Exception {
    return h.onServer(
        () ->
            TableInventoryCapability.get(Harness.world().getTileEntity(table))
                .getStack(slot)
                .copy());
  }

  private static int playerCount(Harness h, net.minecraft.item.Item item, int meta)
      throws Exception {
    return h.onServer(
        () -> {
          int total = 0;
          for (ItemStack stack : h.serverPlayer().inventory.mainInventory) {
            if (stack.getItem() == item && stack.getMetadata() == meta) {
              total += stack.getCount();
            }
          }
          return total;
        });
  }

  private static int experience(Harness h) throws Exception {
    return h.onServer(() -> h.serverPlayer().experienceLevel);
  }

  private static EnchantingTableMenu serverMenu(Harness h) {
    Container container = h.serverPlayer().openContainer;
    return (EnchantingTableMenu) container;
  }
}
