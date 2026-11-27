package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CostRegistryTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String DISABLED_CACTUS =
      "{\"enabled\": false, \"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";
  private static final String CACTUS_ONCE =
      "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";
  private static final List<String> ENCHANTMENTS = Arrays.asList(SHARPNESS, "minecraft:knockback");
  private static final List<String> SHIPPED_ENCHANTMENTS =
      Arrays.asList(
          "minecraft:protection",
          "minecraft:fire_protection",
          "minecraft:feather_falling",
          "minecraft:blast_protection",
          "minecraft:projectile_protection",
          "minecraft:respiration",
          "minecraft:aqua_affinity",
          "minecraft:thorns",
          "minecraft:depth_strider",
          "minecraft:frost_walker",
          "minecraft:binding_curse",
          "minecraft:sharpness",
          "minecraft:smite",
          "minecraft:bane_of_arthropods",
          "minecraft:knockback",
          "minecraft:fire_aspect",
          "minecraft:looting",
          "minecraft:sweeping",
          "minecraft:efficiency",
          "minecraft:silk_touch",
          "minecraft:unbreaking",
          "minecraft:fortune",
          "minecraft:power",
          "minecraft:punch",
          "minecraft:flame",
          "minecraft:infinity",
          "minecraft:luck_of_the_sea",
          "minecraft:lure",
          "minecraft:mending",
          "minecraft:vanishing_curse");

  @TempDir Path configDir;

  @Test
  void enabledDefaultsToTrue() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    assertTrue(registry.get(SHARPNESS).enabled());
  }

  @Test
  void countDefaultsToOne() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    FakeStack cactus = FakeStack.of("minecraft:cactus", 1);
    assertTrue(registry.pay(SHARPNESS, 1, cactus, lapis(1), new FakePayer(false, 0)));
    assertEquals(0, cactus.count());
  }

  @Test
  void xpLevelsDefaultToZero() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    FakePayer payer = new FakePayer(false, 0);
    assertTrue(registry.pay(SHARPNESS, 1, FakeStack.of("minecraft:cactus", 1), lapis(1), payer));
    assertEquals(0, payer.experienceLevel());
  }

  @Test
  void itemAndItemsAndTagAreExclusive() {
    String both =
        "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\", \"tag\": \"gemLapis\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, both));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "Exactly one");
  }

  @Test
  void optionNeedsItemItemsOrTag() {
    String none = "{\"levels\": {\"1\": [{\"item_cost\": {\"count\": 2}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, none));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "Exactly one");
  }

  @Test
  void levelWithNoOptionsIsInvalid() {
    String empty = "{\"levels\": {\"1\": []}}";
    CostRegistry registry = load(defaults(SHARPNESS, empty));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "level 1");
  }

  @Test
  void invalidJsonIsSkippedAndNamed() {
    CostRegistry registry = load(defaults(SHARPNESS, "{\"levels\": "));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "not valid JSON");
  }

  @Test
  void componentsAreReportedAsAProblem() {
    String components =
        "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\", "
            + "\"components\": {}}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, components));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "components");
  }

  @Test
  void itemWithoutMetaMeansMetaZero() {
    String dye = "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:dye\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, dye));
    assertFalse(
        registry.pay(
            SHARPNESS, 1, FakeStack.of("minecraft:dye", 4, 1), lapis(1), new FakePayer(false, 0)));
    assertTrue(
        registry.pay(
            SHARPNESS, 1, FakeStack.of("minecraft:dye", 0, 1), lapis(1), new FakePayer(false, 0)));
  }

  @Test
  void itemWithMetaMatchesOnlyThatMeta() {
    String dye = "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:dye:4\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, dye));
    assertTrue(
        registry.pay(
            SHARPNESS, 1, FakeStack.of("minecraft:dye", 4, 1), lapis(1), new FakePayer(false, 0)));
    assertFalse(
        registry.pay(
            SHARPNESS, 1, FakeStack.of("minecraft:dye", 0, 1), lapis(1), new FakePayer(false, 0)));
  }

  @Test
  void tagResolvesThroughOreDictionary() {
    String tag = "{\"levels\": {\"1\": [{\"item_cost\": {\"tag\": \"gemLapis\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, tag));
    FakeStack lapis = FakeStack.ore("gemLapis", 1);
    assertTrue(registry.pay(SHARPNESS, 1, lapis, lapis(1), new FakePayer(false, 0)));
    assertEquals(0, lapis.count());
  }

  @Test
  void unknownItemIsAProblem() {
    String unknown = "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:nope\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, unknown));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "minecraft:nope");
  }

  @Test
  void unknownOreNameIsAProblem() {
    String unknown = "{\"levels\": {\"1\": [{\"item_cost\": {\"tag\": \"gemNope\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, unknown));
    assertFalse(registry.isRegistered(SHARPNESS));
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "gemNope");
  }

  @Test
  void disabledEnchantmentIsNotEnabled() {
    String disabled =
        "{\"enabled\": false, \"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, disabled));
    assertFalse(registry.get(SHARPNESS).enabled());
  }

  @Test
  void entryIsShownWhenEnabled() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    assertTrue(registry.isShown(SHARPNESS));
  }

  @Test
  void entryIsHiddenWhenDisabled() {
    CostRegistry registry = load(defaults(SHARPNESS, DISABLED_CACTUS));
    assertFalse(registry.isShown(SHARPNESS));
  }

  @Test
  void entryIsShownWhenMissing() {
    CostRegistry registry =
        CostRegistry.load(
            Collections.<String, String>emptyMap(), configDir, FakeItems.known(), ENCHANTMENTS);
    assertTrue(registry.isShown(SHARPNESS));
  }

  @Test
  void specialEntriesFollowTheSameRule() {
    Map<String, String> defaults = new HashMap<>();
    defaults.put("immersiveenchanting/transmute", DISABLED_CACTUS);
    defaults.put("immersiveenchanting/replicate", CACTUS_ONCE);
    CostRegistry registry = load(defaults);
    assertFalse(registry.isShown(CostRegistry.TRANSMUTE));
    assertTrue(registry.isShown(CostRegistry.REPLICATE));
    CostRegistry empty =
        CostRegistry.load(
            Collections.<String, String>emptyMap(), configDir, FakeItems.known(), ENCHANTMENTS);
    assertTrue(empty.isShown(CostRegistry.TRANSMUTE));
    assertTrue(empty.isShown(CostRegistry.REPLICATE));
  }

  @Test
  void enabledEnchantmentIsNotListedAsDisabled() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    assertEquals(
        Collections.singletonList("minecraft:knockback"),
        registry.disabledEnchantments(ENCHANTMENTS));
  }

  @Test
  void switchedOffEnchantmentIsDisabled() {
    String disabled =
        "{\"enabled\": false, \"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";
    CostRegistry registry = load(defaults(SHARPNESS, disabled));
    assertEquals(
        Arrays.asList("minecraft:knockback", SHARPNESS),
        registry.disabledEnchantments(ENCHANTMENTS));
  }

  @Test
  void unregisteredEnchantmentWithoutCostFileIsNotListed() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    assertEquals(
        Collections.<String>emptyList(),
        registry.disabledEnchantments(Collections.singletonList(SHARPNESS)));
  }

  @Test
  void randomEnabledEnchantmentIsNeverDisabled() {
    Map<String, String> defaults = defaults(SHARPNESS, CACTUS_ONCE);
    defaults.put("minecraft/knockback", DISABLED_CACTUS);
    CostRegistry registry = load(defaults);
    Random random = new Random(7);
    for (int i = 0; i < 100; i++) {
      assertEquals(SHARPNESS, registry.randomEnabledEnchantment(random));
    }
  }

  @Test
  void randomEnabledEnchantmentIsNullWhenNothingIsEnabled() {
    Map<String, String> defaults = defaults(SHARPNESS, DISABLED_CACTUS);
    defaults.put("minecraft/knockback", DISABLED_CACTUS);
    assertNull(load(defaults).randomEnabledEnchantment(new Random(7)));
  }

  @Test
  void randomEnabledEnchantmentUsesTheInjectedRandom() {
    Map<String, String> defaults = defaults(SHARPNESS, CACTUS_ONCE);
    defaults.put("minecraft/knockback", CACTUS_ONCE);
    CostRegistry registry = load(defaults);
    assertEquals("minecraft:knockback", registry.randomEnabledEnchantment(fixed(0)));
    assertEquals(SHARPNESS, registry.randomEnabledEnchantment(fixed(1)));
  }

  /** A source of random numbers that always returns the same index. */
  private static Random fixed(int index) {
    return new Random() {
      @Override
      public int nextInt(int bound) {
        return index;
      }
    };
  }

  @Test
  void overrideReplacesWholeDefault() throws IOException {
    Map<String, String> defaults = defaults(SHARPNESS, twoLevels());
    writeOverride("minecraft/sharpness.json", CACTUS_ONCE);
    CostRegistry registry = load(defaults);
    assertEquals(1, registry.get(SHARPNESS).levelCosts().maxLevel());
  }

  @Test
  void deletingOverrideRestoresDefault() throws IOException {
    Map<String, String> defaults = defaults(SHARPNESS, twoLevels());
    Path override = writeOverride("minecraft/sharpness.json", CACTUS_ONCE);
    assertEquals(1, load(defaults).get(SHARPNESS).levelCosts().maxLevel());
    Files.delete(override);
    assertEquals(2, load(defaults).get(SHARPNESS).levelCosts().maxLevel());
  }

  @Test
  void invalidOverrideIsSkippedAndDefaultStays() throws IOException {
    Map<String, String> defaults = defaults(SHARPNESS, twoLevels());
    writeOverride("minecraft/sharpness.json", "{\"levels\": ");
    CostRegistry registry = load(defaults);
    assertEquals(2, registry.get(SHARPNESS).levelCosts().maxLevel());
    assertProblemMentions(registry, "enchantment_costs/minecraft/sharpness.json", "not valid JSON");
  }

  @Test
  void overrideForModdedEnchantmentIsLoaded() throws IOException {
    writeOverride("modded/thing.json", CACTUS_ONCE);
    CostRegistry registry =
        CostRegistry.load(
            Collections.<String, String>emptyMap(),
            configDir,
            FakeItems.known(),
            Collections.singletonList("modded:thing"));
    assertTrue(registry.isRegistered("modded:thing"));
  }

  @Test
  void fileForUnregisteredEnchantmentIsNotRecognised() throws IOException {
    writeOverride("minecraft/nope.json", CACTUS_ONCE);
    CostRegistry registry = load(Collections.<String, String>emptyMap());
    assertFalse(registry.isRegistered("minecraft:nope"));
    assertProblemMentions(registry, "enchantment_costs/minecraft/nope.json", "not recognised");
  }

  @Test
  void enchantmentWithoutCostFileIsReported() {
    CostRegistry registry = load(defaults(SHARPNESS, CACTUS_ONCE));
    assertProblemMentions(registry, "enchantment_costs/minecraft/knockback.json", "missing");
  }

  @Test
  void missingSpecialFilesAreReportedWithUpstreamWording() {
    CostRegistry registry =
        CostRegistry.load(
            Collections.<String, String>emptyMap(), configDir, FakeItems.known(), ENCHANTMENTS);
    assertProblemMentions(
        registry,
        "enchantment_costs/immersiveenchanting/enchanting_fuels.json is missing",
        "enchanting_fuels");
    assertProblemMentions(
        registry, "enchantment_costs/immersiveenchanting/replicate.json is missing", "replicate");
    assertProblemMentions(
        registry, "enchantment_costs/immersiveenchanting/transmute.json is missing", "transmute");
  }

  @Test
  void specialFilesAreLoadedAsCostEntries() {
    Map<String, String> defaults = new HashMap<>();
    defaults.put("immersiveenchanting/enchanting_fuels", fuels());
    defaults.put("immersiveenchanting/replicate", CACTUS_ONCE);
    defaults.put("immersiveenchanting/transmute", CACTUS_ONCE);
    CostRegistry registry = load(defaults);
    assertTrue(registry.isRegistered(CostRegistry.ENCHANTING_FUELS));
    assertTrue(registry.isRegistered(CostRegistry.REPLICATE));
    assertTrue(registry.isRegistered(CostRegistry.TRANSMUTE));
  }

  @Test
  void shippedDefaultsParseWithoutProblems() throws IOException {
    CostRegistry registry =
        CostRegistry.load(
            CostDefaults.read(), configDir, FakeItems.anything(), SHIPPED_ENCHANTMENTS);
    assertTrue(registry.problems().isEmpty(), registry.problems().toString());
    assertEquals(33, CostDefaults.read().size());
  }

  // Helpers.

  /** Loads with the fuel, replicate and transmute files present unless the test sets them. */
  private CostRegistry load(Map<String, String> defaults) {
    Map<String, String> all = new HashMap<>(defaults);
    all.putIfAbsent("immersiveenchanting/enchanting_fuels", fuels());
    all.putIfAbsent("immersiveenchanting/replicate", CACTUS_ONCE);
    all.putIfAbsent("immersiveenchanting/transmute", CACTUS_ONCE);
    return CostRegistry.load(all, configDir, FakeItems.known(), ENCHANTMENTS);
  }

  private Path writeOverride(String path, String text) throws IOException {
    Path file = configDir.resolve(path);
    Files.createDirectories(file.getParent());
    Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    return file;
  }

  private static Map<String, String> defaults(String id, String text) {
    Map<String, String> map = new HashMap<>();
    map.put(id.replace(':', '/'), text);
    return map;
  }

  private static String twoLevels() {
    return "{\"levels\": {"
        + "\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}],"
        + "\"2\": [{\"item_cost\": {\"item\": \"minecraft:diamond\"}}]}}";
  }

  private static String fuels() {
    return "{\"levels\": {\"1\": [{\"item_cost\": {\"tag\": \"gemLapis\", \"count\": 1}}]}}";
  }

  private static FakeStack lapis(int count) {
    return FakeStack.ore("gemLapis", count);
  }

  private static void assertProblemMentions(CostRegistry registry, String file, String text) {
    for (String problem : registry.problems()) {
      if (problem.contains(file) && problem.contains(text)) {
        return;
      }
    }
    throw new AssertionError(
        "no problem naming " + file + " and " + text + ": " + registry.problems());
  }
}
