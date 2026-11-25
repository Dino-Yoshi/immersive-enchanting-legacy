package com.dinoyoshi.immersiveenchanting.api.node;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;

/** What a node's click handler gets: the open enchanting table screen and the clicked node. */
public final class NodeClickContext {

  private final EnchantingTableScreen screen;
  private final Node node;

  public NodeClickContext(EnchantingTableScreen screen, Node node) {
    this.screen = screen;
    this.node = node;
  }

  public EnchantingTableScreen screen() {
    return screen;
  }

  public Node node() {
    return node;
  }
}
