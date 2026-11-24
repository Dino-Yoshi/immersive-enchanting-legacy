package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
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

  private CreativeBookshelfScenarios() {}

  static List<Scenario> all() {
    return new ArrayList<>(
        Arrays.asList(new Scenario("creative-bookshelf-block", CreativeBookshelfScenarios::block)));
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
