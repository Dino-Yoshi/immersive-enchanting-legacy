package com.dinoyoshi.immersiveenchanting.api.node;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeBranch;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Posted on Forge's event bus each time the enchanting tab rebuilds its branches. The internal
 * branches are added by a listener in the node package. Branch angles are assigned after the event,
 * from the final list.
 */
public class BuildBranchesEvent extends Event {

  private final ItemStack stack;
  private final CostRegistry costRegistry;
  private final Collection<String> available;
  private final Canvas canvas;
  private final List<NodeBranch> branches = new ArrayList<>();

  public BuildBranchesEvent(
      ItemStack stack, CostRegistry costRegistry, Collection<String> available, Canvas canvas) {
    this.stack = stack;
    this.costRegistry = costRegistry;
    this.available = available;
    this.canvas = canvas;
  }

  /** The item in the tool slot. */
  public ItemStack getStack() {
    return stack;
  }

  /** The cost registry the tab reads its enchantment costs from. */
  public CostRegistry costRegistry() {
    return costRegistry;
  }

  /** The ids of the enchantments on the shelves. */
  public Collection<String> getAvailable() {
    return available;
  }

  /** The canvas the branches are drawn on. */
  public Canvas getCanvas() {
    return canvas;
  }

  /** The branches built so far. */
  public List<NodeBranch> getBranches() {
    return branches;
  }

  /** Adds a branch to the list. */
  public void addBranch(NodeBranch branch) {
    branches.add(branch);
  }

  /** Adds several branches to the list. */
  public void addBranches(List<NodeBranch> branches) {
    this.branches.addAll(branches);
  }
}
