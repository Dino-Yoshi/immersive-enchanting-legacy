package com.dinoyoshi.immersiveenchanting.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

class EnchantmentTextureHelperTest {

  private static final ResourceLocation PACK =
      new ResourceLocation("minecraft:textures/ietest/sharpness1.png");
  private static final ResourceLocation OWN =
      new ResourceLocation("immersiveenchanting:textures/enchantment/minecraft/sharpness.png");
  private static final ResourceLocation ANCIENT_BOOK =
      new ResourceLocation("immersiveenchanting:textures/items/ancient_book.png");

  @Test
  void packPictureWinsWhenItExists() {
    assertEquals(PACK, EnchantmentTextureHelper.choose(Optional.of(PACK), OWN, location -> true));
  }

  @Test
  void ownIconIsUsedWhenThePackFileIsMissing() {
    assertEquals(
        OWN,
        EnchantmentTextureHelper.choose(Optional.of(PACK), OWN, location -> location.equals(OWN)));
  }

  @Test
  void ownIconIsUsedWithoutAPackPicture() {
    assertEquals(OWN, EnchantmentTextureHelper.choose(Optional.empty(), OWN, location -> true));
  }

  @Test
  void ancientBookIsUsedWhenNeitherExists() {
    assertEquals(
        ANCIENT_BOOK, EnchantmentTextureHelper.choose(Optional.of(PACK), OWN, location -> false));
  }
}
