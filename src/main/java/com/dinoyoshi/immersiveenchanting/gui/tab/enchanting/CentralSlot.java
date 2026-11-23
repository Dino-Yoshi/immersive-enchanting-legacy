package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasRenderable;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.UpdateToolSlotPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

/** The table top in the middle of the canvas, with the tool on an open book. */
public class CentralSlot extends CanvasRenderable {

  private static final int SIZE = 32;
  private static final int ITEM_SIZE = 16;
  private static final int LEFT_BUTTON = 0;

  public CentralSlot(Canvas canvas) {
    super(canvas);
  }

  @Override
  public void render(int mouseX, int mouseY) {
    setCenterPos(Sprite.ENCHANTING_TABLE_TOP);
    blit(Sprite.ENCHANTING_TABLE_TOP, Canvas.FULL_BRIGHTNESS);

    ItemStack tool = screen().getMenu().getToolSlot().getStack();
    if (tool.isEmpty()) {
      blit(Sprite.BOOK_CLOSED, Canvas.FULL_BRIGHTNESS);
    } else {
      blit(Sprite.BOOK_OPEN, Canvas.FULL_BRIGHTNESS);
      setCenterPos(ITEM_SIZE, ITEM_SIZE);
      item(tool, 0, 0);
      setCenterPos(Sprite.ENCHANTING_TABLE_TOP);
    }
  }

  /** The tool's name, shown when the cursor is over it. Drawn outside the canvas. */
  public void renderTooltip(int mouseX, int mouseY) {
    ItemStack tool = screen().getMenu().getToolSlot().getStack();
    setCenterPos(Sprite.ENCHANTING_TABLE_TOP);
    int offset = (SIZE - ITEM_SIZE) / 2;
    if (!tool.isEmpty()
        && canvas()
            .isMouseOver(
                canvasX() + offset, canvasY() + offset, ITEM_SIZE, ITEM_SIZE, mouseX, mouseY)) {
      screen().drawItemTooltip(tool, mouseX, mouseY);
    }
  }

  /**
   * A left click takes the tool when the cursor is empty, and puts the cursor's item in otherwise.
   */
  public boolean onMouseClick(int mouseX, int mouseY, int button) {
    setCenterPos(Sprite.ENCHANTING_TABLE_TOP);
    if (button != LEFT_BUTTON
        || !canvas().isMouseOver(canvasX(), canvasY(), SIZE, SIZE, mouseX, mouseY)) {
      return false;
    }
    boolean take = Minecraft.getMinecraft().player.inventory.getItemStack().isEmpty();
    ModPackets.sendToServer(new UpdateToolSlotPacket(take));
    return true;
  }

  private EnchantingTableScreen screen() {
    return canvas().screen();
  }
}
