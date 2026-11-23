package com.dinoyoshi.immersiveenchanting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ImmersiveEnchantingTest {

  @Test
  void modIdIsImmersiveEnchanting() {
    assertEquals("immersiveenchanting", ImmersiveEnchanting.MODID);
  }
}
