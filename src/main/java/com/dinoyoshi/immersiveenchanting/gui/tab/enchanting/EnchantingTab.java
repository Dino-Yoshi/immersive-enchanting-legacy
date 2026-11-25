package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.BranchManager;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeBranch;
import javax.annotation.Nullable;

/** The enchanting tab: the central slot and the branches of nodes around it, on the canvas. */
public class EnchantingTab {

  /** What the branches show: the enchantments of the tool, or the mods they come from. */
  public enum Display {
    ENCHANTMENTS,
    MOD_FILTERS
  }

  private final CentralSlot centralSlot;
  private final BranchManager branchManager;
  private Display display = Display.ENCHANTMENTS;
  @Nullable private String filteredModid;

  public EnchantingTab(EnchantingTableScreen screen) {
    this.branchManager = new BranchManager(screen);
    this.centralSlot = new CentralSlot(screen.canvas());
  }

  public boolean isDisplay(Display display) {
    return this.display == display;
  }

  public void setDisplay(Display display) {
    this.display = display;
  }

  /** The mod the enchantments are filtered to, or null for all of them. */
  @Nullable
  public String getFilteredModid() {
    return filteredModid;
  }

  public void setFilteredModid(@Nullable String modid) {
    this.filteredModid = modid;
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
