package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.ILootContainer;

/**
 * Scans the loaded containers in the pack's areas after they are generated. A container with a loot
 * table is recorded as unrolled, with the books and other items it held before the table is rolled,
 * read from its item list without rolling it. A container without a table is read for enchanted
 * books. Anything else is recorded by class and never read. A row holds the area type and the
 * counts, never a position.
 */
final class GeneratedChests {

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String UNREAD = "-";

  private GeneratedChests() {}

  static List<String> rows(MinecraftServer server) {
    List<String> rows = new ArrayList<>();
    for (TileEntity tile : server.getWorld(0).loadedTileEntityList) {
      String type = Areas.typeAt(tile.getPos().getX(), tile.getPos().getZ());
      if (type != null && tile instanceof IInventory) {
        rows.add(row(type, tile));
      }
    }
    return rows;
  }

  /** Columns: type, class, state, vanilla books, Ancient Books, other items, loot table. */
  private static String row(String type, TileEntity tile) {
    String head = "generated\t" + type + "\t" + tile.getClass().getName() + "\t";
    if (!(tile instanceof ILootContainer)) {
      return head + "unchecked\t" + UNREAD + "\t" + UNREAD + "\t" + UNREAD + "\t" + UNREAD;
    }
    ResourceLocation table = ((ILootContainer) tile).getLootTable();
    if (table != null) {
      UnrolledItems.Counts counts =
          tile instanceof TileEntityLockableLoot
              ? UnrolledItems.count((TileEntityLockableLoot) tile)
              : null;
      return head + "unrolled\t" + UnrolledItems.cells(counts) + "\t" + table;
    }
    int vanilla = 0;
    int ancient = 0;
    IInventory inventory = (IInventory) tile;
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (stack.getItem() == Items.ENCHANTED_BOOK) {
        vanilla += stack.getCount();
      } else if (ANCIENT_BOOK.equals(String.valueOf(stack.getItem().getRegistryName()))) {
        ancient += stack.getCount();
      }
    }
    return head + "filled\t" + vanilla + "\t" + ancient + "\t" + UNREAD + "\t" + UNREAD;
  }
}
