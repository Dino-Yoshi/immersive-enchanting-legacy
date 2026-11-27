package com.dinoyoshi.immersiveenchanting.gui;

import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

/** The "?" button in the tree's top-right corner that lists the table's controls on hover. */
public final class ControlsHint {

  private static final ResourceLocation BUTTON_TEXTURES =
      new ResourceLocation("textures/gui/widgets.png");

  private final EnchantingTableScreen screen;

  ControlsHint(EnchantingTableScreen screen) {
    this.screen = screen;
  }

  public boolean isShown() {
    return screen.state() == ScreenState.ENCHANTING && screen.camera() != null;
  }

  public int left() {
    return ControlsHintLayout.left(screen.camera().VIEWPORT_X, screen.camera().VIEWPORT_WIDTH);
  }

  public int top() {
    return ControlsHintLayout.top(screen.camera().VIEWPORT_Y);
  }

  public boolean contains(int mouseX, int mouseY) {
    return isShown()
        && ControlsHintLayout.contains(
            screen.camera().VIEWPORT_X,
            screen.camera().VIEWPORT_Y,
            screen.camera().VIEWPORT_WIDTH,
            mouseX,
            mouseY);
  }

  /** The tooltip lines under the mouse: the title in purple, then the controls in grey. */
  public List<String> tooltipLines(int mouseX, int mouseY) {
    if (!contains(mouseX, mouseY)) {
      return Collections.emptyList();
    }
    List<String> lines = new ArrayList<>();
    for (int i = 0; i < ControlsHintLayout.LINE_KEYS.size(); i++) {
      String color = i == 0 ? "§d" : "§7";
      lines.add(color + I18n.format(ControlsHintLayout.LINE_KEYS.get(i)));
    }
    return lines;
  }

  /** Draws a small vanilla button: the four corners of widgets.png's button, as GuiButton does. */
  void render(int mouseX, int mouseY) {
    if (!isShown()) {
      return;
    }
    boolean hovered = contains(mouseX, mouseY);
    int x = left();
    int y = top();
    int half = ControlsHintLayout.SIZE / 2;
    int v = hovered ? 86 : 66;
    Minecraft mc = Minecraft.getMinecraft();
    mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
    GlStateManager.color(1F, 1F, 1F, 1F);
    GlStateManager.enableBlend();
    screen.drawTexturedModalRect(x, y, 0, v, half, half);
    screen.drawTexturedModalRect(x + half, y, 200 - half, v, half, half);
    screen.drawTexturedModalRect(x, y + half, 0, v + 20 - half, half, half);
    screen.drawTexturedModalRect(x + half, y + half, 200 - half, v + 20 - half, half, half);
    FontRenderer font = mc.fontRenderer;
    font.drawStringWithShadow(
        "?",
        x + (ControlsHintLayout.SIZE - font.getStringWidth("?")) / 2,
        y + 2,
        hovered ? 0xFFFFA0 : 0xE0E0E0);
  }

  void renderTooltip(int mouseX, int mouseY) {
    List<String> lines = tooltipLines(mouseX, mouseY);
    if (!lines.isEmpty()) {
      screen.drawTextTooltipLines(lines, mouseX, mouseY);
    }
  }
}
