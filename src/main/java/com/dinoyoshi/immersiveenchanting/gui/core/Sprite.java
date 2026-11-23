package com.dinoyoshi.immersiveenchanting.gui.core;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/** A texture drawn at its own size. Each PNG is bound as its own texture. */
public enum Sprite {
  ENCHANTING_TABLE_GUI("textures/gui/container/enchanting_table.png", 256, 256),

  ENCHANTING_TABLE_TOP("textures/gui/sprites/enchantingtab/enchanting_table_top.png", 32, 32),
  BOOK_OPEN("textures/gui/sprites/enchantingtab/book_open.png", 32, 32),
  BOOK_CLOSED("textures/gui/sprites/enchantingtab/book_closed.png", 32, 32);

  private final ResourceLocation location;
  private final int width;
  private final int height;

  Sprite(String path, int width, int height) {
    this.location = new ResourceLocation(ImmersiveEnchanting.MODID, path);
    this.width = width;
    this.height = height;
  }

  /** Draws the whole texture with its top-left corner at x, y. */
  public void draw(int x, int y) {
    // Earlier fills leave their colour set, which would tint the texture.
    GlStateManager.color(1F, 1F, 1F, 1F);
    Minecraft.getMinecraft().getTextureManager().bindTexture(location);
    Gui.drawModalRectWithCustomSizedTexture(x, y, 0F, 0F, width, height, width, height);
  }
}
