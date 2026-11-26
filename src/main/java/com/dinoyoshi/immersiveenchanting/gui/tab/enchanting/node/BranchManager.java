package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import com.dinoyoshi.immersiveenchanting.api.node.BuildBranchesEvent;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** Builds, sizes and places the branches for the item in the tool slot. */
public final class BranchManager {

  private static final int BASE_STEP = 40;
  private static final int MIN_STEP = 40;
  private static final int MAX_STEP = 120;
  private static final float MIN_SCALE = 0.3f;
  private static final float MAX_SCALE = 1f;
  private static final int MARGIN = 4;
  private static final float SAFETY = 1.1f;

  private static int nodeStep = BASE_STEP;
  private static float nodeBranchScale = 1f;

  private final List<NodeBranch> cachedBranches = new ArrayList<>();
  private final EnchantingTableScreen screen;

  public BranchManager(EnchantingTableScreen screen) {
    this.screen = screen;
  }

  public List<NodeBranch> branches() {
    return cachedBranches;
  }

  /** The node count of the longest built branch, which the canvas must fit. */
  public int longestBranch() {
    int longest = 0;
    for (NodeBranch branch : cachedBranches) {
      longest = Math.max(longest, branch.nodes().size());
    }
    return longest;
  }

  public List<Node> getAllNodes() {
    List<Node> result = new ArrayList<>();
    for (NodeBranch branch : cachedBranches) {
      result.addAll(branch.nodes());
    }
    return result;
  }

  /** Builds the branches for the stack, then sizes them. Call positionBranches() after. */
  public void buildBranches(ItemStack stack) {
    BuildBranchesEvent event =
        new BuildBranchesEvent(
            stack,
            CostRegistry.client(),
            screen.getMenu().getAvailableEnchantments(),
            screen.canvas());
    MinecraftForge.EVENT_BUS.post(event);
    cachedBranches.clear();
    cachedBranches.addAll(event.getBranches());
    assignAngles();
    calculateNodeAnglesAndStep();
  }

  /** Spreads the branches evenly around the circle, in the order the event listed them. */
  private void assignAngles() {
    List<Float> angles = BranchFactory.branchAngles(cachedBranches.size());
    for (int i = 0; i < cachedBranches.size(); i++) {
      cachedBranches.get(i).setAngle(angles.get(i));
    }
  }

  public void positionBranches() {
    for (NodeBranch branch : cachedBranches) {
      branch.placeNodesAlongLine();
    }
  }

  /** The highest level of any enabled enchantment in the client's registry. */
  public static int highestLevel(CostRegistry registry) {
    int highest = 0;
    for (String id : registry.enabledEnchantments()) {
      highest = Math.max(highest, registry.get(id).levelCosts().maxLevel());
    }
    return highest;
  }

  /**
   * Finds the step along a branch and the scale of the nodes, so that neighbouring branches do not
   * overlap. Nodes are scaled down only when the largest step still leaves them touching.
   */
  private void calculateNodeAnglesAndStep() {
    final float nodeSize = Math.max(Node.WIDTH + MARGIN, Node.HEIGHT + MARGIN) * Node.DEFAULT_SCALE;

    if (cachedBranches.size() <= 1) {
      nodeStep = BASE_STEP;
      nodeBranchScale = Math.min(MAX_SCALE, Node.DEFAULT_SCALE);
      return;
    }

    cachedBranches.sort(Comparator.comparingDouble(NodeBranch::angle));

    double smallestAngle = Double.MAX_VALUE;
    for (int i = 0; i < cachedBranches.size(); i++) {
      double a1 = cachedBranches.get(i).angle();
      double a2 = cachedBranches.get((i + 1) % cachedBranches.size()).angle();
      double difference = Math.abs(a2 - a1);
      difference = Math.min(difference, 2 * Math.PI - difference);
      smallestAngle = Math.min(smallestAngle, difference);
    }

    nodeStep = BASE_STEP;
    double minDistance = nodeSize;
    double currentDistance = nodeStep * smallestAngle;
    if (currentDistance < minDistance * SAFETY) {
      nodeStep = (int) Math.ceil((minDistance * SAFETY) / smallestAngle);
    }
    nodeStep = Math.max(MIN_STEP, Math.min(nodeStep, MAX_STEP));

    float scale = Node.DEFAULT_SCALE;
    currentDistance = nodeStep * smallestAngle;
    if (currentDistance < minDistance) {
      scale = (float) (currentDistance / minDistance);
      scale = Math.max(scale, MIN_SCALE);
    }
    nodeBranchScale = Math.min(scale, MAX_SCALE);
  }

  public static int getNodeStep() {
    return nodeStep;
  }

  public static float getNodeBranchScale() {
    return nodeBranchScale;
  }
}
