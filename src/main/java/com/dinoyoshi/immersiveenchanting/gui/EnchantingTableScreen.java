package com.dinoyoshi.immersiveenchanting.gui;

import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.gui.tab.TabButton;
import com.dinoyoshi.immersiveenchanting.gui.tab.book.BookTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import java.io.IOException;
import java.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

/** The enchanting table's screen: the table background, the central slot and the two tabs. */
public final class EnchantingTableScreen extends GuiContainer {

  private static final int IMAGE_SIZE = 256;
  private static final int CANVAS_BOTTOM = 122;
  private static final int CANVAS_COLOR = 0xFF000000;

  private final EnchantingTableMenu menu;
  private final EnchantingTab enchantingTab;
  private final BookTab bookTab;
  private final TabButton tabButton;
  private ScreenState state = ScreenState.ENCHANTING;

  public EnchantingTableScreen(EnchantingTableMenu menu) {
    super(menu);
    this.menu = menu;
    this.xSize = IMAGE_SIZE;
    this.ySize = IMAGE_SIZE;
    this.enchantingTab = new EnchantingTab(this);
    this.bookTab = new BookTab();
    this.tabButton = new TabButton(this);
  }

  public EnchantingTableMenu getMenu() {
    return menu;
  }

  /** The screen's top-left corner on the window. */
  public int originX() {
    return guiLeft;
  }

  public int originY() {
    return guiTop;
  }

  public ScreenState state() {
    return state;
  }

  /** Switches between the enchanting tab and the book tab. */
  public void toggleTab() {
    if (state == ScreenState.ENCHANTING) {
      bookTab.init();
      state = ScreenState.BOOKS;
    } else {
      state = ScreenState.ENCHANTING;
    }
  }

  /** Draws an item at x, y with the lighting the GUI uses for items. */
  public void drawItem(ItemStack stack, int x, int y) {
    RenderHelper.enableGUIStandardItemLighting();
    Minecraft.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
    RenderHelper.disableStandardItemLighting();
  }

  public void drawItemTooltip(ItemStack stack, int mouseX, int mouseY) {
    renderToolTip(stack, mouseX, mouseY);
  }

  public void drawTextTooltip(String text, int mouseX, int mouseY) {
    drawHoveringText(Collections.singletonList(text), mouseX, mouseY);
  }

  @Override
  protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
    drawRect(guiLeft + 4, guiTop + 4, guiLeft + 252, guiTop + CANVAS_BOTTOM, CANVAS_COLOR);
    Sprite.ENCHANTING_TABLE_GUI.draw(guiLeft, guiTop);
    if (state == ScreenState.ENCHANTING) {
      enchantingTab.render(mouseX, mouseY);
    } else {
      bookTab.render(mouseX, mouseY);
    }
    tabButton.render(mouseX, mouseY);
  }

  @Override
  protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
    fontRenderer.drawString(I18n.format("container.inventory"), 16, ySize - 94 - 33, 0x404040);
  }

  @Override
  public void drawScreen(int mouseX, int mouseY, float partialTicks) {
    drawDefaultBackground();
    super.drawScreen(mouseX, mouseY, partialTicks);
    if (state == ScreenState.ENCHANTING) {
      enchantingTab.renderTooltip(mouseX, mouseY);
    }
    tabButton.renderTooltip(mouseX, mouseY);
  }

  @Override
  protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
    if (tabButton.onClick(mouseX, mouseY)) {
      return;
    }
    if (state == ScreenState.ENCHANTING && enchantingTab.onClick(mouseX, mouseY, button)) {
      return;
    }
    super.mouseClicked(mouseX, mouseY, button);
  }
}
