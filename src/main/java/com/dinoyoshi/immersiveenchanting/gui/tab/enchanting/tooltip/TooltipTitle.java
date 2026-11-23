package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.api.node.ItemIcon;
import com.dinoyoshi.immersiveenchanting.api.node.NodeIcon;
import com.dinoyoshi.immersiveenchanting.api.node.SpriteIcon;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.gui.core.NineSliceSprite;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TextFormatting;

/** The title strip of a node tooltip: the node itself, its icon and its name. */
public class TooltipTitle extends TooltipComponent {

  private static final int ICON_OFFSET = 4;
  private static final int ICON_SIZE = 16;
  private static final int BOX_OFFSET = 2;

  private final NodeTooltip tooltip;
  private final String titleText;

  public TooltipTitle(NodeTooltip tooltip) {
    super(
        tooltip.node().isState(NodeState.OBTAINED)
            ? NineSliceSprite.TOOLTIP_OBTAINED
            : NineSliceSprite.TOOLTIP_UNOBTAINED);
    this.tooltip = tooltip;
    this.titleText =
        styleFor(tooltip.node().getState(), ServerSettings.client().obfuscateLockedEnchantments())
            + tooltip.node().getTitle();
  }

  /**
   * The formatting in front of a title. A locked title is obfuscated when the server asks for it,
   * which the 1.12.2 font draws as shuffled characters of the same width.
   */
  static String styleFor(NodeState state, boolean obfuscateLocked) {
    String style = TextFormatting.WHITE.toString();
    if (state == NodeState.LOCKED && obfuscateLocked) {
      style += TextFormatting.OBFUSCATED;
    }
    return style;
  }

  public String getTitleText() {
    return titleText;
  }

  /** Draws the box, then the node, its icon and the title beside it. */
  public void blitNineSliceSprite() {
    setPos(x() + BOX_OFFSET, y());
    super.blitNineSliceSprite();
    setPos(x() - BOX_OFFSET, y());

    Node node = tooltip.node();
    Sprite.blit(
        node.getState().getSpriteForTier(node.getTier()).location(),
        x(),
        y(),
        Node.WIDTH,
        Node.HEIGHT,
        0xFFFFFFFF);

    NodeIcon icon = node.getIcon();
    if (icon instanceof SpriteIcon) {
      Sprite.blit(
          ((SpriteIcon) icon).id(),
          x() + ICON_OFFSET,
          y() + ICON_OFFSET,
          ICON_SIZE,
          ICON_SIZE,
          0xFFFFFFFF);
    } else if (icon instanceof ItemIcon) {
      tooltip.screen().drawItem(((ItemIcon) icon).stack(), x() + ICON_OFFSET, y() + ICON_OFFSET);
    }

    int textY = y() + Node.HEIGHT / 2 - Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT / 2;
    setTextStartPos(x() + Node.WIDTH, textY);
    Minecraft.getMinecraft()
        .fontRenderer
        .drawString(titleText, getTextStartX(), getTextStartY(), 0xFFFFFF, true);
  }
}
