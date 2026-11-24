package com.dinoyoshi.immersiveenchanting.api.description.internal.lines;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import net.minecraft.item.ItemStack;

/** Draws a cost's item icon, and its name when the cursor is over it. */
final class ItemIconDraw {

  private static final int ICON_SIZE = 16;

  private ItemIconDraw() {}

  static void draw(
      EnchantingTableScreen screen, ItemStack stack, int x, int y, int mouseX, int mouseY) {
    screen.drawItem(stack, x, y);
    if (mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= y && mouseY < y + ICON_SIZE) {
      screen.drawItemTooltip(stack, mouseX, mouseY);
    }
  }
}
