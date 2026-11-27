package com.dinoyoshi.immersiveenchanting.gui.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SpriteTest {

  @Test
  void squareTextureIsDrawnAtTheIconSize() {
    assertEquals(16, Sprite.iconTextureHeight(16, 16, 16));
  }

  @Test
  void tallAnimationIsDrawnAsItsTopSquare() {
    assertEquals(64, Sprite.iconTextureHeight(16, 16, 64));
  }

  @Test
  void tallTextureIsScaledToItsTopSquare() {
    assertEquals(64, Sprite.iconTextureHeight(16, 32, 128));
  }

  @Test
  void wideTextureIsDrawnAtTheIconSize() {
    assertEquals(16, Sprite.iconTextureHeight(16, 32, 16));
  }

  @Test
  void textureWithNoWidthIsDrawnAtTheIconSize() {
    assertEquals(16, Sprite.iconTextureHeight(16, 0, 16));
  }
}
