package com.dinoyoshi.immersiveenchanting.gui.tab;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

/** The button that switches between the enchanting tab and the book tab. */
public final class TabButton {

  private static final int X = 202;
  private static final int Y = 132;
  private static final int WIDTH = 20;
  private static final int HEIGHT = 25;

  private final EnchantingTableScreen screen;

  public TabButton(EnchantingTableScreen screen) {
    this.screen = screen;
  }

  /** The enchanting tab shows the book icon, and the book tab shows the table icon. */
  public void render(int mouseX, int mouseY) {
    boolean enchanting = screen.state() == ScreenState.ENCHANTING;
    ItemStack icon =
        enchanting ? new ItemStack(ModItems.ANCIENT_BOOK) : new ItemStack(Blocks.ENCHANTING_TABLE);
    screen.drawItem(icon, screen.originX() + X, screen.originY() + Y);
  }

  public void renderTooltip(int mouseX, int mouseY) {
    if (contains(mouseX, mouseY)) {
      String key =
          screen.state() == ScreenState.ENCHANTING
              ? "immersiveenchanting.tab.book"
              : "immersiveenchanting.tab.enchanting";
      screen.drawTextTooltip(I18n.format(key), mouseX, mouseY);
    }
  }

  public boolean onClick(int mouseX, int mouseY) {
    if (!contains(mouseX, mouseY)) {
      return false;
    }
    FxHelper.playGenericUISound();
    screen.toggleTab();
    return true;
  }

  private boolean contains(int mouseX, int mouseY) {
    int left = screen.originX() + X;
    int top = screen.originY() + Y;
    return mouseX >= left && mouseX < left + WIDTH && mouseY >= top && mouseY < top + HEIGHT;
  }
}
