package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.ILootContainer;

/** Scans generated-area containers without rolling unrolled tables, then opens book witnesses. */
final class GeneratedChests {

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String UNREAD = "-";
  private static final List<Pending> pending = new ArrayList<>();

  private GeneratedChests() {}

  /** Records containers before opening any unrolled inventory. Must run on the server thread. */
  static List<String> scan(
      MinecraftServer server, String mode, boolean openWitnesses, Villages.Square village) {
    pending.clear();
    List<String> rows = new ArrayList<>();
    int id = 0;
    for (TileEntity tile : server.getWorld(0).loadedTileEntityList) {
      String area = Areas.typeAt(tile.getPos(), village);
      if (area == null || !(tile instanceof IInventory)) {
        continue;
      }
      String key = String.valueOf(id++);
      Row row = row(mode, area, key, tile);
      rows.add(row.text);
      if (openWitnesses && row.preplacedVanilla > 0 && tile instanceof TileEntityLockableLoot) {
        pending.add(new Pending(mode, key, tile, row.slots, row.table));
      }
    }
    rows.addAll(UnrolledItems.unreadableRows());
    return rows;
  }

  /** Fills only witnessed table chests from the scan, while they are still loaded. */
  static List<String> openWitnesses(MinecraftServer server, String mode) {
    WorldServer world = server.getWorld(0);
    EntityPlayerMP player = (EntityPlayerMP) server.getPlayerList().getPlayers().get(0);
    List<String> rows = new ArrayList<>();
    for (Pending target : pending) {
      if (!target.mode.equals(mode)) {
        throw new IllegalStateException("pending chest mode changed from " + target.mode);
      }
      TileEntity tile = target.tile;
      BlockPos pos = tile.getPos();
      if (!world.isBlockLoaded(pos)
          || tile.isInvalid()
          || tile.getWorld() != world
          || world.getTileEntity(pos) != tile) {
        throw new IllegalStateException(
            "pre-placed-book chest " + target.id + " is no longer loaded");
      }
      if (!(tile instanceof TileEntityLockableLoot)) {
        throw new IllegalStateException("pre-placed-book chest " + target.id + " is not lootable");
      }
      TileEntityLockableLoot container = (TileEntityLockableLoot) tile;
      ResourceLocation table = container.getLootTable();
      if (table == null || !target.table.equals(table.toString())) {
        throw new IllegalStateException(
            "pre-placed-book chest " + target.id + " lost its loot table");
      }
      container.fillWithLoot(player);
      Counts after = count((IInventory) container);
      rows.add(
          "opened\t"
              + mode
              + "\t"
              + target.id
              + "\t"
              + after.vanilla
              + "\t"
              + after.ancient
              + "\t"
              + after.other
              + "\t"
              + (after.occupied == target.slots));
    }
    pending.clear();
    return rows;
  }

  private static Row row(String mode, String area, String id, TileEntity tile) {
    IInventory inventory = (IInventory) tile;
    String head = "generated\t" + mode + "\t" + area + "\t" + tile.getClass().getName() + "\t";
    int size = inventory.getSizeInventory();
    if (!(tile instanceof ILootContainer)) {
      int occupied = occupied(inventory);
      return new Row(
          head
              + "unchecked\t"
              + UNREAD
              + "\t"
              + UNREAD
              + "\t"
              + UNREAD
              + "\t"
              + UNREAD
              + "\t"
              + size
              + "\t"
              + occupied
              + "\t"
              + id,
          0,
          size,
          occupied,
          null);
    }
    ResourceLocation table = ((ILootContainer) tile).getLootTable();
    if (table != null) {
      UnrolledItems.Counts counts =
          tile instanceof TileEntityLockableLoot
              ? UnrolledItems.count((TileEntityLockableLoot) tile)
              : null;
      int slots = counts == null ? -1 : counts.slots;
      int occupied = counts == null ? -1 : counts.occupied;
      return new Row(
          head
              + "unrolled\t"
              + UnrolledItems.cells(counts)
              + "\t"
              + table
              + "\t"
              + (counts == null ? UNREAD : String.valueOf(slots))
              + "\t"
              + (counts == null ? UNREAD : String.valueOf(occupied))
              + "\t"
              + id,
          counts == null ? 0 : counts.vanilla,
          slots,
          occupied,
          table.toString());
    }
    Counts counts = count(inventory);
    return new Row(
        head
            + "filled\t"
            + counts.vanilla
            + "\t"
            + counts.ancient
            + "\t"
            + counts.other
            + "\t"
            + UNREAD
            + "\t"
            + size
            + "\t"
            + counts.occupied
            + "\t"
            + id,
        0,
        size,
        counts.occupied,
        null);
  }

  private static Counts count(IInventory inventory) {
    int vanilla = 0;
    int ancient = 0;
    int other = 0;
    int occupied = 0;
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (stack.isEmpty()) {
        continue;
      }
      occupied++;
      if (stack.getItem() == Items.ENCHANTED_BOOK) {
        vanilla += stack.getCount();
      } else if (ANCIENT_BOOK.equals(String.valueOf(stack.getItem().getRegistryName()))) {
        ancient += stack.getCount();
      } else {
        other += stack.getCount();
      }
    }
    return new Counts(vanilla, ancient, other, occupied);
  }

  private static int occupied(IInventory inventory) {
    int occupied = 0;
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      if (!inventory.getStackInSlot(slot).isEmpty()) {
        occupied++;
      }
    }
    return occupied;
  }

  private static final class Row {
    final String text;
    final int preplacedVanilla;
    final int slots;
    final int occupied;
    final String table;

    Row(String text, int preplacedVanilla, int slots, int occupied, String table) {
      this.text = text;
      this.preplacedVanilla = preplacedVanilla;
      this.slots = slots;
      this.occupied = occupied;
      this.table = table;
    }
  }

  private static final class Pending {
    final String mode;
    final String id;
    final TileEntity tile;
    final int slots;
    final String table;

    Pending(String mode, String id, TileEntity tile, int slots, String table) {
      this.mode = mode;
      this.id = id;
      this.tile = tile;
      this.slots = slots;
      this.table = table;
    }
  }

  private static final class Counts {
    final int vanilla;
    final int ancient;
    final int other;
    final int occupied;

    Counts(int vanilla, int ancient, int other, int occupied) {
      this.vanilla = vanilla;
      this.ancient = ancient;
      this.other = other;
      this.occupied = occupied;
    }
  }
}
