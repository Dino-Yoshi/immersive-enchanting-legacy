package com.dinoyoshi.immersiveenchanting.config;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraftforge.common.config.Config;

@Config(
    modid = ImmersiveEnchanting.MODID,
    name = ImmersiveEnchanting.MODID + "/client",
    category = "general")
public final class ClientConfig {

  @Config.LangKey("immersiveenchanting.config.show_added_by_tooltip")
  @Config.Comment("Display which mod adds the enchantment on ancient books.")
  public static boolean showAddedByTooltip = false;

  private ClientConfig() {}
}
