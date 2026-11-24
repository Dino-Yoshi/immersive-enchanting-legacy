package com.dinoyoshi.immersiveenchanting.gui.core;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;

/**
 * A texture stretched to any size by keeping its border. The borders come from each texture's
 * {@code .png.mcmeta}, since 1.12.2 has no GUI sprite scaling.
 */
public enum NineSliceSprite {
  TOOLTIP_DESCRIPTION("textures/gui/sprites/tooltip/tooltip_description.png", 200, 26, 10),
  TOOLTIP_OBTAINED("textures/gui/sprites/tooltip/tooltip_obtained.png", 200, 26, 10),
  TOOLTIP_UNOBTAINED("textures/gui/sprites/tooltip/tooltip_unobtained.png", 200, 26, 10);

  private final ResourceLocation location;
  private final int textureWidth;
  private final int textureHeight;
  private final int border;

  NineSliceSprite(String path, int textureWidth, int textureHeight, int border) {
    this.location = new ResourceLocation(ImmersiveEnchanting.MODID, path);
    this.textureWidth = textureWidth;
    this.textureHeight = textureHeight;
    this.border = border;
  }

  /** Draws the texture at x, y, stretched to width by height with its borders kept whole. */
  public void draw(int x, int y, int width, int height) {
    Sprite.tint(0xFFFFFFFF);
    Minecraft.getMinecraft().getTextureManager().bindTexture(location);
    int bx = Math.min(border, width / 2);
    int by = Math.min(border, height / 2);
    int[] srcX = {0, border, textureWidth - border};
    int[] srcW = {border, textureWidth - 2 * border, border};
    int[] srcY = {0, border, textureHeight - border};
    int[] srcH = {border, textureHeight - 2 * border, border};
    int[] dstX = {x, x + bx, x + width - bx};
    int[] dstW = {bx, width - 2 * bx, bx};
    int[] dstY = {y, y + by, y + height - by};
    int[] dstH = {by, height - 2 * by, by};
    for (int row = 0; row < 3; row++) {
      for (int col = 0; col < 3; col++) {
        if (dstW[col] <= 0 || dstH[row] <= 0) {
          continue;
        }
        Gui.drawScaledCustomSizeModalRect(
            dstX[col],
            dstY[row],
            srcX[col],
            srcY[row],
            srcW[col],
            srcH[row],
            dstW[col],
            dstH[row],
            textureWidth,
            textureHeight);
      }
    }
  }
}
