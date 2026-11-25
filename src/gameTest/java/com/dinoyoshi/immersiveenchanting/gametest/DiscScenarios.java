package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.block.ChiseledBookshelfBlock;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Each music disc, put into a jukebox the way a player does, starts its song. */
final class DiscScenarios {

  private static final String ARCANE_MEMORIES = "immersiveenchanting:arcane_memories";
  private static final String BIBLIOCLASM = "immersiveenchanting:biblioclasm";
  private static final String ARCANE_MEMORIES_ID = "immersiveenchanting:music_disc_arcane_memories";
  private static final String BIBLIOCLASM_ID = "immersiveenchanting:music_disc_biblioclasm";
  private static final String ARCANE_MEMORIES_LINE = "Alfie - Arcane Memories";
  private static final String BIBLIOCLASM_LINE = "Alfie - Biblioclasm";
  private static final int POWER_ON = 15;
  private static final int SETTLE_TICKS = 200;

  private DiscScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("music-discs-jukebox", DiscScenarios::jukebox),
        new Scenario("music-disc-shelf", DiscScenarios::shelfHoldsDisc),
        new Scenario("music-disc-looks", DiscScenarios::looks));
  }

  private static String jukebox(Harness h) throws Exception {
    play(
        h,
        ModItems.MUSIC_DISC_ARCANE_MEMORIES,
        ARCANE_MEMORIES,
        new BlockPos(0, 4, -40),
        "music-disc-now-playing");
    play(
        h,
        ModItems.MUSIC_DISC_BIBLIOCLASM,
        BIBLIOCLASM,
        new BlockPos(0, 4, -44),
        "music-disc-now-playing-biblioclasm");
    return "both discs start their songs in a jukebox, and a comparator reads 15 on the wire";
  }

  /**
   * The discs are in the mod's creative tab, last with Arcane Memories first, and not in vanilla's
   * Misc tab. Each is named Music Disc, is rare, and its tooltip gives its song. The survival
   * inventory with both discs is photographed, since the creative screen cannot be opened on a
   * chosen tab from here.
   */
  private static String looks(Harness h) throws Exception {
    NonNullList<ItemStack> tab = NonNullList.create();
    NonNullList<ItemStack> misc = NonNullList.create();
    h.onClient(
        () -> {
          ModCreativeTab.ENCHANTING.displayAllRelevantItems(tab);
          CreativeTabs.MISC.displayAllRelevantItems(misc);
          return null;
        });
    int last = tab.size() - 1;
    h.check(
        last >= 1
            && tab.get(last - 1).getItem() == ModItems.MUSIC_DISC_ARCANE_MEMORIES
            && tab.get(last).getItem() == ModItems.MUSIC_DISC_BIBLIOCLASM,
        "the enchanting tab does not end with Arcane Memories then Biblioclasm");

    Item[] discs = {ModItems.MUSIC_DISC_ARCANE_MEMORIES, ModItems.MUSIC_DISC_BIBLIOCLASM};
    String[] lines = {ARCANE_MEMORIES_LINE, BIBLIOCLASM_LINE};
    for (int i = 0; i < discs.length; i++) {
      Item disc = discs[i];
      ItemStack stack = new ItemStack(disc);
      String name = h.onClient(() -> stack.getDisplayName());
      h.check("Music Disc".equals(name), "the disc is named " + name + ", not Music Disc");
      h.check(
          disc.getRarity(stack) == EnumRarity.RARE,
          "the disc is not rare, so it is not aqua: " + disc.getRarity(stack));
      h.check(!holds(misc, disc), "vanilla's Misc tab lists " + name);
      List<String> tooltip = h.onClient(() -> Scenarios.tooltip(new ItemStack(disc)));
      h.check(
          Scenarios.hasText(tooltip, lines[i]),
          "no tooltip line reads " + lines[i] + " in " + tooltip);
    }

    String player = h.clientPlayerName();
    h.runServerCommand("give " + player + " " + ARCANE_MEMORIES_ID + " 1 0");
    h.runServerCommand("give " + player + " " + BIBLIOCLASM_ID + " 1 0");
    try {
      h.awaitUntil(
          "both discs to reach the client",
          false,
          () ->
              clientHolds(ModItems.MUSIC_DISC_ARCANE_MEMORIES)
                  && clientHolds(ModItems.MUSIC_DISC_BIBLIOCLASM),
          SETTLE_TICKS);
      h.onClient(
          () -> {
            Minecraft mc = Minecraft.getMinecraft();
            mc.displayGuiScreen(new GuiInventory(mc.player));
            return null;
          });
      h.screenshot("music-disc-inventory");
    } finally {
      h.onClient(
          () -> {
            Minecraft.getMinecraft().displayGuiScreen(null);
            return null;
          });
      h.runServerCommand("clear " + player + " " + ARCANE_MEMORIES_ID);
      h.runServerCommand("clear " + player + " " + BIBLIOCLASM_ID);
    }
    return "both discs are last in the enchanting tab, named, rare, with their song in the tooltip";
  }

  private static boolean holds(List<ItemStack> stacks, Item disc) {
    for (ItemStack stack : stacks) {
      if (stack.getItem() == disc) {
        return true;
      }
    }
    return false;
  }

  private static boolean clientHolds(Item disc) {
    return holds(Minecraft.getMinecraft().player.inventory.mainInventory, disc);
  }

  /**
   * Builds a jukebox, a comparator reading it and wire beyond the comparator. A diode's facing is
   * its input side, so the comparator faces west, toward the jukebox. The disc is clicked into the
   * jukebox with the player's main hand, as a player would, and ejected again. The HUD shows the
   * "Now playing" line once the song starts, and that frame is saved as shot.
   */
  private static void play(Harness h, Item disc, String song, BlockPos jukebox, String shot)
      throws Exception {
    BlockPos comparator = jukebox.east();
    BlockPos wire = comparator.east();
    h.teleport(jukebox.getX() + 0.5, jukebox.getY(), jukebox.getZ() + 3.5, 180F, 20F);
    h.placeBlock(jukebox, Blocks.JUKEBOX.getDefaultState());
    h.placeBlock(
        comparator,
        Blocks.UNPOWERED_COMPARATOR
            .getDefaultState()
            .withProperty(BlockHorizontal.FACING, EnumFacing.WEST));
    h.placeBlock(wire, Blocks.REDSTONE_WIRE.getDefaultState());

    h.holdOnServer(new ItemStack(disc));
    SoundRecorder.clear();
    h.check(
        h.rightClick(jukebox, EnumFacing.UP, 0.5, 1.0, 0.5) == EnumActionResult.SUCCESS,
        "the jukebox refused " + song);
    h.awaitUntil("the jukebox to start " + song, false, () -> heard(song), SETTLE_TICKS);
    h.screenshot(shot);
    h.awaitUntil(
        "the comparator to read " + POWER_ON + " on the wire beside " + song,
        true,
        () -> wirePower(wire) == POWER_ON,
        SETTLE_TICKS);

    h.holdOnServer(ItemStack.EMPTY);
    h.check(
        h.rightClick(jukebox, EnumFacing.UP, 0.5, 1.0, 0.5) == EnumActionResult.SUCCESS,
        "the jukebox refused to eject " + song);
    // The click reaches the server a tick or more later, so the server is polled.
    h.awaitUntil("the jukebox to eject " + song, true, () -> !holdsRecord(jukebox), SETTLE_TICKS);
    h.awaitUntil("the ejected disc to drop beside the jukebox", true, () -> dropped(jukebox), 40);

    h.placeBlock(wire, Blocks.AIR.getDefaultState());
    h.placeBlock(comparator, Blocks.AIR.getDefaultState());
    h.placeBlock(jukebox, Blocks.AIR.getDefaultState());
    h.onServer(
        () -> {
          for (EntityItem item : droppedItems(jukebox)) {
            item.setDead();
          }
          return null;
        });
  }

  /**
   * A disc stocked in a library shelf shows its slot as full. A click with an empty hand takes it
   * out by the slot aimed at, a disc clicked on an empty slot stays in hand, and breaking the shelf
   * drops the disc.
   */
  private static String shelfHoldsDisc(Harness h) throws Exception {
    BlockPos shelf = new BlockPos(150, 4, -20);
    Scenarios.placeShelf(h, shelf);

    stockDisc(h, shelf, 1, ModItems.MUSIC_DISC_ARCANE_MEMORIES);
    h.awaitUntil(
        "the server to show slot 1 occupied",
        true,
        () -> occupied(Harness.world(), shelf, 1),
        SETTLE_TICKS);
    h.awaitUntil(
        "the client to show slot 1 occupied",
        false,
        () -> occupied(Minecraft.getMinecraft().world, shelf, 1),
        SETTLE_TICKS);

    h.holdOnServer(ItemStack.EMPTY);
    h.check(
        Scenarios.useSlot(h, shelf, 1) == EnumActionResult.SUCCESS,
        "the shelf refused a click on its disc");
    h.awaitUntil(
        "the empty hand to get the disc and slot 1 to empty",
        true,
        () ->
            holdsDisc(h, ModItems.MUSIC_DISC_ARCANE_MEMORIES)
                && !occupied(Harness.world(), shelf, 1),
        SETTLE_TICKS);

    h.holdOnServer(new ItemStack(ModItems.MUSIC_DISC_BIBLIOCLASM));
    h.check(
        Scenarios.useSlot(h, shelf, 4) == EnumActionResult.SUCCESS,
        "the shelf refused a click on an empty slot");
    h.awaitTicks(20);
    h.check(
        h.onServer(() -> !occupied(Harness.world(), shelf, 4)), "a disc went into an empty slot");
    h.check(
        h.onServer(() -> holdsDisc(h, ModItems.MUSIC_DISC_BIBLIOCLASM)),
        "the disc left the hand after a click on an empty slot");

    h.holdOnServer(ItemStack.EMPTY);
    stockDisc(h, shelf, 2, ModItems.MUSIC_DISC_ARCANE_MEMORIES);
    h.awaitUntil(
        "the server to show slot 2 occupied",
        true,
        () -> occupied(Harness.world(), shelf, 2),
        SETTLE_TICKS);
    boolean broken = h.onServer(() -> h.serverPlayer().interactionManager.tryHarvestBlock(shelf));
    h.check(broken, "the survival player could not break the shelf");
    h.awaitUntil(
        "the disc to drop beside the shelf",
        true,
        () -> droppedDisc(shelf, ModItems.MUSIC_DISC_ARCANE_MEMORIES),
        40);
    h.onServer(
        () -> {
          for (EntityItem item : droppedItems(shelf)) {
            item.setDead();
          }
          return null;
        });
    return "a stocked disc shows its slot full, comes out by a click, and drops with the shelf";
  }

  private static void stockDisc(Harness h, BlockPos shelf, int slot, Item disc) throws Exception {
    h.onServer(
        () -> {
          ChiseledBookshelfBlockEntity tile =
              (ChiseledBookshelfBlockEntity) Harness.world().getTileEntity(shelf);
          tile.stock(slot, new ItemStack(disc));
          return null;
        });
  }

  /** Whether the slot shows a book, as the blockstate reports it for the given world. */
  private static boolean occupied(World world, BlockPos shelf, int slot) {
    return world
        .getBlockState(shelf)
        .getActualState(world, shelf)
        .getValue(ChiseledBookshelfBlock.slotOccupied(slot));
  }

  /** Whether the server player holds one of the disc in the main hand. */
  private static boolean holdsDisc(Harness h, Item disc) {
    ItemStack held = h.serverPlayer().getHeldItemMainhand();
    return held.getItem() == disc && held.getCount() == 1;
  }

  private static boolean droppedDisc(BlockPos shelf, Item disc) {
    for (EntityItem item : droppedItems(shelf)) {
      if (item.getItem().getItem() == disc) {
        return true;
      }
    }
    return false;
  }

  private static boolean holdsRecord(BlockPos jukebox) {
    return Harness.world().getBlockState(jukebox).getValue(BlockJukebox.HAS_RECORD);
  }

  private static boolean dropped(BlockPos jukebox) {
    return !droppedItems(jukebox).isEmpty();
  }

  private static List<EntityItem> droppedItems(BlockPos jukebox) {
    return Harness.world()
        .getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(jukebox).grow(3));
  }

  private static boolean heard(String song) {
    for (SoundRecorder.Played played : SoundRecorder.heard()) {
      if (played.name.equals(song)) {
        return true;
      }
    }
    return false;
  }

  private static int wirePower(BlockPos wire) {
    return Harness.world().getBlockState(wire).getValue(BlockRedstoneWire.POWER);
  }
}
