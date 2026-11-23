package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.UpdateToolSlotMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

/** The table top in the middle of the screen, with the tool on an open book. */
public final class CentralSlot {

  private static final int X = 112;
  private static final int Y = 47;
  private static final int SIZE = 32;
  private static final int LEFT_BUTTON = 0;

  private final EnchantingTableScreen screen;

  public CentralSlot(EnchantingTableScreen screen) {
    this.screen = screen;
  }

  public void render(int mouseX, int mouseY) {
    int left = screen.originX() + X;
    int top = screen.originY() + Y;
    Sprite.ENCHANTING_TABLE_TOP.draw(left, top);
    ItemStack tool = screen.getMenu().getToolSlot().getStack();
    if (tool.isEmpty()) {
      Sprite.BOOK_CLOSED.draw(left, top);
    } else {
      Sprite.BOOK_OPEN.draw(left, top);
      screen.drawItem(tool, left + SIZE / 4, top + SIZE / 4);
    }
  }

  public void renderTooltip(int mouseX, int mouseY) {
    ItemStack tool = screen.getMenu().getToolSlot().getStack();
    if (!tool.isEmpty() && contains(mouseX, mouseY)) {
      screen.drawItemTooltip(tool, mouseX, mouseY);
    }
  }

  /**
   * A left click takes the tool when the cursor is empty and puts the cursor's item in otherwise.
   */
  public boolean onClick(int mouseX, int mouseY, int button) {
    if (button != LEFT_BUTTON || !contains(mouseX, mouseY)) {
      return false;
    }
    boolean take = Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty();
    ModPackets.sendToServer(new UpdateToolSlotMessage(take));
    return true;
  }

  private boolean contains(int mouseX, int mouseY) {
    int left = screen.originX() + X;
    int top = screen.originY() + Y;
    return mouseX >= left && mouseX < left + SIZE && mouseY >= top && mouseY < top + SIZE;
  }
}
