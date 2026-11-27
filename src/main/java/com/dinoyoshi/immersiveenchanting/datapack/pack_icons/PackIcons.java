package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import java.io.IOException;
import net.minecraft.client.resources.IResourceManager;

/** The pack icon table of the client, rebuilt on every resource reload. */
public final class PackIcons {

  private static PackIconTable table = PackIconTable.empty();

  private PackIcons() {}

  /**
   * Reads the enabled packs' rule files. On failure the table stays empty and the nodes keep their
   * icons.
   */
  public static void reload(IResourceManager resources) {
    try {
      table = PackIconTable.build(PackRuleReader.read());
    } catch (ReflectiveOperationException | RuntimeException | IOException e) {
      ImmersiveEnchanting.LOGGER.warn("Could not read the pack icons: {}", e.toString());
      table = PackIconTable.empty();
    }
    ImmersiveEnchanting.LOGGER.info(
        "Pack icons: {} rule files read, {} skipped for not following OptiFine's CIT format for"
            + " enchanted books (see docs/pack-icons.md)",
        table.ruleFiles(),
        table.rejected());
  }

  public static PackIconTable table() {
    return table;
  }
}
