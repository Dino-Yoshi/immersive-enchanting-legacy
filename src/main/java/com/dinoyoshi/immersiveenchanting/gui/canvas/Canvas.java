package com.dinoyoshi.immersiveenchanting.gui.canvas;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.BranchManager;

/** The tiled background behind the nodes. It dims while a tooltip is open. */
public class Canvas {

  public static final int FULL_BRIGHTNESS = 0xFFFFFFFF;
  public static final int TINTED_BRIGHTNESS = 0xFF353535;

  private static final int TILE_SIZE = 16;
  private static final int TILE_MARGIN = 2;
  private static final int MIN_HIGHEST_LEVEL = 5;
  private static final float FADE_DELTA = 0.02f;
  private static final float FADE_SPEED = 5f;

  private final EnchantingTableScreen screen;
  private int brightness = TINTED_BRIGHTNESS;
  private int backgroundTileCount;
  private int width;
  private int height;

  public Canvas(EnchantingTableScreen screen) {
    this.screen = screen;
    setSize(32);
  }

  public EnchantingTableScreen screen() {
    return screen;
  }

  /** Draws the tiles that fall inside the camera's viewport. */
  public void render(int mouseX, int mouseY) {
    updateBrightness(screen().tooltipManager().hasActiveTooltip(), FADE_DELTA);
    if (screen.isState(ScreenState.BOOKS)) {
      brightness = FULL_BRIGHTNESS;
    }

    Sprite tile =
        screen().enchantingTab().isDisplay(EnchantingTab.Display.ENCHANTMENTS)
            ? Sprite.BACKGROUND_TILE
            : Sprite.ALT_BACKGROUND_TILE;
    float viewportLeft = screen().camera().VIEWPORT_X;
    float viewportTop = screen().camera().VIEWPORT_Y;
    float viewportRight = viewportLeft + screen().camera().VIEWPORT_WIDTH;
    float viewportBottom = viewportTop + screen().camera().VIEWPORT_HEIGHT;
    float size = getScaledLength(TILE_SIZE);

    for (int x = 0; x < backgroundTileCount; x++) {
      for (int y = 0; y < backgroundTileCount; y++) {
        Vector screenPos = canvasToScreen(x * TILE_SIZE, y * TILE_SIZE);
        if (screenPos.x + size < viewportLeft
            || screenPos.x > viewportRight
            || screenPos.y + size < viewportTop
            || screenPos.y > viewportBottom) {
          continue;
        }
        tile.draw(x * TILE_SIZE, y * TILE_SIZE, brightness);
      }
    }
  }

  /** Sizes the canvas so that nodes at the furthest branch depth are not clipped. */
  public void setSizeToFitNodes(int highestEnchantmentLevel, int longestBranch) {
    int level = Math.max(MIN_HIGHEST_LEVEL, Math.max(highestEnchantmentLevel, longestBranch));
    int tileCount = ((BranchManager.getNodeStep() * 2) * level + TILE_SIZE - 1) / TILE_SIZE;
    setSize(tileCount + TILE_MARGIN);
  }

  public void setSize(int tileCount) {
    this.backgroundTileCount = tileCount;
    this.width = tileCount * TILE_SIZE;
    this.height = tileCount * TILE_SIZE;
  }

  public int getSize() {
    return backgroundTileCount * TILE_SIZE;
  }

  /** The centre of the canvas, in canvas pixels. */
  public Vector getCenter() {
    return new Vector(width / 2, height / 2);
  }

  /** Converts a canvas position to a window position, using the camera's offset and zoom. */
  public Vector canvasToScreen(float x, float y) {
    float zoom = screen().camera().zoom();
    return new Vector(
        (x - screen().camera().x()) * zoom + screen().camera().VIEWPORT_X,
        (y - screen().camera().y()) * zoom + screen().camera().VIEWPORT_Y);
  }

  /** Converts a window position back to a canvas position. */
  public Vector screenToCanvas(float x, float y) {
    float zoom = screen().camera().zoom();
    return new Vector(
        (x - screen().camera().VIEWPORT_X) / zoom + screen().camera().x(),
        (y - screen().camera().VIEWPORT_Y) / zoom + screen().camera().y());
  }

  /** Lerps the tint toward dim while a tooltip is open, or while no tool is loaded. */
  private void updateBrightness(boolean hovered, float deltaTime) {
    int target = hovered ? TINTED_BRIGHTNESS : FULL_BRIGHTNESS;
    if (screen().getMenu().getToolSlot().getStack().isEmpty()) {
      target = TINTED_BRIGHTNESS;
    }
    int current = brightness;
    int alpha = lerp((current >> 24) & 0xFF, (target >> 24) & 0xFF, deltaTime);
    int red = lerp((current >> 16) & 0xFF, (target >> 16) & 0xFF, deltaTime);
    int green = lerp((current >> 8) & 0xFF, (target >> 8) & 0xFF, deltaTime);
    int blue = lerp(current & 0xFF, target & 0xFF, deltaTime);
    brightness = (alpha << 24) | (red << 16) | (green << 8) | blue;
  }

  private static int lerp(int current, int target, float deltaTime) {
    return current + (int) ((target - current) * FADE_SPEED * deltaTime);
  }

  public int getCurrentBrightness() {
    return brightness;
  }

  /** Whether the mouse is over a canvas rectangle, within the visible part of the viewport. */
  public boolean isMouseOver(
      float canvasX, float canvasY, float width, float height, int mouseX, int mouseY) {
    Vector screenPos = canvasToScreen(canvasX, canvasY);
    float zoom = screen().camera().zoom();
    float left = screenPos.x;
    float top = screenPos.y;
    float right = left + width * zoom;
    float bottom = top + height * zoom;

    float viewportLeft = screen().camera().VIEWPORT_X;
    float viewportTop = screen().camera().VIEWPORT_Y;
    float viewportRight = viewportLeft + screen().camera().VIEWPORT_WIDTH;
    float viewportBottom = viewportTop + screen().camera().VIEWPORT_HEIGHT;

    float visibleLeft = Math.max(left, viewportLeft);
    float visibleTop = Math.max(top, viewportTop);
    float visibleRight = Math.min(right, viewportRight);
    float visibleBottom = Math.min(bottom, viewportBottom);
    if (visibleLeft >= visibleRight || visibleTop >= visibleBottom) {
      return false;
    }
    return mouseX >= visibleLeft
        && mouseX <= visibleRight
        && mouseY >= visibleTop
        && mouseY <= visibleBottom;
  }

  /** A point in either canvas or window space. */
  public static final class Vector {
    public final float x;
    public final float y;

    public Vector(float x, float y) {
      this.x = x;
      this.y = y;
    }
  }

  private float getScaledLength(float length) {
    return length * screen().camera().zoom();
  }
}
