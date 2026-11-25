package com.dinoyoshi.immersiveenchanting.datapack.mod_icons;

import java.io.File;
import net.minecraftforge.fml.common.Loader;

/** Loads the mod icon map from the config folder when a server starts. */
public final class ModIconDatapack {

  private static final String FILE = "immersiveenchanting/mod_icons.json";

  private static volatile ModIconMap server;

  private ModIconDatapack() {}

  public static void reload() {
    File file = new File(Loader.instance().getConfigDir(), FILE);
    server = ModIconMap.load(file.toPath());
  }

  /** The map the server sends to each client at login. The bundled map before the first start. */
  public static ModIconMap server() {
    ModIconMap map = server;
    return map != null ? map : ModIconMap.bundled();
  }
}
