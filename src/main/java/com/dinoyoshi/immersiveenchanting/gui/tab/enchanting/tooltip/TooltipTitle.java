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
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.TextFormatting;

/** The title strip of a node tooltip: the node itself, its icon and its name. */
public class TooltipTitle extends TooltipComponent {

  private static final int ICON_OFFSET = 4;
  private static final int ICON_SIZE = 16;
  private static final int BOX_OFFSET = 2;

  private final NodeTooltip tooltip;
  private final String titleText;
  private final boolean galactic;

  public TooltipTitle(NodeTooltip tooltip) {
    super(
        tooltip.node().isState(NodeState.OBTAINED)
            ? NineSliceSprite.TOOLTIP_OBTAINED
            : NineSliceSprite.TOOLTIP_UNOBTAINED);
    this.tooltip = tooltip;
    this.titleText = TextFormatting.WHITE.toString() + tooltip.node().getTitle();
    this.galactic =
        usesGalacticFont(
            tooltip.node().getState(), ServerSettings.client().obfuscateLockedEnchantments());
  }

  /**
   * Whether a title is drawn in the galactic alphabet. Locked titles are, when the server asks for
   * obfuscation, as upstream's alternate font does.
   */
  static boolean usesGalacticFont(NodeState state, boolean obfuscateLocked) {
    return state == NodeState.LOCKED && obfuscateLocked;
  }

  public String getTitleText() {
    return titleText;
  }

  /** True when the title is drawn with the galactic alphabet. */
  public boolean usesGalacticFont() {
    return galactic;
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
    FontRenderer font =
        galactic
            ? Minecraft.getMinecraft().standardGalacticFontRenderer
            : Minecraft.getMinecraft().fontRenderer;
    font.drawString(titleText, getTextStartX(), getTextStartY(), 0xFFFFFF, true);
  }
}
