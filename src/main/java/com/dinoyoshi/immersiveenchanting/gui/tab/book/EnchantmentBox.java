package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentTextureHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

/** One row of the book tab: an enchantment's name and icon, or an empty locked box. */
final class EnchantmentBox {

  private static final int PADDING = 4;
  private static final int LONG_NAME = 15;
  private static final float LONG_NAME_SCALE = 0.75F;

  private final BookTab tab;
  private final String id;

  /** A null id is an empty row. */
  EnchantmentBox(BookTab tab, String id) {
    this.tab = tab;
    this.id = id;
  }

  void render(int x, int y) {
    boolean unlocked = id != null && tab.isUnlocked(id);
    (unlocked ? Sprite.ENCHANTMENT_BOX_UNLOCKED : Sprite.ENCHANTMENT_BOX_LOCKED).draw(x, y);
    if (id == null) {
      return;
    }
    renderText(x, y, unlocked);
    renderIcon(x, y, unlocked);
  }

  private void renderText(int x, int y, boolean unlocked) {
    String name = tab.displayName(id);
    boolean galactic = !unlocked && ServerSettings.client().obfuscateLockedEnchantments();
    String style = (galactic ? TextFormatting.GRAY : TextFormatting.WHITE).toString();
    FontRenderer font =
        galactic
            ? Minecraft.getMinecraft().standardGalacticFontRenderer
            : Minecraft.getMinecraft().fontRenderer;
    float scale = name.length() > LONG_NAME ? LONG_NAME_SCALE : 1F;
    GlStateManager.pushMatrix();
    GlStateManager.scale(scale, scale, 1F);
    font.drawStringWithShadow(
        style + name, (int) ((x + PADDING) / scale), (int) ((y + PADDING) / scale), 0xFFFFFF);
    GlStateManager.popMatrix();
  }

  private void renderIcon(int x, int y, boolean unlocked) {
    if (unlocked) {
      ResourceLocation icon = EnchantmentTextureHelper.getTexture(new ResourceLocation(id));
      Sprite.blit(icon, x + 91, y + 2, 16, 16, 0xFFFFFFFF);
    } else {
      Sprite.LOCKED_ENCHANTMENT.draw(x + 89, y);
    }
  }
}
