package com.dinoyoshi.immersiveenchanting.api.node.internal;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.node.NodeData;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import net.minecraft.util.ResourceLocation;

/** The value of a mod filter node: the mod it filters by, or {@link #ALL_MODS} for every mod. */
public final class ModFilterNodeData {

  public static final String ALL_MODS = "all";

  public static final ResourceLocation TYPE =
      new ResourceLocation(ImmersiveEnchanting.MODID, "mod_filter");

  private final String modid;

  private ModFilterNodeData(String modid) {
    this.modid = modid;
  }

  /** A click sets the enchanting tab's filter, or clears it for All, and rebuilds the branches. */
  public static NodeData<ModFilterNodeData> create(String modid) {
    return new NodeData<>(
        TYPE,
        new ModFilterNodeData(modid),
        (data, node) -> {
          EnchantingTableScreen screen = node.canvas().screen();
          String filter = ALL_MODS.equals(data.modid()) ? null : data.modid();
          screen.enchantingTab().setFilteredModid(filter);
          screen.rebuildBranches();
        });
  }

  public String modid() {
    return modid;
  }
}
