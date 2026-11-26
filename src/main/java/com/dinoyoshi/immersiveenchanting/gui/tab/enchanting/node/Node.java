package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import com.dinoyoshi.immersiveenchanting.api.node.ItemIcon;
import com.dinoyoshi.immersiveenchanting.api.node.NodeClickContext;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import com.dinoyoshi.immersiveenchanting.api.node.NodeIcon;
import com.dinoyoshi.immersiveenchanting.api.node.NodeTemplate;
import com.dinoyoshi.immersiveenchanting.api.node.SpriteIcon;
import com.dinoyoshi.immersiveenchanting.api.node.internal.EnchantmentNodeData;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasRenderable;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentRemoval;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.util.ResourceLocation;

/** One node on a branch: a sprite for its state and tier, an optional icon and a title. */
public class Node extends CanvasRenderable {

  public static final int WIDTH = 26;
  public static final int HEIGHT = 26;
  public static final float DEFAULT_SCALE = 0.8f;

  private static final int ICON_SIZE = 16;
  private static final int ICON_OFFSET = 4;

  private final NodeState state;
  private final NodeTier tier;
  private final String title;
  private final int position;
  private final NodeBranch parentBranch;
  private final NodeData<?> data;
  @Nullable private NodeIcon icon;

  Node(NodeTemplate template, Canvas canvas, NodeBranch parentBranch) {
    super(canvas);
    this.title = template.title();
    this.position = template.level();
    this.state = template.state();
    this.tier = template.tier();
    this.parentBranch = parentBranch;
    this.data = template.data();
    setIcon(template.icon());
  }

  @Override
  public void render(int mouseX, int mouseY) {
    setScaleKeepPos(BranchManager.getNodeBranchScale(), state.getSpriteForTier(tier));

    if (canvas().isMouseOver(canvasX(), canvasY(), WIDTH, HEIGHT, mouseX, mouseY)
        && !canvas().screen().camera().isDragging()) {
      int priority = canvas().screen().enchantingTab().branchManager().getAllNodes().indexOf(this);
      canvas().screen().tooltipManager().requestTooltip(this, priority);
    }

    if (canvas().screen().tooltipManager().isActiveTooltipFor(this)) {
      return;
    }
    blit(state.getSpriteForTier(tier));

    if (data.value() instanceof EnchantmentNodeData && !isRegistered()) {
      blit(Sprite.ERROR_NODE);
    }

    if (icon instanceof SpriteIcon) {
      blit(((SpriteIcon) icon).id(), ICON_SIZE, ICON_SIZE, ICON_OFFSET, ICON_OFFSET);
    } else if (icon instanceof ItemIcon) {
      item(((ItemIcon) icon).stack(), ICON_OFFSET, ICON_OFFSET);
    }
  }

  /** Locked and alert nodes show no icon, so the sprite stands alone. */
  private void setIcon(@Nullable NodeIcon icon) {
    this.icon = isState(NodeState.LOCKED) || isState(NodeState.ALERT) ? null : icon;
  }

  private boolean isRegistered() {
    return CostRegistry.client().isRegistered(costId());
  }

  public NodeTier getTier() {
    return tier;
  }

  public NodeState getState() {
    return state;
  }

  @Nullable
  public NodeIcon getIcon() {
    return icon;
  }

  /** The enchantment id of this node's branch, such as minecraft:sharpness. */
  public String branchId() {
    return parentBranch.id();
  }

  /**
   * The enchantment whose cost file prices this node. An upgrade node sits on its source's branch
   * but is priced by the tier it gives; every other node is priced by its branch.
   */
  public String costId() {
    return data.value() instanceof EnchantmentNodeData
        ? ((EnchantmentNodeData) data.value()).enchantmentId()
        : branchId();
  }

  /** The level whose cost the node shows: the level it gives, or its position when it has none. */
  public int costLevel() {
    return data.value() instanceof EnchantmentNodeData
        ? ((EnchantmentNodeData) data.value()).level()
        : position + 1;
  }

  /** The title as the enchantment names it, such as Sharpness II. */
  public String getTitle() {
    return title;
  }

  /** The zero-based level of this node. */
  public int getPosition() {
    return position;
  }

  public NodeBranch getParentBranch() {
    return parentBranch;
  }

  /** A left click on the node: the data decides what that means. */
  public void click() {
    data.onClick(new NodeClickContext(canvas().screen(), this));
  }

  /**
   * Whether a hold on this node removes its level: it must be the top level the item has, and the
   * server must allow removal.
   */
  public boolean canRemove() {
    Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(branchId()));
    int equipped =
        enchantment == null
            ? 0
            : EnchantmentUtil.getEnchantmentLevel(
                canvas().screen().getMenu().getToolSlot().getStack(), enchantment);
    return EnchantmentRemoval.canRemove(
        position + 1, equipped, ServerSettings.client().allowEnchantmentRemoval());
  }

  public NodeData<?> data() {
    return data;
  }

  public boolean isState(NodeState state) {
    return this.state == state;
  }
}
