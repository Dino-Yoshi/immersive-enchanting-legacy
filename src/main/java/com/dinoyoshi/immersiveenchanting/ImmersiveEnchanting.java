package com.dinoyoshi.immersiveenchanting;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
    modid = ImmersiveEnchanting.MODID,
    name = "Immersive Enchanting Legacy",
    version = Tags.VERSION,
    acceptableRemoteVersions = "*")
public final class ImmersiveEnchanting {

  public static final String MODID = "immersiveenchanting";
  public static final Logger LOGGER = LogManager.getLogger(MODID);
}
