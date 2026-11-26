package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Finds the enchantments the chiseled bookshelves around a table unlock. */
public final class BookshelfChecker {

  private BookshelfChecker() {}

  /**
   * The enchantment ids unlocked by the Ancient Books in the chiseled bookshelves around the table.
   * Duplicates are kept. A Creative Bookshelf in the ring, or the Ancient Book requirement being
   * off, unlocks every enchantment in the game, as upstream does, whether or not it has a cost
   * file.
   */
  public static List<String> enchantmentsNear(BlockPos table, World world) {
    BlockPos radius = ServerConfig.getBookshelfSearchRadius();
    if (!ServerConfig.areAncientBooksRequired()
        || hasCreativeBookshelf(
            creativeRingAround(table, radius.getX(), radius.getY(), radius.getZ()), world)) {
      return allEnchantments();
    }
    List<BlockPos> ring = ringAround(table, radius.getX(), radius.getY(), radius.getZ());
    List<String> result = new ArrayList<>();
    for (BlockPos pos : ring) {
      TileEntity tile = world.getTileEntity(pos);
      if (!(tile instanceof ChiseledBookshelfBlockEntity)) {
        continue;
      }
      ChiseledBookshelfBlockEntity shelf = (ChiseledBookshelfBlockEntity) tile;
      for (int slot = 0; slot < ChiseledBookshelfBlockEntity.SLOTS; slot++) {
        ItemStack stack = shelf.getStack(slot);
        if (stack.getItem() == ModItems.ANCIENT_BOOK) {
          Enchantment enchantment = EnchantmentUtil.getStoredEnchantment(stack);
          if (enchantment != null) {
            result.add(enchantment.getRegistryName().toString());
          }
        }
      }
    }
    return result;
  }

  private static List<String> allEnchantments() {
    List<String> result = new ArrayList<>();
    for (Enchantment enchantment : Enchantment.REGISTRY) {
      result.add(enchantment.getRegistryName().toString());
    }
    return result;
  }

  private static boolean hasCreativeBookshelf(List<BlockPos> ring, World world) {
    for (BlockPos pos : ring) {
      if (world.getBlockState(pos).getBlock() == ModBlocks.CREATIVE_BOOKSHELF) {
        return true;
      }
    }
    return false;
  }

  /**
   * The hollow ring that the table scans: every position within the radius in X and Z, skipping the
   * inner 3 by 3 column, for each layer from the table's block up to the radius in Y.
   */
  /**
   * The ring a Creative Bookshelf counts in: the same ring without its top layer. Upstream finds
   * the Creative Bookshelf with a loop whose upper Y bound is exclusive, unlike the chiseled
   * shelves'.
   */
  static List<BlockPos> creativeRingAround(BlockPos center, int radiusX, int radiusY, int radiusZ) {
    return ringAround(center, radiusX, radiusY - 1, radiusZ);
  }

  static List<BlockPos> ringAround(BlockPos center, int radiusX, int radiusY, int radiusZ) {
    List<BlockPos> ring = new ArrayList<>();
    for (int dy = 0; dy <= radiusY; dy++) {
      for (int dx = -radiusX; dx <= radiusX; dx++) {
        for (int dz = -radiusZ; dz <= radiusZ; dz++) {
          if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
            continue;
          }
          ring.add(center.add(dx, dy, dz));
        }
      }
    }
    return ring;
  }
}
