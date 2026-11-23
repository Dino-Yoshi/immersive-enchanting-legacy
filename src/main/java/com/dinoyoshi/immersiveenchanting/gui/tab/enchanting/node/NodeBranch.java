package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import com.dinoyoshi.immersiveenchanting.api.node.NodeTemplate;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasRenderable;
import java.util.ArrayList;
import java.util.List;

/** A line of nodes that leaves the centre of the canvas at one angle. */
public class NodeBranch extends CanvasRenderable {

  private final List<Node> nodes = new ArrayList<>();
  private final String id;
  private final BranchTexture texture;
  private float angle;

  public NodeBranch(Canvas canvas, String id, List<NodeTemplate> templates) {
    super(canvas);
    this.id = id;
    for (NodeTemplate template : templates) {
      nodes.add(new Node(template, canvas, this));
    }
    this.texture = new BranchTexture(this, canvas);
  }

  void setAngle(float angle) {
    this.angle = angle;
  }

  public float angle() {
    return angle;
  }

  public List<Node> nodes() {
    return nodes;
  }

  public String id() {
    return id;
  }

  /** Places each node at equal steps out from the centre, then redraws the connectors. */
  public void placeNodesAlongLine() {
    double stepX = Math.cos(angle) * BranchManager.getNodeStep();
    double stepY = Math.sin(angle) * BranchManager.getNodeStep();

    for (int i = 0; i < nodes.size(); i++) {
      int x = (int) Math.round(canvas().getCenter().x + stepX * (i + 1));
      int y = (int) Math.round(canvas().getCenter().y + stepY * (i + 1));

      Node node = nodes.get(i);
      node.setCanvasPos(x - (float) Node.WIDTH / 2, y - (float) Node.HEIGHT / 2);
      node.setScaleKeepPos(
          BranchManager.getNodeBranchScale(), node.getState().getSpriteForTier(node.getTier()));
    }

    texture.calculateNodeConnections();
  }

  @Override
  public void render(int mouseX, int mouseY) {
    texture.render(mouseX, mouseY);
    for (Node node : nodes) {
      node.render(mouseX, mouseY);
    }
  }
}
