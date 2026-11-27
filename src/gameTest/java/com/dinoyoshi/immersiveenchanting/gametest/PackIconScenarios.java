package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.api.node.SpriteIcon;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.math.BlockPos;

/** Scenarios for pack icons: a pack's CIT rules replace the level nodes' icons while it is on. */
final class PackIconScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String PACK_DIR = "pack-icons-pack";
  private static final String PACK_NAME = "ie-test-pack-icons";
  private static final String LEVEL_ONE_ICON = "minecraft:textures/ietest/sharpness1.png";
  private static final String LEVEL_THREE_ICON = "minecraft:textures/ietest/sharpness3.png";
  private static final String OWN_ICON =
      "immersiveenchanting:textures/enchantment/minecraft/sharpness.png";
  private static final int TABLE_X = 0;
  private static final int TABLE_Z = -640;

  private PackIconScenarios() {}

  static List<Scenario> all() {
    return Collections.singletonList(
        new Scenario("pack-icon-level-nodes", PackIconScenarios::levelNodes));
  }

  /**
   * The test pack is copied into the resource pack folder and enabled through the pack list, the
   * way a player does it. Sharpness levels 1 and 2 then show the level 1 picture, and levels 3 and
   * up the level 3 picture. In a finally the pack is disabled and its copy deleted, and the level 1
   * node is checked to show the mod's own icon again.
   */
  private static String levelNodes(Harness h) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, TABLE_X, TABLE_Z);
    File folder = h.onClient(() -> packFolder());
    List<ResourcePackRepository.Entry> previous = null;
    try {
      copyTree(testPack(), folder.toPath());
      previous = h.onClient(() -> enablePack(folder));

      NodeScenarios.openWithSword(h, table);
      NodeScenarios.awaitNodes(h);
      Map<Integer, String> icons = sharpnessIcons(h);
      h.check(icons.containsKey(1), "no level 1 sharpness node with an icon");
      for (Map.Entry<Integer, String> level : icons.entrySet()) {
        String expected = level.getKey() <= 2 ? LEVEL_ONE_ICON : LEVEL_THREE_ICON;
        h.check(
            expected.equals(level.getValue()),
            "sharpness level " + level.getKey() + " shows " + level.getValue());
      }
      String bookIcon = bookTabIcon(h);
      h.check(LEVEL_THREE_ICON.equals(bookIcon), "the book tab shows " + bookIcon);
      NodeScenarios.closeScreen(h);
    } finally {
      if (previous != null) {
        List<ResourcePackRepository.Entry> restore = previous;
        h.onClient(
            () -> {
              disablePack(restore);
              return null;
            });
      }
      deleteTree(folder.toPath());
    }

    NodeScenarios.openWithSword(h, table);
    NodeScenarios.awaitNodes(h);
    String restored = sharpnessIcons(h).get(1);
    h.check(OWN_ICON.equals(restored), "after the pack was disabled level 1 shows " + restored);
    String restoredBook = bookTabIcon(h);
    h.check(
        OWN_ICON.equals(restoredBook),
        "after the pack was disabled the book tab shows " + restoredBook);
    NodeScenarios.closeScreen(h);
    return "a pack's CIT rules replace the sharpness node icons until the pack is disabled";
  }

  /** Switches the open table to its book tab and returns the icon the tab gives sharpness. */
  private static String bookTabIcon(Harness h) throws Exception {
    BookTabScenarios.clickScreen(
        h, BookTabScenarios.TAB_BUTTON_X + 4, BookTabScenarios.TAB_BUTTON_Y + 4);
    return h.onClient(
        () ->
            ((EnchantingTableScreen) Minecraft.getMinecraft().currentScreen)
                .bookTab()
                .iconOf(SHARPNESS)
                .toString());
  }

  /** The folder the client reads resource packs from, with the test pack's name. */
  private static File packFolder() {
    return new File(
        Minecraft.getMinecraft().getResourcePackRepository().getDirResourcepacks(), PACK_NAME);
  }

  /**
   * Adds the copied pack to the enabled packs, after the ones already on, and reloads resources.
   */
  private static List<ResourcePackRepository.Entry> enablePack(File folder) {
    ResourcePackRepository repository = Minecraft.getMinecraft().getResourcePackRepository();
    repository.updateRepositoryEntriesAll();
    ResourcePackRepository.Entry entry = null;
    for (ResourcePackRepository.Entry candidate : repository.getRepositoryEntriesAll()) {
      if (PACK_NAME.equals(candidate.getResourcePackName())) {
        entry = candidate;
      }
    }
    if (entry == null) {
      throw new IllegalStateException("no entry for " + folder);
    }
    List<ResourcePackRepository.Entry> previous =
        new ArrayList<>(repository.getRepositoryEntries());
    List<ResourcePackRepository.Entry> enabled = new ArrayList<>(previous);
    enabled.add(entry);
    repository.setRepositories(enabled);
    Minecraft.getMinecraft().refreshResources();
    return previous;
  }

  private static void disablePack(List<ResourcePackRepository.Entry> previous) {
    ResourcePackRepository repository = Minecraft.getMinecraft().getResourcePackRepository();
    repository.setRepositories(previous);
    Minecraft.getMinecraft().refreshResources();
  }

  /** The icon texture of every sharpness node that draws a sprite, keyed by level. */
  private static Map<Integer, String> sharpnessIcons(Harness h) throws Exception {
    return h.onClient(
        () -> {
          Map<Integer, String> icons = new TreeMap<>();
          for (Node node : NodeScenarios.nodeList()) {
            if (SHARPNESS.equals(node.branchId()) && node.getIcon() instanceof SpriteIcon) {
              icons.put(node.getPosition() + 1, ((SpriteIcon) node.getIcon()).id().toString());
            }
          }
          return icons;
        });
  }

  private static Path testPack() throws URISyntaxException {
    File marker =
        new File(
            PackIconScenarios.class
                .getClassLoader()
                .getResource(PACK_DIR + "/pack.mcmeta")
                .toURI());
    return marker.getParentFile().toPath();
  }

  private static void copyTree(Path from, Path to) throws IOException {
    List<Path> paths;
    try (Stream<Path> walk = Files.walk(from)) {
      paths = walk.collect(Collectors.toList());
    }
    for (Path source : paths) {
      Path target = to.resolve(from.relativize(source).toString());
      if (Files.isDirectory(source)) {
        Files.createDirectories(target);
      } else {
        Files.createDirectories(target.getParent());
        Files.copy(source, target);
      }
    }
  }

  private static void deleteTree(Path root) throws IOException {
    if (!Files.exists(root)) {
      return;
    }
    List<Path> paths;
    try (Stream<Path> walk = Files.walk(root)) {
      paths = walk.collect(Collectors.toList());
    }
    Collections.reverse(paths);
    for (Path path : paths) {
      Files.delete(path);
    }
  }
}
