package com.dinoyoshi.immersiveenchanting.api.description;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;

/** Adds lines to a node's description each time the description is rebuilt. */
public interface DescriptionLayoutExtension {

  void extendLayout(DescriptionLayout description, NodeTooltip tooltip);
}
