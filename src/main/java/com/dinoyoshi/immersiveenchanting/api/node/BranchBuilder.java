package com.dinoyoshi.immersiveenchanting.api.node;

import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeBranch;
import java.util.ArrayList;
import java.util.List;

/** Collects node templates and makes a branch from them. */
public final class BranchBuilder {

  private final Canvas canvas;
  private final String id;
  private final List<NodeTemplate> nodes = new ArrayList<>();

  private BranchBuilder(Canvas canvas, String id) {
    this.canvas = canvas;
    this.id = id;
  }

  /** Starts a branch with the given id on the canvas. */
  public static BranchBuilder of(Canvas canvas, String id) {
    return new BranchBuilder(canvas, id);
  }

  /** Adds one node to the branch. */
  public BranchBuilder node(NodeTemplate node) {
    nodes.add(node);
    return this;
  }

  public BranchBuilder nodes(List<NodeTemplate> templates) {
    nodes.addAll(templates);
    return this;
  }

  /** Makes the branch from the nodes added so far. */
  public NodeBranch build() {
    return new NodeBranch(canvas, id, nodes);
  }
}
