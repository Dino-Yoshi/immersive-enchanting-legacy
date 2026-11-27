package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.datapack.pack_icons.PackIcons;
import java.io.IOException;
import java.util.Optional;
import java.util.function.Predicate;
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
    return choose(Optional.empty(), ownIcon(enchantmentId), EnchantmentTextureHelper::exists);
  }

  /** The picture a resource pack gives the enchantment at this level, else the icon above. */
  public static ResourceLocation getTexture(ResourceLocation enchantmentId, int level) {
    Optional<ResourceLocation> pack = PackIcons.table().texture(enchantmentId.toString(), level);
    return choose(pack, ownIcon(enchantmentId), EnchantmentTextureHelper::exists);
  }

  /** The pack picture when it exists, else our own icon when it exists, else the Ancient Book. */
  static ResourceLocation choose(
      Optional<ResourceLocation> pack, ResourceLocation own, Predicate<ResourceLocation> exists) {
    if (pack.isPresent() && exists.test(pack.get())) {
      return pack.get();
    }
    return exists.test(own) ? own : FALLBACK;
  }

  private static ResourceLocation ownIcon(ResourceLocation enchantmentId) {
    return new ResourceLocation(
        ImmersiveEnchanting.MODID,
        "textures/enchantment/"
            + enchantmentId.getNamespace()
            + '/'
            + enchantmentId.getPath()
            + ".png");
  }

  private static boolean exists(ResourceLocation location) {
    try (IResource ignored = Minecraft.getMinecraft().getResourceManager().getResource(location)) {
      return true;
    } catch (IOException e) {
      return false;
    }
  }
}
