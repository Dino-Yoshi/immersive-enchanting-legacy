package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The default cost files shipped in the jar, listed in index.txt. */
public final class CostDefaults {

  private static final String FOLDER = "assets/immersiveenchanting/enchantment_costs/";

  private CostDefaults() {}

  /** Map keys are paths without ".json", such as {@code minecraft/sharpness}. */
  public static Map<String, String> read() throws IOException {
    ClassLoader loader = CostDefaults.class.getClassLoader();
    Map<String, String> defaults = new HashMap<>();
    for (String key : lines(resource(loader, FOLDER + "index.txt"))) {
      defaults.put(
          key, new String(resource(loader, FOLDER + key + ".json"), StandardCharsets.UTF_8));
    }
    return defaults;
  }

  private static List<String> lines(byte[] bytes) {
    List<String> lines = new ArrayList<>();
    for (String line : new String(bytes, StandardCharsets.UTF_8).split("\n")) {
      if (!line.trim().isEmpty()) {
        lines.add(line.trim());
      }
    }
    return lines;
  }

  private static byte[] resource(ClassLoader loader, String path) throws IOException {
    try (InputStream in = loader.getResourceAsStream(path)) {
      if (in == null) {
        throw new IOException("missing resource " + path);
      }
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buffer = new byte[4096];
      int read;
      while ((read = in.read(buffer)) != -1) {
        out.write(buffer, 0, read);
      }
      return out.toByteArray();
    }
  }
}
