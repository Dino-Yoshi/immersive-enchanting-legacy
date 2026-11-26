package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/** Scenarios for the Creative Bookshelf: the block itself, and what it does to a table. */
final class CreativeBookshelfScenarios {

  private static final String ID = "creative_bookshelf";
  private static final String NAME = "Creative Bookshelf";
  private static final String ID_FULL = "immersiveenchanting:creative_bookshelf";
  private static final String SHARPNESS = "minecraft:sharpness";
  private static final Item ITEM = Item.getItemFromBlock(ModBlocks.CREATIVE_BOOKSHELF);
  private static final int OFFER_SETTLE_TICKS = 20;
  private static final int XP_LEVELS = 10;
  private static final int STACK_TICKS = 200;
  private static final int PLAYER_SLOTS_START = 3;
  private static final Item CACTUS = Item.getItemFromBlock(Blocks.CACTUS);

  private CreativeBookshelfScenarios() {}

  static List<Scenario> all() {
    return new ArrayList<>(
        Arrays.asList(
            new Scenario("creative-bookshelf-block", CreativeBookshelfScenarios::block),
            new Scenario("creative-bookshelf-unlocks", CreativeBookshelfScenarios::unlocks),
            new Scenario("creative-bookshelf-tool-tree", CreativeBookshelfScenarios::toolTree),
            new Scenario("creative-bookshelf-refused", CreativeBookshelfScenarios::refusedPurchase),
            new Scenario(
                "creative-bookshelf-shift-click", CreativeBookshelfScenarios::shiftClick)));
  }

  /** The block is in the enchanting tab with its name, places, and breaks into itself. */
  private static String block(Harness h) throws Exception {
    Block block = Block.REGISTRY.getObject(new ResourceLocation(ImmersiveEnchanting.MODID, ID));
    h.check(block != Blocks.AIR, "no " + ID + " block is registered");
    Item item = Item.getItemFromBlock(block);

    NonNullList<ItemStack> tab = NonNullList.create();
    h.onClient(
        () -> {
          ModCreativeTab.ENCHANTING.displayAllRelevantItems(tab);
          return null;
        });
    h.check(containsItem(tab, item), "the enchanting tab does not list the block");
    String name = h.onClient(() -> new ItemStack(item).getDisplayName());
    h.check(NAME.equals(name), "the item is named " + name + ", not " + NAME);

    BlockPos pos = new BlockPos(410, 4, 0);
    h.teleport(pos.getX() + 0.5, 4, pos.getZ() + 3.5, 180F, 0F);
    h.placeBlock(pos, block.getDefaultState());

    h.holdOnServer(new ItemStack(Items.DIAMOND_PICKAXE));
    boolean broken = h.onServer(() -> h.serverPlayer().interactionManager.tryHarvestBlock(pos));
    h.check(broken, "the survival player could not break the block with a pickaxe");
    h.check(
        h.onServer(() -> Harness.world().getBlockState(pos).getBlock() == Blocks.AIR),
        "the block is still there after it was broken");
    List<ItemStack> dropped = h.onServer(() -> droppedAround(pos));
    h.check(
        dropped.size() == 1 && dropped.get(0).getItem() == item,
        "the break dropped " + dropped + ", not one Creative Bookshelf");
    return "the block is in the enchanting tab as Creative Bookshelf, and breaks into itself";
  }

  /**
   * With Ancient Books required and none on the shelves, a table with a Creative Bookshelf in its
   * ring offers every enchantment up to two blocks above the table, and a table with one just
   * outside the ring offers none.
   */
  private static String unlocks(Harness h) throws Exception {
    h.check(
        h.onServer(() -> ServerConfig.areAncientBooksRequired()), "Ancient Books are not required");
    List<String> all =
        h.onServer(
            () -> {
              List<String> ids = new ArrayList<>();
              for (Enchantment enchantment : Enchantment.REGISTRY) {
                ids.add(enchantment.getRegistryName().toString());
              }
              return ids;
            });

    BlockPos inside = new BlockPos(420, 4, 0);
    placeTableAndShelf(h, inside, inside.east(2));
    List<String> offered = offeredAt(h, inside);
    h.check(
        new HashSet<>(offered).equals(new HashSet<>(all)),
        "inside the ring the table offers " + offered.size() + ", not all " + all.size());
    EnchantingScenarios.closeScreen(h);

    BlockPos outside = new BlockPos(430, 4, 0);
    placeTableAndShelf(h, outside, outside.east(3));
    List<String> beside = offeredAt(h, outside);
    h.check(beside.isEmpty(), "outside the ring the table offers " + beside);
    EnchantingScenarios.closeScreen(h);

    BlockPos twoUp = new BlockPos(440, 4, 20);
    placeTableAndShelf(h, twoUp, twoUp.east(2).up(2));
    List<String> fromTwoUp = offeredAt(h, twoUp);
    h.check(!fromTwoUp.isEmpty(), "a Creative Bookshelf two blocks up offers nothing");
    EnchantingScenarios.closeScreen(h);

    BlockPos threeUp = new BlockPos(450, 4, 20);
    placeTableAndShelf(h, threeUp, threeUp.east(2).up(3));
    List<String> fromThreeUp = offeredAt(h, threeUp);
    h.check(fromThreeUp.isEmpty(), "a Creative Bookshelf three blocks up offers " + fromThreeUp);
    EnchantingScenarios.closeScreen(h);
    return "a Creative Bookshelf in the ring offers all "
        + all.size()
        + " enchantments up to two blocks above the table, and none outside or three up";
  }

  /**
   * With a Creative Bookshelf in the tool slot the tree has one node for every enabled enchantment,
   * and a plain book in the same slot gives the same tree.
   */
  private static String toolTree(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 440);
    EnchantScenarios.give(h, ID_FULL, ITEM, 0, 1);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ITEM, 0, EnchantScenarios::tool);
    Set<String> enabled =
        new HashSet<>(h.onServer(() -> CostRegistry.server().enabledEnchantments()));
    h.check(!enabled.isEmpty(), "no enchantment is enabled");
    awaitOneNodePerEnchantment(h, enabled, "Creative Bookshelf");

    EnchantScenarios.clearToPlayer(h, EnchantScenarios::tool);
    EnchantScenarios.give(h, "minecraft:book", Items.BOOK, 0, 1);
    EnchantScenarios.load(h, Items.BOOK, 0, EnchantScenarios::tool);
    awaitOneNodePerEnchantment(h, enabled, "plain book");
    EnchantingScenarios.closeScreen(h);
    return "the tool slot tree has one node per enabled enchantment, for a Creative Bookshelf and"
        + " a plain book";
  }

  /**
   * Sharpness I is clicked with a Creative Bookshelf in the tool slot: it is refused, and the
   * shelf, lapis, cactus and experience are as they were.
   */
  private static String refusedPurchase(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 450);
    EnchantScenarios.give(h, ID_FULL, ITEM, 0, 1);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ITEM, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, CACTUS, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitClientNode(h, SHARPNESS, 1);
    EnchantScenarios.clickNode(h, SHARPNESS, 1);
    EnchantScenarios.awaitRefused(h);

    ItemStack tool = h.onServer(() -> EnchantScenarios.serverMenu(h).getToolSlot().getStack());
    h.check(tool.getItem() == ITEM, "the tool slot holds " + tool + ", not the shelf");
    h.check(!tool.isItemEnchanted(), "the shelf was enchanted");
    h.check(EnchantScenarios.fuelCount(h) == 10, "lapis is not 10");
    h.check(EnchantScenarios.costCount(h) == 10, "cactus is not 10");
    h.check(EnchantScenarios.experience(h) == XP_LEVELS, "experience is not 10");
    EnchantingScenarios.closeScreen(h);
    return "a Creative Bookshelf in the tool slot refuses Sharpness I, with nothing consumed";
  }

  /** Shift-clicking the Creative Bookshelf from the inventory puts it in the tool slot. */
  private static String shiftClick(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 460);
    EnchantScenarios.give(h, ID_FULL, ITEM, 0, 1);
    EnchantingScenarios.openTable(h, table);
    quickMoveFromPlayer(h, ITEM);
    h.awaitUntil(
        "the Creative Bookshelf to reach the tool slot",
        true,
        () -> EnchantScenarios.serverMenu(h).getToolSlot().getStack().getItem() == ITEM,
        STACK_TICKS);
    h.check(
        EnchantScenarios.serverMenu(h).getCostSlot().getStack().isEmpty(),
        "the Creative Bookshelf went to the cost slot");
    EnchantingScenarios.closeScreen(h);
    return "shift-click sends the Creative Bookshelf to the tool slot";
  }

  /** Waits until the tree has exactly one node per expected enchantment, and checks it. */
  private static void awaitOneNodePerEnchantment(Harness h, Set<String> expected, String what)
      throws Exception {
    h.awaitUntil("the " + what + " tree", false, () -> branchIds().equals(expected), STACK_TICKS);
    h.check(
        nodeCount() == expected.size(),
        "the " + what + " tree has " + nodeCount() + " nodes, not " + expected.size());
  }

  private static Set<String> branchIds() {
    Set<String> ids = new HashSet<>();
    for (Node node : allNodes()) {
      ids.add(node.branchId());
    }
    return ids;
  }

  private static int nodeCount() {
    return allNodes().size();
  }

  private static List<Node> allNodes() {
    EnchantingTableScreen screen = EnchantScenarios.screen();
    return screen == null
        ? new ArrayList<Node>()
        : screen.enchantingTab().branchManager().getAllNodes();
  }

  /** Quick-moves the first stack of the item from the player's inventory, as shift-click does. */
  private static void quickMoveFromPlayer(Harness h, Item item) throws Exception {
    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          Container container = mc.player.openContainer;
          for (Slot slot : container.inventorySlots) {
            if (slot.slotNumber >= PLAYER_SLOTS_START
                && slot.getHasStack()
                && slot.getStack().getItem() == item) {
              mc.playerController.windowClick(
                  container.windowId, slot.slotNumber, 0, ClickType.QUICK_MOVE, mc.player);
              return null;
            }
          }
          h.check(false, "no " + item.getRegistryName() + " in the player's inventory");
          return null;
        });
  }

  /** Places a table and a Creative Bookshelf, and leaves the player beside the table. */
  private static void placeTableAndShelf(Harness h, BlockPos table, BlockPos shelf)
      throws Exception {
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    h.placeBlock(shelf, ModBlocks.CREATIVE_BOOKSHELF.getDefaultState());
  }

  /** Opens the table and waits for the server's offer to reach the menu, then reads the offer. */
  private static List<String> offeredAt(Harness h, BlockPos table) throws Exception {
    EnchantingScenarios.openTable(h, table);
    h.awaitTicks(OFFER_SETTLE_TICKS);
    return h.onClient(
        () -> {
          Container menu = Minecraft.getMinecraft().player.openContainer;
          h.check(menu instanceof EnchantingTableMenu, "the open menu is not the table's");
          return ((EnchantingTableMenu) menu).getAvailableEnchantments();
        });
  }

  private static boolean containsItem(List<ItemStack> stacks, Item item) {
    for (ItemStack stack : stacks) {
      if (stack.getItem() == item) {
        return true;
      }
    }
    return false;
  }

  private static List<ItemStack> droppedAround(BlockPos pos) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem item :
        Harness.world().getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(2.0))) {
      stacks.add(item.getItem().copy());
      item.setDead();
    }
    return stacks;
  }
}
