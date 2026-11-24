package com.dinoyoshi.immersiveenchanting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ImmersiveEnchantingTest {

  @Test
  void modIdIsImmersiveEnchanting() {
    assertEquals("immersiveenchanting", ImmersiveEnchanting.MODID);
  }

  @Test
  void capitalisesTheFirstCharacterOfAModName() {
    assertEquals("Minecraft", ImmersiveEnchanting.capitalise("minecraft"));
    assertEquals("Jei", ImmersiveEnchanting.capitalise("jei"));
    assertEquals("Forge", ImmersiveEnchanting.capitalise("Forge"));
  }

  @Test
  void keepsAnEmptyModNameEmpty() {
    assertEquals("", ImmersiveEnchanting.capitalise(""));
  }
}
