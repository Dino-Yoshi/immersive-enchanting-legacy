package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;

/** Whether a node is bought, not yet bought, out of reach or a warning. */
public enum NodeState {
  UNOBTAINED(
      Sprite.BASIC_NODE_UNOBTAINED, Sprite.ADVANCED_NODE_UNOBTAINED, Sprite.ELITE_NODE_UNOBTAINED),
  OBTAINED(Sprite.BASIC_NODE_OBTAINED, Sprite.ADVANCED_NODE_OBTAINED, Sprite.ELITE_NODE_OBTAINED),
  LOCKED(Sprite.LOCKED_NODE),
  ALERT(Sprite.ALERT_NODE);

  private final Sprite basic;
  private final Sprite advanced;
  private final Sprite elite;

  NodeState(Sprite basic, Sprite advanced, Sprite elite) {
    this.basic = basic;
    this.advanced = advanced;
    this.elite = elite;
  }

  NodeState(Sprite sprite) {
    this(sprite, sprite, sprite);
  }

  public Sprite getSpriteForTier(NodeTier tier) {
    switch (tier) {
      case BASIC:
        return basic;
      case ADVANCED:
        return advanced;
      default:
        return elite;
    }
  }
}
