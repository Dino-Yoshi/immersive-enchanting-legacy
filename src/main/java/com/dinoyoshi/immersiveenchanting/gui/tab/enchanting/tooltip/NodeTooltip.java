package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import net.minecraft.client.Minecraft;

/**
 * The tooltip for one node: its title, and beneath it the description. A right click on the box
 * locks it open, so the cursor can move onto it.
 */
public class NodeTooltip {

  private static final int TITLE_BESIDE_NODE = 2;
  private static final int DESCRIPTION_GAP = 8;
  private static final int LOCK_HOVER_TRIM = 13;
  private static final int LEFT_BUTTON = 0;
  private static final int RIGHT_BUTTON = 1;

  private final Node node;
  private final EnchantingTableScreen screen;
  private final TooltipTitle title;
  private final TooltipDescription description;
  private Canvas.Vector screenPos = new Canvas.Vector(0, 0);
  private int hoverWidth;
  private int hoverHeight;
  private boolean lockingAllowed = true;

  public NodeTooltip(EnchantingTableScreen screen, Node node) {
    this.node = node;
    this.screen = screen;
    screen.enchantmentCostRenderer().setCostToRender(node.branchId(), node.getPosition() + 1);
    this.title = new TooltipTitle(this);
    this.description = new TooltipDescription(this);
  }

  /** Draws the description, then the title over it, and requests this tooltip while hovered. */
  public void render(int mouseX, int mouseY) {
    screenPos = screen.canvas().canvasToScreen(node.canvasX(), node.canvasY());
    int left = (int) screenPos.x;
    int top = (int) screenPos.y;

    title.setPos(left, top);
    description.setPos(left, top);

    int titleWidth =
        Minecraft.getMinecraft().fontRenderer.getStringWidth(title.getTitleText())
            + Node.WIDTH
            + TITLE_BESIDE_NODE;
    int descWidth = description.getDescriptionLayout().getRenderedWidth();
    int sharedWidth = Math.max(titleWidth, descWidth);
    title.setWidth(sharedWidth);
    description.setWidth(sharedWidth + 1);

    int titleHeight = Node.HEIGHT;
    int descHeight = description.getDescriptionLayout().getRenderedHeight() + DESCRIPTION_GAP;
    title.setHeight(titleHeight);
    description.setHeight(descHeight);

    description.render(mouseX, mouseY);
    title.blitNineSliceSprite();

    boolean locked = screen.tooltipManager().isTooltipLockedFor(node);
    hoverWidth = locked ? sharedWidth : Node.WIDTH;
    hoverHeight = locked ? titleHeight + descHeight - LOCK_HOVER_TRIM : Node.HEIGHT;

    if (isOver(mouseX, mouseY, left, top, hoverWidth, hoverHeight)) {
      screen.tooltipManager().requestTooltip(node, 0);
      if (screen.tooltipManager().isHoldingTooltip()) {
        screen.tooltipManager().updateHold();
      }
    } else {
      screen.tooltipManager().unlockTooltip();
      screen.tooltipManager().resetHold();
    }
  }

  /** A right click on the box toggles the lock. Other clicks inside the box are absorbed. */
  public boolean onMouseClick(int mouseX, int mouseY, int button) {
    int left = (int) screenPos.x;
    int top = (int) screenPos.y;
    if (button == LEFT_BUTTON && isOver(mouseX, mouseY, left, top, Node.WIDTH, Node.HEIGHT)) {
      node.click();
      screen.tooltipManager().unlockTooltip();
      return true;
    }
    if (!isOver(mouseX, mouseY, left, top, hoverWidth, hoverHeight)) {
      return false;
    }
    if (button == RIGHT_BUTTON && isLockingAllowed()) {
      if (screen.tooltipManager().isTooltipLockedFor(node)) {
        screen.tooltipManager().unlockTooltip();
      } else {
        screen.tooltipManager().lockTooltip(node);
        FxHelper.playTooltipLock();
      }
    }
    return button == LEFT_BUTTON || button == RIGHT_BUTTON;
  }

  private static boolean isOver(int mouseX, int mouseY, int left, int top, int width, int height) {
    return mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height;
  }

  public Node node() {
    return node;
  }

  public TooltipTitle title() {
    return title;
  }

  public TooltipDescription description() {
    return description;
  }

  public EnchantingTableScreen screen() {
    return screen;
  }

  public void setLockingAllowed(boolean allowed) {
    lockingAllowed = allowed;
  }

  public boolean isLockingAllowed() {
    return lockingAllowed;
  }
}
