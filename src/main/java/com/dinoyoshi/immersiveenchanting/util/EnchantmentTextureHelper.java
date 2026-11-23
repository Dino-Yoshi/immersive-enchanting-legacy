package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

/** Finds the icon texture of an enchantment's node. */
public final class EnchantmentTextureHelper {

  private static final ResourceLocation FALLBACK =
      new ResourceLocation(ImmersiveEnchanting.MODID, "textures/items/ancient_book.png");

  private EnchantmentTextureHelper() {}

  /**
   * The texture at textures/enchantment/namespace/path.png, or the Ancient Book when the
   * enchantment has no icon of its own.
   */
  public static ResourceLocation getTexture(ResourceLocation enchantmentId) {
    ResourceLocation icon =
        new ResourceLocation(
            ImmersiveEnchanting.MODID,
            "textures/enchantment/"
                + enchantmentId.getNamespace()
                + '/'
                + enchantmentId.getPath()
                + ".png");
    try (IResource ignored = Minecraft.getMinecraft().getResourceManager().getResource(icon)) {
      return icon;
    } catch (IOException e) {
      return FALLBACK;
    }
  }
}
