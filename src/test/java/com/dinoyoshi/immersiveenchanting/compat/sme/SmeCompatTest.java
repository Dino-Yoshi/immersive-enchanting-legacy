package com.dinoyoshi.immersiveenchanting.compat.sme;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SmeCompatTest {

  @Test
  void refusesAVersionBelowOnePointZeroPointEight() {
    assertFalse(SmeCompat.isSupported("1.0.7"));
    assertFalse(SmeCompat.isSupported("1.0.0"));
    assertFalse(SmeCompat.isSupported("0.9.9"));
  }

  @Test
  void acceptsOnePointZeroPointEightAndNewer() {
    assertTrue(SmeCompat.isSupported("1.0.8"));
    assertTrue(SmeCompat.isSupported("1.0.9"));
    assertTrue(SmeCompat.isSupported("2.0.0"));
  }

  @Test
  void ignoresAnIndevSuffixAfterTheDigits() {
    assertTrue(SmeCompat.isSupported("1.0.9-indev"));
    assertFalse(SmeCompat.isSupported("1.0.7-indev"));
  }

  @Test
  void readsAMissingPatchAsZero() {
    assertTrue(SmeCompat.isSupported("1.1"));
    assertFalse(SmeCompat.isSupported("1.0"));
  }

  @Test
  void refusesAVersionWithNoDigits() {
    assertFalse(SmeCompat.isSupported("garbage"));
    assertFalse(SmeCompat.isSupported(""));
  }
}
