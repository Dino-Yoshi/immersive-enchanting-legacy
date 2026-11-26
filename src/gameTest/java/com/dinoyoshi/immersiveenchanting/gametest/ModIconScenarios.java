package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Loader;

/** Scenarios for the mod icon file: a config override replaces the icons the client draws. */
final class ModIconScenarios {

  private static final String OVERRIDE = "/overrides/mod_icons.json";
  private static final String FILE = "immersiveenchanting/mod_icons.json";
  private static final String SME_BRANCH = "immersiveenchanting:mod_filter/somanyenchantments";
  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String ENCHANTED_BOOK = "minecraft:enchanted_book";
  private static final int SETTLE_TICKS = 10;
  private static final int TABLE_X = 580;

  private ModIconScenarios() {}

  static List<Scenario> all() {
    return Scenario.inLaunch(
        Scenario.Launch.SME_STABLE,
        Collections.singletonList(
            new Scenario("mod-icon-override", ModIconScenarios::overrideReplacesIcon)));
  }

  /**
   * A test override in the config folder, read when the world reloads, puts an Enchanted Book on So
   * Many Enchantments' node. Deleting the file and reloading restores the Ancient Book.
   */
  private static String overrideReplacesIcon(Harness h) throws Exception {
    File file = new File(Loader.instance().getConfigDir(), FILE);
    try {
      writeOverride(file);
      h.reloadWorld();
      assertSmeIcon(h, TABLE_X, ENCHANTED_BOOK);
    } finally {
      Files.deleteIfExists(file.toPath());
      h.reloadWorld();
    }
    assertSmeIcon(h, TABLE_X + 20, ANCIENT_BOOK);
    return "the config override shows an Enchanted Book, and deleting it restores the Ancient Book";
  }

  /** The item id drawn on a mod's filter node, read with Tab held over a sword. */
  static String iconOf(Harness h, String branch) throws Exception {
    for (ModFilterScenarios.NodeView node : h.onClient(ModFilterScenarios::nodes)) {
      if (node.branch.equals(branch)) {
        return node.icon;
      }
    }
    return "no node for " + branch;
  }

  /** Holds Tab with a sword at x, then checks the So Many Enchantments icon. */
  private static void assertSmeIcon(Harness h, int x, String expected) throws Exception {
    BlockPos table = ModFilterScenarios.placeTable(h, x);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      ModFilterScenarios.holdTab(h, true);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(SETTLE_TICKS);
      String icon = iconOf(h, SME_BRANCH);
      h.check(expected.equals(icon), "So Many Enchantments shows " + icon + ", not " + expected);
    } finally {
      ModFilterScenarios.cleanUp(h);
    }
  }

  private static void writeOverride(File file) throws IOException {
    file.getParentFile().mkdirs();
    try (InputStream in = ModIconScenarios.class.getResourceAsStream(OVERRIDE)) {
      if (in == null) {
        throw new IOException("no test override " + OVERRIDE);
      }
      Files.copy(in, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
  }
}
