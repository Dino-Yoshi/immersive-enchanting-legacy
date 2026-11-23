package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;

/** The enchanting tab. For now it holds only the central slot. */
public final class EnchantingTab {

  private final CentralSlot centralSlot;

  public EnchantingTab(EnchantingTableScreen screen) {
    this.centralSlot = new CentralSlot(screen);
  }

  public CentralSlot centralSlot() {
    return centralSlot;
  }

  public void render(int mouseX, int mouseY) {
    centralSlot.render(mouseX, mouseY);
  }

  public void renderTooltip(int mouseX, int mouseY) {
    centralSlot.renderTooltip(mouseX, mouseY);
  }

  public boolean onClick(int mouseX, int mouseY, int button) {
    return centralSlot.onClick(mouseX, mouseY, button);
  }
}
