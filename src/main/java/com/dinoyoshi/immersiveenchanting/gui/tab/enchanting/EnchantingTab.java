package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.BranchManager;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeBranch;

/** The enchanting tab: the central slot and the branches of nodes around it, on the canvas. */
public class EnchantingTab {

  private final CentralSlot centralSlot;
  private final BranchManager branchManager;

  public EnchantingTab(EnchantingTableScreen screen) {
    this.branchManager = new BranchManager(screen);
    this.centralSlot = new CentralSlot(screen.canvas());
  }

  public void render(int mouseX, int mouseY) {
    for (NodeBranch branch : branchManager.branches()) {
      branch.render(mouseX, mouseY);
    }
    centralSlot.render(mouseX, mouseY);
  }

  public void renderTooltip(int mouseX, int mouseY) {
    centralSlot.renderTooltip(mouseX, mouseY);
  }

  public boolean onClick(int mouseX, int mouseY, int button) {
    return centralSlot.onMouseClick(mouseX, mouseY, button);
  }

  public CentralSlot centralSlot() {
    return centralSlot;
  }

  public BranchManager branchManager() {
    return branchManager;
  }
}
