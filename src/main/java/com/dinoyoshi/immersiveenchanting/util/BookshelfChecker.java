package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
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
   * Duplicates are kept. With the Ancient Book requirement off, the enabled enchantments of the
   * server's registry.
   */
  public static List<String> enchantmentsNear(BlockPos table, World world) {
    if (!ServerConfig.areAncientBooksRequired()) {
      return CostRegistry.server().enabledEnchantments();
    }
    BlockPos radius = ServerConfig.getBookshelfSearchRadius();
    List<String> result = new ArrayList<>();
    for (BlockPos pos : ringAround(table, radius.getX(), radius.getY(), radius.getZ())) {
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

  /**
   * The hollow ring that the table scans: every position within the radius in X and Z, skipping the
   * inner 3 by 3 column, for each layer from the table's block up to the radius in Y.
   */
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
