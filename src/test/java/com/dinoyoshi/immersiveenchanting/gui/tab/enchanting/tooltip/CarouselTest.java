package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CarouselTest {

  @Test
  void showsTheNextOptionAfterEachSpeedInterval() {
    assertEquals(0, Carousel.index(2, 700, 0));
    assertEquals(0, Carousel.index(2, 700, 699));
    assertEquals(1, Carousel.index(2, 700, 700));
    assertEquals(0, Carousel.index(2, 700, 1400));
  }

  @Test
  void aSingleOptionNeverChanges() {
    assertEquals(0, Carousel.index(1, 700, 0));
    assertEquals(0, Carousel.index(1, 700, 123_456));
  }

  @Test
  void noOptionsHasNoIndex() {
    assertEquals(-1, Carousel.index(0, 700, 5_000));
  }
}
