package com.dinoyoshi.immersiveenchanting.gui;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.CostHelper;
import com.dinoyoshi.immersiveenchanting.util.EnchantingTableContainer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketSetSlot;
import net.minecraft.util.math.BlockPos;

/** The enchanting table's menu: the tool, fuel and cost slots over the player's inventory. */
public final class EnchantingTableMenu extends Container {

  private static final int PLAYER_START = 3;
  private static final int PLAYER_END = 39;

  private final BlockPos pos;
  private final EnchantingTableContainer table;
  private List<String> availableEnchantments = new ArrayList<>();

  public EnchantingTableMenu(
      InventoryPlayer playerInventory, BlockPos pos, EnchantingTableContainer table) {
    this.pos = pos;
    this.table = table;

    addSlotToContainer(
        new Slot(table, QuickMoveRouting.Destination.TOOL.slot(), 233, 141) {
          @Override
          public int getSlotStackLimit() {
            return 1;
          }
        });
    addSlotToContainer(new Slot(table, QuickMoveRouting.Destination.FUEL.slot(), 233, 199));
    addSlotToContainer(new Slot(table, QuickMoveRouting.Destination.COST.slot(), 233, 170));

    for (int row = 0; row < 3; row++) {
      for (int col = 0; col < 9; col++) {
        addSlotToContainer(
            new Slot(playerInventory, col + row * 9 + 9, 17 + col * 18, 140 + row * 18));
      }
    }
    for (int col = 0; col < 9; col++) {
      addSlotToContainer(new Slot(playerInventory, col, 17 + col * 18, 198));
    }
  }

  public BlockPos getBlockPos() {
    return pos;
  }

  /** The enchantment ids the table offers, as the server found them in the bookshelves. */
  public void setAvailableEnchantments(List<String> enchantments) {
    availableEnchantments = new ArrayList<>(enchantments);
  }

  public List<String> getAvailableEnchantments() {
    return Collections.unmodifiableList(availableEnchantments);
  }

  public Slot getToolSlot() {
    return getSlot(QuickMoveRouting.Destination.TOOL.slot());
  }

  public Slot getFuelSlot() {
    return getSlot(QuickMoveRouting.Destination.FUEL.slot());
  }

  public Slot getCostSlot() {
    return getSlot(QuickMoveRouting.Destination.COST.slot());
  }

  @Override
  public boolean canInteractWith(EntityPlayer player) {
    return table.isUsableByPlayer(player);
  }

  @Override
  public ItemStack transferStackInSlot(EntityPlayer player, int index) {
    Slot slot = inventorySlots.get(index);
    if (slot == null || !slot.getHasStack()) {
      return ItemStack.EMPTY;
    }
    ItemStack stack = slot.getStack();
    ItemStack original = stack.copy();
    if (index < PLAYER_START) {
      if (!mergeItemStack(stack, PLAYER_START, PLAYER_END, true)) {
        return ItemStack.EMPTY;
      }
    } else {
      QuickMoveRouting.Destination destination =
          QuickMoveRouting.destinationFor(
              isEnchantable(stack), CostHelper.isEnchantingFuel(stack, player.world.isRemote));
      int target = destination.slot();
      if (!mergeItemStack(stack, target, target + 1, false)) {
        return ItemStack.EMPTY;
      }
    }
    if (stack.isEmpty()) {
      slot.putStack(ItemStack.EMPTY);
    } else {
      slot.onSlotChanged();
    }
    if (stack.getCount() == original.getCount()) {
      return ItemStack.EMPTY;
    }
    slot.onTake(player, stack);
    return original;
  }

  /** Moves the tool between the table and the cursor, as the central slot does. */
  public void moveTool(EntityPlayerMP player, boolean take) {
    ItemStack cursor = player.inventory.getItemStack();
    Slot tool = getToolSlot();
    if (take) {
      if (cursor.isEmpty()) {
        player.inventory.setItemStack(tool.getStack());
        tool.putStack(ItemStack.EMPTY);
      }
    } else if (tool.getStack().isEmpty() && !cursor.isEmpty()) {
      tool.putStack(cursor.splitStack(1));
    }
    player.connection.sendPacket(new SPacketSetSlot(-1, -1, player.inventory.getItemStack()));
  }

  /**
   * Whether an item may go in the tool slot: enchantable items, enchanted books, Ancient Books and
   * Creative Bookshelves.
   */
  static boolean isEnchantable(ItemStack stack) {
    return stack.getItem().isEnchantable(stack)
        || stack.isItemEnchanted()
        || stack.getItem() == Items.BOOK
        || stack.getItem() == Items.ENCHANTED_BOOK
        || stack.getItem() == ModItems.ANCIENT_BOOK
        || stack.getItem() == ModItems.CREATIVE_BOOKSHELF;
  }
}
