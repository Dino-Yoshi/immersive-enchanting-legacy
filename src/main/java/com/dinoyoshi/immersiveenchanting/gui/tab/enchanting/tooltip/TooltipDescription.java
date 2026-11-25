package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayout;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.EnchantLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.ModFilterLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.ReplicateLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.TransmuteLayoutExtension;
import com.dinoyoshi.immersiveenchanting.gui.core.NineSliceSprite;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import java.util.Arrays;
import java.util.List;

/** The box under a node tooltip's title, with the node's description and the lock hint. */
public class TooltipDescription extends TooltipComponent {

  private static final List<DescriptionLayoutExtension> EXTENSIONS =
      Arrays.<DescriptionLayoutExtension>asList(
          new EnchantLayoutExtension(),
          new TransmuteLayoutExtension(),
          new ReplicateLayoutExtension(),
          new ModFilterLayoutExtension());
  private static final int TOP_OFFSET = Node.HEIGHT - 10;
  private static final int TEXT_X = 4;
  private static final int TEXT_Y = 12;
  private static final int HINT_RIGHT = 10;
  private static final int HINT_BOTTOM = 14;

  private final NodeTooltip tooltip;
  private final DescriptionLayout layout;

  public TooltipDescription(NodeTooltip tooltip) {
    super(NineSliceSprite.TOOLTIP_DESCRIPTION);
    this.tooltip = tooltip;
    this.layout = new DescriptionLayout();
    rebuild();
  }

  /** Draws the box, the description and the lock hint. */
  public void render(int mouseX, int mouseY) {
    rebuild();

    setPos(x() + 1, y() + TOP_OFFSET);
    blitNineSliceSprite();

    setTextStartPos(x() + TEXT_X, y() + TEXT_Y);
    layout.render(getTextStartX(), getTextStartY(), mouseX, mouseY);

    if (!tooltip.isLockingAllowed()) {
      return;
    }
    Sprite hint =
        tooltip.screen().tooltipManager().isTooltipLocked()
            ? Sprite.MOUSE_HINT_ON
            : Sprite.MOUSE_HINT_OFF;
    hint.draw(x() + getWidth() - HINT_RIGHT, y() + getHeight() - HINT_BOTTOM);
  }

  private void rebuild() {
    layout.clear();
    for (DescriptionLayoutExtension extension : EXTENSIONS) {
      extension.extendLayout(layout, tooltip);
    }
  }

  public DescriptionLayout getDescriptionLayout() {
    return layout;
  }
}
