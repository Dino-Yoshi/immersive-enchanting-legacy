package com.dinoyoshi.immersiveenchanting.api.node;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeTier;

/** Everything needed to make a node, before it is placed on a branch. */
public final class NodeTemplate {

  private final String title;
  private final int level;
  private final NodeState state;
  private final NodeTier tier;
  private final NodeIcon icon;
  private final NodeData<?> data;

  public NodeTemplate(
      String title, int level, NodeState state, NodeTier tier, NodeIcon icon, NodeData<?> data) {
    this.title = title;
    this.level = level;
    this.state = state;
    this.tier = tier;
    this.icon = icon;
    this.data = data;
  }

  public String title() {
    return title;
  }

  public int level() {
    return level;
  }

  public NodeState state() {
    return state;
  }

  public NodeTier tier() {
    return tier;
  }

  public NodeIcon icon() {
    return icon;
  }

  public NodeData<?> data() {
    return data;
  }
}
