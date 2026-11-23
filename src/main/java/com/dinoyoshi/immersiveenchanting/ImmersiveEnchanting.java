package com.dinoyoshi.immersiveenchanting;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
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

  /** The mod's display name for a namespace, or the namespace when no such mod is loaded. */
  public static String getModName(String namespace) {
    ModContainer mod = Loader.instance().getIndexedModList().get(namespace);
    return capitalise(mod != null ? mod.getName() : namespace);
  }

  static String capitalise(String name) {
    if (name.isEmpty()) {
      return name;
    }
    return Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}
