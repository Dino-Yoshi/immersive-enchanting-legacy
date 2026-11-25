package com.dinoyoshi.immersiveenchanting.block.entity;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.NonNullList;

/** Holds the six books of a chiseled bookshelf and the slot that was used last. */
public final class ChiseledBookshelfBlockEntity extends TileEntity {

  public static final int SLOTS = 6;

  private static final String LAST_INTERACTED_SLOT = "last_interacted_slot";

  private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
  private int lastInteractedSlot = -1;

  /** Whether a stack may go into a slot: the books upstream's bookshelf tag accepts. */
  public static boolean acceptsBook(ItemStack stack) {
    return stack.getItem() == Items.BOOK
        || stack.getItem() == Items.WRITTEN_BOOK
        || stack.getItem() == Items.ENCHANTED_BOOK
        || stack.getItem() == Items.WRITABLE_BOOK
        || stack.getItem() == Items.KNOWLEDGE_BOOK
        || stack.getItem() == ModItems.ANCIENT_BOOK;
  }

  public ItemStack getStack(int slot) {
    return items.get(slot);
  }

  public boolean hasBooks() {
    for (ItemStack stack : items) {
      if (!stack.isEmpty()) {
        return true;
      }
    }
    return false;
  }

  public int getLastInteractedSlot() {
    return lastInteractedSlot;
  }

  /** Puts one book into an empty slot and records the slot as the last one used. */
  public void insert(int slot, ItemStack book) {
    items.set(slot, book);
    lastInteractedSlot = slot;
    changed();
  }

  /**
   * Puts a book into a slot as a build does. Unlike {@link #insert}, the slot is not recorded as
   * the last one used, so a freshly built shelf reads as never interacted with.
   */
  public void stock(int slot, ItemStack book) {
    items.set(slot, book);
    changed();
  }

  /** Takes the book out of a slot and records the slot as the last one used. */
  public ItemStack take(int slot) {
    ItemStack book = items.get(slot);
    items.set(slot, ItemStack.EMPTY);
    lastInteractedSlot = slot;
    changed();
    return book;
  }

  /** Removes every book without recording a slot, for drops. */
  public List<ItemStack> removeAll() {
    List<ItemStack> books = new ArrayList<>();
    for (int slot = 0; slot < SLOTS; slot++) {
      if (!items.get(slot).isEmpty()) {
        books.add(items.get(slot));
        items.set(slot, ItemStack.EMPTY);
      }
    }
    changed();
    return books;
  }

  @Override
  public NBTTagCompound writeToNBT(NBTTagCompound compound) {
    super.writeToNBT(compound);
    ItemStackHelper.saveAllItems(compound, items);
    compound.setInteger(LAST_INTERACTED_SLOT, lastInteractedSlot);
    return compound;
  }

  @Override
  public void readFromNBT(NBTTagCompound compound) {
    super.readFromNBT(compound);
    for (int slot = 0; slot < SLOTS; slot++) {
      items.set(slot, ItemStack.EMPTY);
    }
    ItemStackHelper.loadAllItems(compound, items);
    lastInteractedSlot =
        compound.hasKey(LAST_INTERACTED_SLOT) ? compound.getInteger(LAST_INTERACTED_SLOT) : -1;
  }

  @Nullable
  @Override
  public SPacketUpdateTileEntity getUpdatePacket() {
    return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
  }

  @Override
  public NBTTagCompound getUpdateTag() {
    return writeToNBT(new NBTTagCompound());
  }

  @Override
  public void handleUpdateTag(NBTTagCompound tag) {
    readFromNBT(tag);
    rerender();
  }

  @Override
  public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
    readFromNBT(packet.getNbtCompound());
    rerender();
  }

  private void changed() {
    markDirty();
    if (world != null && !world.isRemote) {
      IBlockState state = world.getBlockState(pos);
      world.notifyBlockUpdate(pos, state, state, 3);
      world.updateComparatorOutputLevel(pos, state.getBlock());
    }
  }

  private void rerender() {
    if (world != null) {
      world.markBlockRangeForRenderUpdate(pos, pos);
    }
  }
}
