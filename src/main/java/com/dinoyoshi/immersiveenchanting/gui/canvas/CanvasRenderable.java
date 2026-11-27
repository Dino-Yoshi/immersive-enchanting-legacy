package com.dinoyoshi.immersiveenchanting.gui.canvas;

import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** An object on a {@link Canvas}, positioned and scaled in canvas space. */
public abstract class CanvasRenderable {

  private float canvasX;
  private float canvasY;
  private float scale = 1f;
  private final Canvas canvas;

  // The position before any scaling, so setScaleKeepPos can centre the scaled object.
  private float baseCanvasX;
  private float baseCanvasY;

  public CanvasRenderable(Canvas canvas) {
    this.canvas = canvas;
  }

  /** Draws this object on the canvas. Called every frame. */
  public abstract void render(int mouseX, int mouseY);

  public Canvas canvas() {
    return canvas;
  }

  public void setCanvasPos(float x, float y) {
    this.canvasX = x;
    this.canvasY = y;
    this.baseCanvasX = x;
    this.baseCanvasY = y;
  }

  /** Centres the object on the canvas, based on its width and height. */
  public void setCenterPos(int width, int height) {
    setCanvasPos(
        canvas().getCenter().x - (float) width / 2, canvas().getCenter().y - (float) height / 2);
  }

  public void setCenterPos(Sprite sprite) {
    setCenterPos(sprite.width(), sprite.height());
  }

  public float canvasX() {
    return canvasX;
  }

  public float canvasY() {
    return canvasY;
  }

  public float scale() {
    return scale;
  }

  public void setScale(float scale) {
    this.scale = scale;
  }

  public float getScaledLength(int length) {
    return length * scale();
  }

  /** Sets the scale and moves the object so that it stays centred on its base position. */
  public void setScaleKeepPos(float scale, Sprite sprite) {
    this.scale = scale;
    float offsetX = (sprite.width() - sprite.width() * scale) / 2f;
    float offsetY = (sprite.height() - sprite.height() * scale) / 2f;

    canvasX = baseCanvasX + offsetX;
    canvasY = baseCanvasY + offsetY;
  }

  /**
   * Draws a sprite at full brightness. Upstream drops the canvas brightness for nodes, icons and
   * branch lines, so only the tiles fade.
   */
  protected void blit(Sprite sprite) {
    blit(sprite.location(), sprite.width(), sprite.height(), 0, 0);
  }

  protected void blit(ResourceLocation texture, int width, int height) {
    blit(texture, width, height, 0, 0);
  }

  /** Draws a texture at the object's position, moved by offsetX and offsetY canvas pixels. */
  protected void blit(ResourceLocation texture, int width, int height, int offsetX, int offsetY) {
    GlStateManager.pushMatrix();
    applyScale();
    Sprite.blit(
        texture,
        (int) canvasX() + offsetX,
        (int) canvasY() + offsetY,
        width,
        height,
        Canvas.FULL_BRIGHTNESS);
    GlStateManager.popMatrix();
  }

  /** Draws a square icon of {@code size} pixels at the object's position, moved by the offsets. */
  protected void blitIcon(ResourceLocation texture, int size, int offsetX, int offsetY) {
    GlStateManager.pushMatrix();
    applyScale();
    Sprite.blitIcon(
        texture,
        (int) canvasX() + offsetX,
        (int) canvasY() + offsetY,
        size,
        Canvas.FULL_BRIGHTNESS);
    GlStateManager.popMatrix();
  }

  protected void item(ItemStack stack, int offsetX, int offsetY) {
    GlStateManager.pushMatrix();
    applyScale();
    RenderHelper.enableGUIStandardItemLighting();
    Minecraft.getMinecraft()
        .getRenderItem()
        .renderItemAndEffectIntoGUI(stack, (int) canvasX() + offsetX, (int) canvasY() + offsetY);
    RenderHelper.disableStandardItemLighting();
    GlStateManager.popMatrix();
  }

  private void applyScale() {
    GlStateManager.translate(canvasX(), canvasY(), 0F);
    GlStateManager.scale(scale(), scale(), 1F);
    GlStateManager.translate(-canvasX(), -canvasY(), 0F);
  }
}
