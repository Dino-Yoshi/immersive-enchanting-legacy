package com.dinoyoshi.immersiveenchanting.config;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraftforge.common.config.Config;

@Config(
    modid = ImmersiveEnchanting.MODID,
    name = ImmersiveEnchanting.MODID + "/client",
    category = "general")
@Config.LangKey("immersiveenchanting.config.client")
public final class ClientConfig {

  @Config.LangKey("immersiveenchanting.config.show_added_by_tooltip")
  @Config.Comment("Display which mod adds the enchantment on ancient books.")
  public static boolean showAddedByTooltip = false;

  @Config.LangKey("immersiveenchanting.config.item_carousel_speed")
  @Config.Comment("How fast items will switch in the enchanting table tooltip (in milliseconds).")
  public static int itemCarouselSpeed = 700;

  @Config.LangKey("immersiveenchanting.config.play_node_hover_sounds")
  @Config.Comment("Play node hover sounds in the enchanting table GUI.")
  public static boolean playNodeHoverSounds = true;

  private ClientConfig() {}
}
