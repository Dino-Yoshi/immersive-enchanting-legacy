package com.dinoyoshi.immersiveenchanting.gui.core;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** A texture drawn at its own size. Each PNG is bound as its own texture. */
public enum Sprite {
  ENCHANTING_TABLE_GUI("textures/gui/container/enchanting_table.png", 256, 256),
  BACKGROUND_TILE("textures/gui/sprites/background_tile.png", 16, 16),
  ALT_BACKGROUND_TILE("textures/gui/sprites/alt_background_tile.png", 16, 16),

  ENCHANTING_TABLE_TOP("textures/gui/sprites/enchantingtab/enchanting_table_top.png", 32, 32),
  BOOK_OPEN("textures/gui/sprites/enchantingtab/book_open.png", 32, 32),
  BOOK_CLOSED("textures/gui/sprites/enchantingtab/book_closed.png", 32, 32),

  XP_LEVEL("textures/gui/sprites/tooltip/xp_level.png", 16, 16),
  MOUSE_HINT_OFF("textures/gui/sprites/tooltip/mouse_hint_off.png", 8, 8),
  MOUSE_HINT_ON("textures/gui/sprites/tooltip/mouse_hint_on.png", 8, 8),

  SCROLLBAR("textures/gui/sprites/booktab/scrollbar.png", 14, 114),
  SCROLLER("textures/gui/sprites/booktab/scroller.png", 12, 15),
  SEARCH("textures/gui/sprites/booktab/search.png", 100, 20),
  CHECKBOX_ON("textures/gui/sprites/booktab/checkbox_on.png", 16, 16),
  CHECKBOX_OFF("textures/gui/sprites/booktab/checkbox_off.png", 16, 16),
  ENCHANTMENT_BOX_UNLOCKED("textures/gui/sprites/booktab/enchantment_box_unlocked.png", 108, 19),
  ENCHANTMENT_BOX_LOCKED("textures/gui/sprites/booktab/enchantment_box_locked.png", 108, 19),
  LOCKED_ENCHANTMENT("textures/gui/sprites/booktab/locked_enchantment.png", 19, 19),

  BASIC_NODE_UNOBTAINED("textures/gui/sprites/node/basic_node_unobtained.png", 26, 26),
  BASIC_NODE_OBTAINED("textures/gui/sprites/node/basic_node_obtained.png", 26, 26),
  ADVANCED_NODE_UNOBTAINED("textures/gui/sprites/node/advanced_node_unobtained.png", 26, 26),
  ADVANCED_NODE_OBTAINED("textures/gui/sprites/node/advanced_node_obtained.png", 26, 26),
  ELITE_NODE_UNOBTAINED("textures/gui/sprites/node/elite_node_unobtained.png", 26, 26),
  ELITE_NODE_OBTAINED("textures/gui/sprites/node/elite_node_obtained.png", 26, 26),
  LOCKED_NODE("textures/gui/sprites/node/locked_node.png", 26, 26),
  ALERT_NODE("textures/gui/sprites/node/alert_node.png", 26, 26),
  ERROR_NODE("textures/gui/sprites/node/error_node.png", 26, 26);

  private static final float BYTE = 255F;

  private final ResourceLocation location;
  private final int width;
  private final int height;

  Sprite(String path, int width, int height) {
    this.location = new ResourceLocation(ImmersiveEnchanting.MODID, path);
    this.width = width;
    this.height = height;
  }

  public ResourceLocation location() {
    return location;
  }

  public int width() {
    return width;
  }

  public int height() {
    return height;
  }

  /** Draws the whole texture with its top-left corner at x, y. */
  public void draw(int x, int y) {
    draw(x, y, 0xFFFFFFFF);
  }

  /** Draws the whole texture at x, y, multiplied by the ARGB colour. */
  public void draw(int x, int y, int argb) {
    blit(location, x, y, width, height, argb);
  }

  /** Draws a texture that is {@code width} by {@code height} pixels, tinted by an ARGB colour. */
  public static void blit(ResourceLocation texture, int x, int y, int width, int height, int argb) {
    tint(argb);
    Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
    Gui.drawModalRectWithCustomSizedTexture(x, y, 0F, 0F, width, height, width, height);
    tint(0xFFFFFFFF);
  }

  /**
   * Draws a texture as a square of {@code size} pixels. A texture taller than it is wide shows only
   * its top square, which is its first frame when it is an animation.
   */
  public static void blitIcon(ResourceLocation texture, int x, int y, int size, int argb) {
    tint(argb);
    Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
    int imageWidth = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
    int imageHeight = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
    Gui.drawModalRectWithCustomSizedTexture(
        x, y, 0F, 0F, size, size, size, iconTextureHeight(size, imageWidth, imageHeight));
    tint(0xFFFFFFFF);
  }

  /** The height a square icon of {@code size} pixels is cut from: its width scaled by the image. */
  static int iconTextureHeight(int size, int imageWidth, int imageHeight) {
    return imageWidth > 0 && imageHeight > imageWidth ? size * imageHeight / imageWidth : size;
  }

  /** Sets the colour every following draw is multiplied by. */
  static void tint(int argb) {
    GlStateManager.enableBlend();
    GlStateManager.color(
        ((argb >> 16) & 0xFF) / BYTE,
        ((argb >> 8) & 0xFF) / BYTE,
        (argb & 0xFF) / BYTE,
        ((argb >> 24) & 0xFF) / BYTE);
  }
}
