package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.compat.sme.SmeCompat;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import net.minecraft.enchantment.Enchantment;

/**
 * Records So Many Enchantments' live upgrade recipes and checks each variant against its committed
 * fixture. A variant edits SME's upgrade config in place, rebuilds its recipes and restores both
 * afterwards.
 */
final class SmeRecipeScenarios {

  private static final String FIXTURE_DIR_PROPERTY = "immersiveenchanting.smeFixtureDir";
  private static final String GAME_TEST_DIR_PROPERTY = "immersiveenchanting.gameTestDir";
  private static final String DEFAULT_GAME_TEST_DIR = "build/game-tests";
  private static final String HEADER =
      "input\tinput_max\toutput\toutput_max\toutput_level_at_input_max";
  private static final String RECIPE_CLASS = "com.shultrea.rin.util.UpgradeRecipe";
  private static final String CONFIG_CLASS = "com.shultrea.rin.config.ModConfig";
  private static final String PROVIDER_CLASS = "com.shultrea.rin.config.ConfigProvider";
  private static final String TIER_CACHE = "upgradeTierEntries";

  private SmeRecipeScenarios() {}

  /** Edits one field of SME's upgrade config. */
  interface Change {
    void apply(Object upgrade) throws Exception;
  }

  static List<Scenario> all() {
    List<Scenario> scenarios = new ArrayList<>();
    scenarios.add(
        new Scenario(
            "sme-fixture-player-stable",
            Scenario.Launch.SME_STABLE,
            h -> recordAndCheck(h, "player-stable", null)));
    scenarios.add(
        new Scenario(
            "sme-fixture-upgrading-off",
            Scenario.Launch.SME_STABLE,
            SmeRecipeScenarios::upgradingOff));
    scenarios.add(
        new Scenario(
            "sme-fixture-edited-order",
            Scenario.Launch.SME_STABLE,
            h -> recordAndCheck(h, "edited-order", SmeRecipeScenarios::dropChainAndBridge)));
    scenarios.add(
        new Scenario(
            "sme-fixture-mode-0",
            Scenario.Launch.SME_STABLE,
            h -> recordAndCheck(h, "mode-0", set("upgradedTierLevelMode", 0))));
    scenarios.add(
        new Scenario(
            "sme-fixture-sme-default",
            Scenario.Launch.SME_DEFAULT,
            h -> recordAndCheck(h, "sme-default", null)));
    scenarios.add(
        new Scenario(
            "sme-fixture-player-beta",
            Scenario.Launch.SME_BETA,
            h -> recordAndCheck(h, "player-beta", null)));
    scenarios.add(
        new Scenario(
            "sme-fixture-clashes-player-stable",
            Scenario.Launch.SME_STABLE,
            h -> recordClashes(h, "player-stable")));
    scenarios.add(
        new Scenario(
            "sme-fixture-clashes-sme-default",
            Scenario.Launch.SME_DEFAULT,
            h -> recordClashes(h, "sme-default")));
    scenarios.add(
        new Scenario(
            "sme-fixture-clashes-player-beta",
            Scenario.Launch.SME_BETA,
            h -> recordClashes(h, "player-beta")));
    return scenarios;
  }

  /** Upgrading off drops every tier upgrade. The enable switch alone is recorded for comparison. */
  private static String upgradingOff(Harness h) throws Exception {
    String fixture = recordAndCheck(h, "upgrading-off", set("allowTierUpgrades", false));
    int alone =
        h.onClient(() -> underVariant(set("enableUpgrading", false), () -> dumpLines().size() - 1));
    return fixture + "; enableUpgrading=false alone gives " + alone + " upgrades";
  }

  private static String recordAndCheck(Harness h, String variant, Change change) throws Exception {
    return h.onClient(
        () ->
            underVariant(
                change,
                () -> {
                  List<String> live = dumpLines();
                  File dump = writeDump(variant, live);
                  checkAgainstFixture(variant, live, dump);
                  return (live.size() - 1) + " upgrades match fixture " + variant;
                }));
  }

  private static String recordClashes(Harness h, String config) throws Exception {
    return h.onClient(
        () -> {
          List<String> lines = clashLines();
          File dump = writeDump(config + "-clashes", lines);
          checkAgainstFixture(config + "-clashes", lines, dump);
          return (lines.size() - 1) + " enchantments match fixture " + config + "-clashes";
        });
  }

  /**
   * The live clash table as fixture lines: the header, then one row per registered enchantment,
   * sorted by registry name, listing the enchantments it clashes with.
   */
  private static List<String> clashLines() {
    List<Enchantment> all = new ArrayList<>();
    for (Enchantment enchantment : Enchantment.REGISTRY) {
      all.add(enchantment);
    }
    all.sort(Comparator.comparing(enchantment -> enchantment.getRegistryName().toString()));
    List<String> lines = new ArrayList<>();
    lines.add("enchantment\tclashes");
    for (Enchantment a : all) {
      List<String> clashing = new ArrayList<>();
      for (Enchantment b : all) {
        if (b != a && !a.isCompatibleWith(b)) {
          clashing.add(b.getRegistryName().toString());
        }
      }
      Collections.sort(clashing);
      lines.add(
          a.getRegistryName() + "\t" + (clashing.isEmpty() ? "-" : String.join(",", clashing)));
    }
    return lines;
  }

  /**
   * Drops the looting chain and removes Advanced Sharpness from the sharpness chain, so SME bridges
   * Sharpness straight to Supreme Sharpness.
   */
  static void dropChainAndBridge(Object upgrade) throws Exception {
    List<String> chains = new ArrayList<>();
    for (String chain : (String[]) field(upgrade, "enchantUpgradeOrder")) {
      List<String> tiers =
          Arrays.stream(chain.split(",")).map(String::trim).collect(Collectors.toList());
      if (tiers.contains("minecraft:looting")) {
        continue;
      }
      if (tiers.contains("minecraft:sharpness")) {
        tiers.remove("somanyenchantments:advancedsharpness");
      }
      chains.add(String.join(", ", tiers));
    }
    upgrade.getClass().getField("enchantUpgradeOrder").set(upgrade, chains.toArray(new String[0]));
  }

  static Change set(String name, Object value) {
    return upgrade -> upgrade.getClass().getField(name).set(upgrade, value);
  }

  /**
   * Runs the steps with the change applied to SME's upgrade config, and with the table's rules
   * rebuilt from it. Afterwards the config and the table's rules go back as they were.
   */
  static void withVariant(Harness h, Change change, UpgradeScenarios.Steps body) throws Exception {
    Map<Field, Object> saved =
        h.onClient(
            () -> {
              Map<Field, Object> values = applyChange(change);
              publishRules();
              return values;
            });
    try {
      body.run();
    } finally {
      h.onClient(
          () -> {
            restoreChange(saved);
            publishRules();
            return null;
          });
    }
  }

  /** Hands SME's live recipes to the table's rules, on the server and the client. */
  private static void publishRules() {
    SmeCompat.loadUpgrades();
    UpgradeList.setClient(UpgradeList.server());
  }

  private static Object field(Object target, String name) throws Exception {
    return target.getClass().getField(name).get(target);
  }

  /**
   * Runs the body with the change applied, then restores the upgrade config and rebuilds the
   * recipes from it. Without a change the body runs on the config as loaded.
   */
  private static <T> T underVariant(Change change, Callable<T> body) throws Exception {
    if (change == null) {
      return body.call();
    }
    Map<Field, Object> saved = applyChange(change);
    try {
      return body.call();
    } finally {
      restoreChange(saved);
    }
  }

  /** Applies the change and rebuilds the recipes, returning the saved values for restoring. */
  private static Map<Field, Object> applyChange(Change change) throws Exception {
    Object upgrade = upgradeConfig();
    Map<Field, Object> saved = new LinkedHashMap<>();
    for (Field field : upgrade.getClass().getFields()) {
      if (!Modifier.isStatic(field.getModifiers())) {
        saved.put(field, field.get(upgrade));
      }
    }
    try {
      change.apply(upgrade);
      rebuildRecipes();
    } catch (Exception e) {
      restoreChange(saved);
      throw e;
    }
    return saved;
  }

  private static void restoreChange(Map<Field, Object> saved) throws Exception {
    Object upgrade = upgradeConfig();
    for (Map.Entry<Field, Object> entry : saved.entrySet()) {
      entry.getKey().set(upgrade, entry.getValue());
    }
    rebuildRecipes();
  }

  private static Object upgradeConfig() throws Exception {
    return Class.forName(CONFIG_CLASS).getField("upgrade").get(null);
  }

  /** Clears SME's cached tier order, then rebuilds its recipes from the config. */
  private static void rebuildRecipes() throws Exception {
    Field cache = Class.forName(PROVIDER_CLASS).getDeclaredField(TIER_CACHE);
    cache.setAccessible(true);
    cache.set(null, null);
    Class<?> recipes = Class.forName(RECIPE_CLASS);
    recipes.getMethod("resetUpgradeRecipes").invoke(null);
    recipes.getMethod("initUpgradeRecipes").invoke(null);
  }

  /** The live recipes as fixture lines: the header, then one row per recipe with both ends set. */
  private static List<String> dumpLines() throws Exception {
    Class<?> recipeClass = Class.forName(RECIPE_CLASS);
    List<?> recipes = (List<?>) recipeClass.getField("UPGRADE_RECIPES").get(null);
    Method input = recipeClass.getMethod("getInput");
    Method output = recipeClass.getMethod("getOutputEnchant");
    Method outputLevel = recipeClass.getMethod("getOutputLvl", int.class);
    List<String[]> rows = new ArrayList<>();
    for (Object recipe : recipes) {
      Enchantment in = (Enchantment) input.invoke(recipe);
      Enchantment out = (Enchantment) output.invoke(recipe);
      if (in == null || out == null) {
        continue;
      }
      rows.add(
          new String[] {
            in.getRegistryName().toString(),
            String.valueOf(in.getMaxLevel()),
            out.getRegistryName().toString(),
            String.valueOf(out.getMaxLevel()),
            String.valueOf(outputLevel.invoke(recipe, in.getMaxLevel()))
          });
    }
    rows.sort(Comparator.comparing((String[] row) -> row[0]).thenComparing(row -> row[2]));
    List<String> lines = new ArrayList<>();
    lines.add(HEADER);
    for (String[] row : rows) {
      lines.add(String.join("\t", row));
    }
    return lines;
  }

  private static File writeDump(String variant, List<String> lines) throws Exception {
    File dir =
        new File(System.getProperty(GAME_TEST_DIR_PROPERTY, DEFAULT_GAME_TEST_DIR), "sme-recipes");
    dir.mkdirs();
    File dump = new File(dir, variant + ".tsv");
    Files.write(dump.toPath(), (String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
    return dump;
  }

  private static void checkAgainstFixture(String variant, List<String> live, File dump)
      throws Exception {
    File fixture = new File(System.getProperty(FIXTURE_DIR_PROPERTY), variant + ".tsv");
    List<String> expected =
        fixture.exists()
            ? Files.readAllLines(fixture.toPath(), StandardCharsets.UTF_8)
            : new ArrayList<>();
    int lines = Math.max(expected.size(), live.size());
    for (int i = 0; i < lines; i++) {
      String want = i < expected.size() ? expected.get(i) : "<no line>";
      String got = i < live.size() ? live.get(i) : "<no line>";
      if (!want.equals(got)) {
        throw new ScenarioFailed(
            "re-record fixture "
                + variant
                + ": copy "
                + dump.getAbsolutePath()
                + " to "
                + fixture.getAbsolutePath()
                + "; first difference at line "
                + (i + 1)
                + ": fixture ["
                + want
                + "], live ["
                + got
                + "]");
      }
    }
  }
}
