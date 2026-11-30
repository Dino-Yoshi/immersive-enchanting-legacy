package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.common.Loader;

/** Scenarios for the config screen that Forge opens from the Mods list. */
final class ConfigScreenScenarios {

  private static final int SCREEN_TICKS = 40;

  private static final List<String> TOP_TITLES =
      Arrays.asList("Client Settings", "Server Settings");

  private static final List<String> SERVER_TITLES =
      Arrays.asList(
          "Bookshelf Search Settings",
          "Enchanting Table Settings",
          "Enchanted Book Loot Settings",
          "Enchanted Book Trade Settings");

  private static final List<String> SERVER_COMMENTS =
      Arrays.asList(
          "How far the enchanting table looks for chiseled bookshelves.",
          "What players can do at the enchanting table.",
          "What happens to vanilla enchanted books from loot and mob drops.",
          "Whether librarians sell vanilla enchanted books.");

  private ConfigScreenScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("config-screen-category-titles", ConfigScreenScenarios::categoryTitles));
  }

  /**
   * Opens the config screen the way the Mods list does, then each of its category screens, and
   * reads the category buttons on every one of them, and the comments of the server categories.
   */
  private static String categoryTitles(Harness h) throws Exception {
    Minecraft mc = Minecraft.getMinecraft();
    try {
      GuiScreen top = h.onClient(() -> openFromModList(mc));
      h.awaitUntil("the config screen", false, () -> mc.currentScreen == top, SCREEN_TICKS);
      h.screenshot("config-screen-top");
      List<String> topLabels = h.onClient(() -> categoryLabels(top));
      h.check(TOP_TITLES.equals(topLabels), "the top categories are " + topLabels);
      StringBuilder report = new StringBuilder("top: " + topLabels);
      for (Object entry : h.onClient(() -> categoryEntries(top))) {
        String name = h.onClient(() -> elementName(entry)).replace('/', '-');
        GuiScreen child = h.onClient(() -> (GuiScreen) read(entry, "childScreen"));
        h.onClient(
            () -> {
              mc.displayGuiScreen(child);
              return null;
            });
        h.awaitUntil(
            "the " + name + " screen", false, () -> mc.currentScreen == child, SCREEN_TICKS);
        h.screenshot("config-screen-" + name);
        List<String> labels = h.onClient(() -> categoryLabels(child));
        if (name.endsWith("server")) {
          h.check(SERVER_TITLES.equals(labels), "the server categories are " + labels);
          List<String> comments = h.onClient(() -> categoryComments(child));
          h.check(SERVER_COMMENTS.equals(comments), "the server category comments are " + comments);
        }
        report.append("; ").append(name).append(": ").append(labels);
      }
      return report.toString();
    } finally {
      h.onClient(
          () -> {
            mc.displayGuiScreen(null);
            return null;
          });
    }
  }

  private static GuiScreen openFromModList(Minecraft mc) {
    GuiScreen config =
        FMLClientHandler.instance()
            .getGuiFactoryFor(Loader.instance().getIndexedModList().get(ImmersiveEnchanting.MODID))
            .createConfigGui(mc.currentScreen);
    mc.displayGuiScreen(config);
    return config;
  }

  private static List<Object> categoryEntries(GuiScreen screen) throws Exception {
    List<Object> entries = new ArrayList<>();
    for (Object entry : ((GuiConfig) screen).entryList.listEntries) {
      if (entry instanceof GuiConfigEntries.CategoryEntry) {
        entries.add(entry);
      }
    }
    return entries;
  }

  /** The labels of the category buttons on a config screen, in the order they are listed. */
  private static List<String> categoryLabels(GuiScreen screen) throws Exception {
    List<String> labels = new ArrayList<>();
    for (Object entry : categoryEntries(screen)) {
      labels.add(((GuiButton) read(entry, "btnSelectCategory")).displayString);
    }
    return labels;
  }

  /** The comments of the category buttons on a config screen, in the order they are listed. */
  private static List<String> categoryComments(GuiScreen screen) throws Exception {
    List<String> comments = new ArrayList<>();
    for (Object entry : categoryEntries(screen)) {
      comments.add(((IConfigElement) read(entry, "configElement")).getComment());
    }
    return comments;
  }

  private static String elementName(Object entry) throws Exception {
    return ((IConfigElement) read(entry, "configElement")).getName();
  }

  /** Reads a field the config GUI keeps protected, from the entry's class or a superclass. */
  private static Object read(Object target, String name) throws Exception {
    for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
      try {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
      } catch (NoSuchFieldException e) {
        // Look in the superclass.
      }
    }
    throw new NoSuchFieldException(name);
  }
}
