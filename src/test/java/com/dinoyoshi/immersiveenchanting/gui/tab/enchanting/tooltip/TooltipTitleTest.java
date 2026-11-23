package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import org.junit.jupiter.api.Test;

class TooltipTitleTest {

  private static final String WHITE = "§f";
  private static final String OBFUSCATED = "§k";

  @Test
  void lockedTitleIsObfuscatedWhenTheSettingIsOn() {
    assertEquals(WHITE + OBFUSCATED, TooltipTitle.styleFor(NodeState.LOCKED, true));
  }

  @Test
  void lockedTitleIsReadableWhenTheSettingIsOff() {
    assertEquals(WHITE, TooltipTitle.styleFor(NodeState.LOCKED, false));
  }

  @Test
  void unlockedTitlesAreNeverObfuscated() {
    assertEquals(WHITE, TooltipTitle.styleFor(NodeState.OBTAINED, true));
    assertEquals(WHITE, TooltipTitle.styleFor(NodeState.UNOBTAINED, true));
  }
}
