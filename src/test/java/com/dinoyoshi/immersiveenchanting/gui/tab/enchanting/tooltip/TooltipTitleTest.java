package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import org.junit.jupiter.api.Test;

class TooltipTitleTest {

  @Test
  void lockedTitleUsesTheGalacticFontWhenTheSettingIsOn() {
    assertTrue(TooltipTitle.usesGalacticFont(NodeState.LOCKED, true));
  }

  @Test
  void lockedTitleUsesTheStandardFontWhenTheSettingIsOff() {
    assertFalse(TooltipTitle.usesGalacticFont(NodeState.LOCKED, false));
  }

  @Test
  void unlockedTitlesNeverUseTheGalacticFont() {
    assertFalse(TooltipTitle.usesGalacticFont(NodeState.OBTAINED, true));
    assertFalse(TooltipTitle.usesGalacticFont(NodeState.UNOBTAINED, true));
  }
}
