package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;

/** Decides which node's tooltip is shown, and whether a right click has locked it open. */
public class TooltipManager {

  private final EnchantingTableScreen screen;
  private Node lockedTooltipNode;
  private NodeTooltip activeTooltip;
  private int activeTooltipPriority;
  private boolean isTooltipRequestedThisFrame;

  public TooltipManager(EnchantingTableScreen screen) {
    this.screen = screen;
  }

  public void lockTooltip(Node node) {
    lockedTooltipNode = node;
  }

  public void unlockTooltip() {
    lockedTooltipNode = null;
  }

  public boolean isTooltipLocked() {
    return lockedTooltipNode != null;
  }

  public boolean isTooltipLockedFor(Node node) {
    return lockedTooltipNode == node;
  }

  public Node getActiveTooltipNode() {
    return activeTooltip != null ? activeTooltip.node() : null;
  }

  public NodeTooltip getActiveTooltip() {
    return activeTooltip;
  }

  public boolean hasActiveTooltip() {
    return activeTooltip != null;
  }

  public boolean isActiveTooltipFor(Node node) {
    return activeTooltip != null && activeTooltip.node() == node;
  }

  /** Asks for a node's tooltip this frame. The higher priority wins. */
  public void requestTooltip(Node node, int priority) {
    if (priority < activeTooltipPriority) {
      return;
    }
    isTooltipRequestedThisFrame = true;
    setTooltip(node, priority);
  }

  public boolean isTooltipRequestedThisFrame() {
    return isTooltipRequestedThisFrame;
  }

  private void setTooltip(Node node, int priority) {
    if (isTooltipLocked()) {
      return;
    }
    if (isActiveTooltipFor(node)) {
      return;
    }
    activeTooltip = new NodeTooltip(screen, node);
    activeTooltipPriority = priority;
    FxHelper.playNodeHover(node);
  }

  public void resetFrameState() {
    isTooltipRequestedThisFrame = false;
  }

  public void clearActiveTooltip() {
    activeTooltip = null;
    activeTooltipPriority = 0;
  }
}
