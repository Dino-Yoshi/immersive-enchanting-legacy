package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/** Each music disc, put into a jukebox the way a player does, starts its song. */
final class DiscScenarios {

  private static final String ARCANE_MEMORIES = "immersiveenchanting:arcane_memories";
  private static final String BIBLIOCLASM = "immersiveenchanting:biblioclasm";
  private static final int POWER_ON = 15;
  private static final int SETTLE_TICKS = 200;

  private DiscScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(new Scenario("music-discs-jukebox", DiscScenarios::jukebox));
  }

  private static String jukebox(Harness h) throws Exception {
    play(h, ModItems.MUSIC_DISC_ARCANE_MEMORIES, ARCANE_MEMORIES, new BlockPos(0, 4, -40));
    play(h, ModItems.MUSIC_DISC_BIBLIOCLASM, BIBLIOCLASM, new BlockPos(0, 4, -44));
    return "both discs start their songs in a jukebox, and a comparator reads 15 on the wire";
  }

  /**
   * Builds a jukebox, a comparator reading it and wire beyond the comparator. A diode's facing is
   * its input side, so the comparator faces west, toward the jukebox. The disc is clicked into the
   * jukebox with the player's main hand, as a player would, and ejected again.
   */
  private static void play(Harness h, Item disc, String song, BlockPos jukebox) throws Exception {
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
