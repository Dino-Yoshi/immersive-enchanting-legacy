package com.dinoyoshi.immersiveenchanting.loot;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraftforge.fml.common.FMLCommonHandler;

/** Tracks generated vanilla chests whose pre-placed books can be handled at their first fill. */
public final class DeferredGeneratedBooks {

  private static final ReferenceQueue<TileEntity> STALE_TILES = new ReferenceQueue<>();
  private static final Map<TileReference, String> ELIGIBLE = new HashMap<>();

  private DeferredGeneratedBooks() {}

  /** Marks a newly generated ordinary chest without reading its inventory or rolling its table. */
  public static synchronized boolean mark(TileEntity tile) {
    if (tile == null || tile.getClass() != TileEntityChest.class) {
      return false;
    }
    try {
      if (!(tile.getWorld() instanceof WorldServer)) {
        return false;
      }
      ResourceLocation table = ((TileEntityChest) tile).getLootTable();
      if (table == null) {
        return false;
      }
      expungeStaleTiles();
      ELIGIBLE.put(new TileReference(tile, STALE_TILES), table.toString());
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Starts one deferred attempt, consuming eligibility before reading any slots. */
  static Attempt begin(LootTable table, IInventory inventory, LootContext context) {
    if (!(inventory instanceof TileEntity)) {
      return null;
    }
    TileEntity tile = (TileEntity) inventory;
    String eligibleTable;
    synchronized (DeferredGeneratedBooks.class) {
      expungeStaleTiles();
      eligibleTable = ELIGIBLE.remove(new TileReference(tile));
    }
    if (eligibleTable == null || tile.getClass() != TileEntityChest.class || !onServerThread()) {
      return null;
    }
    try {
      if (!(tile.getWorld() instanceof WorldServer)
          || context == null
          || context.getWorld() != tile.getWorld()
          || tile.getWorld().getTileEntity(tile.getPos()) != tile
          || !eligibleTable.equals(tableId(table))
          || ((TileEntityChest) tile).getLootTable() != null
          || !ServerConfig.loot.worldGenBooksFollowMode
          || !EnchantedBookLoot.changesBooks(ServerConfig.loot.enchantedBookLootMode)) {
        return null;
      }
      Map<Integer, ItemStack> books = new HashMap<>();
      for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.getItem() == Items.ENCHANTED_BOOK) {
          books.put(slot, stack.copy());
        }
      }
      return new Attempt(
          (TileEntityChest) tile,
          (WorldServer) tile.getWorld(),
          books,
          ServerConfig.loot.enchantedBookLootMode);
    } catch (RuntimeException e) {
      return null;
    }
  }

  /** Applies unchanged captured books after a successful normal fill and fresh identity checks. */
  static void finish(Attempt attempt, IInventory inventory, LootContext context) {
    if (attempt == null || !onServerThread() || inventory != attempt.tile || context == null) {
      return;
    }
    try {
      TileEntityChest tile = attempt.tile;
      if (tile.getWorld() != attempt.world
          || context.getWorld() != attempt.world
          || attempt.world.getTileEntity(tile.getPos()) != tile
          || tile.getLootTable() != null) {
        return;
      }
      GeneratedContainer.convertBooks(tile, attempt.mode, attempt.books);
    } catch (RuntimeException e) {
      // The attempt is consumed; neither a failed snapshot nor conversion is retried later.
    }
  }

  private static synchronized void expungeStaleTiles() {
    TileReference stale;
    while ((stale = (TileReference) STALE_TILES.poll()) != null) {
      ELIGIBLE.remove(stale);
    }
  }

  private static String tableId(LootTable table) {
    return table instanceof LootTableWrapper ? ((LootTableWrapper) table).getTableId() : "";
  }

  private static boolean onServerThread() {
    return FMLCommonHandler.instance().getMinecraftServerInstance() != null
        && FMLCommonHandler.instance().getMinecraftServerInstance().isCallingFromMinecraftThread();
  }

  /** An identity weak reference whose hash remains stable after collection. */
  private static final class TileReference extends WeakReference<TileEntity> {
    private final int hash;

    TileReference(TileEntity tile) {
      super(tile);
      hash = System.identityHashCode(tile);
    }

    TileReference(TileEntity tile, ReferenceQueue<TileEntity> queue) {
      super(tile, queue);
      hash = System.identityHashCode(tile);
    }

    @Override
    public int hashCode() {
      return hash;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof TileReference)) {
        return false;
      }
      TileEntity tile = get();
      return tile != null && tile == ((TileReference) other).get();
    }
  }

  /** A consumed eligibility attempt and the original vanilla books it captured. */
  static final class Attempt {
    final TileEntityChest tile;
    final WorldServer world;
    final Map<Integer, ItemStack> books;
    final ServerConfig.EnchantedBookLootMode mode;

    Attempt(
        TileEntityChest tile,
        WorldServer world,
        Map<Integer, ItemStack> books,
        ServerConfig.EnchantedBookLootMode mode) {
      this.tile = tile;
      this.world = world;
      this.books = books;
      this.mode = mode;
    }
  }
}
