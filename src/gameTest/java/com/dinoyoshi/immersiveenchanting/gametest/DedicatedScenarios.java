package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostHolder;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/**
 * Scenarios for a dedicated server. The client is the only game process here, so every check reads
 * what the server sent it: the client registry and settings, the open table, the synced inventory
 * and experience, the table's tile entity and the dropped items.
 */
final class DedicatedScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String LOOTING = "minecraft:looting";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String REPLICATE = "immersiveenchanting:replicate";
  private static final String TRANSMUTE = "immersiveenchanting:transmute";
  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String SHARPNESS_BOOK = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final String SHARPNESS_TWO = "{ench:[{id:16s,lvl:2s}]}";
  private static final double DROP_REACH = 3.0;
  private static final List<String> SHIPPED_DISABLED =
      Arrays.asList("minecraft:binding_curse", "minecraft:mending", "minecraft:vanishing_curse");
  private static final String ENABLED_LINE = "The following enchantments are enabled: ";
  private static final String DISABLED_LINE =
      "The following enchantments are disabled OR do not have an enchantment cost file: ";
  private static final String NO_PERMISSION = "commands.generic.permission";
  private static final String GENERATED_LINE = "Success! The generated folder path is ";
  private static final String NO_TARGET = "immersiveenchanting.command.no_target";
  private static final int GIVE_COUNT = 5;
  private static final long LOOT_SEED = 7L;
  private static final String VANILLA_ID = "minecraft:enchanted_book";
  private static final String VANILLA_BOOK =
      "minecraft:enchanted_book=minecraft:sharpness@2+minecraft:looting@1";
  private static final String RIGGED_VANILLA_BOOK =
      "minecraft:enchanted_book=minecraft:sharpness@2+minecraft:looting@1+minecraft:unbreaking@3";
  private static final String ANCIENT_SHARPNESS = ANCIENT_BOOK + "=minecraft:sharpness";
  private static final String ANCIENT_LOOTING = ANCIENT_BOOK + "=minecraft:looting";
  private static final String ANCIENT_UNBREAKING = ANCIENT_BOOK + "=minecraft:unbreaking";
  private static final int DRAIN_TICKS = 150;
  private static final int LEVEL_UP_TICKS = 200;
  private static final int FLAT_SAMPLES = 4000;
  private static final long FLAT_SEED = 1L;
  private static final int SURVIVE_SEARCH = 200;
  private static final int SURVIVE_FIRINGS = 3;
  private static final double FLAT_CHANCE = 0.1;
  private static final double THEMED_CHANCE = 0.25;
  private static final String FLAT = "flat";
  private static final String THEMED = "themed";
  private static final String DESERT_PYRAMID = "minecraft:chests/desert_pyramid";
  private static final String END_CITY_TREASURE = "minecraft:chests/end_city_treasure";
  private static final String STRONGHOLD_LIBRARY = "minecraft:chests/stronghold_library";
  private static final List<String> FLAT_TABLES =
      Arrays.asList(
          "minecraft:chests/abandoned_mineshaft",
          DESERT_PYRAMID,
          END_CITY_TREASURE,
          "minecraft:chests/igloo_chest",
          "minecraft:chests/jungle_temple",
          "minecraft:chests/nether_bridge",
          LootRig.DUNGEON,
          "minecraft:chests/stronghold_corridor",
          STRONGHOLD_LIBRARY,
          "minecraft:chests/woodland_mansion");

  /** The themed lists, after the 1.12.2 filter. The end city and stronghold library have none. */
  private static final Map<String, List<String>> THEMED_LISTS = themedLists();

  private static final List<String> NO_INJECTION_TABLES =
      Arrays.asList("minecraft:chests/stronghold_crossing", "minecraft:chests/village_blacksmith");

  private DedicatedScenarios() {}

  static List<Scenario> all() {
    // The lists scenario runs first: the server kicks a non-op who chats too fast, so it must start
    // before the other scenarios have sent their many commands.
    return Arrays.asList(
        new Scenario("dedicated-enchantment-lists", DedicatedScenarios::enchantmentLists),
        new Scenario("dedicated-generate-stubs", DedicatedScenarios::generateStubs),
        new Scenario("dedicated-give-random-book", DedicatedScenarios::giveRandomBook),
        new Scenario("dedicated-costs-synced", DedicatedScenarios::costsSynced),
        new Scenario("dedicated-enchant-pays-override", DedicatedScenarios::enchantPaysOverride),
        new Scenario("dedicated-table-sync-to-others", DedicatedScenarios::tableSyncToOthers),
        new Scenario(
            "dedicated-remove-replicate-transmute", DedicatedScenarios::removeReplicateTransmute),
        new Scenario("dedicated-loot-replace-and-remove", DedicatedScenarios::lootReplaceAndRemove),
        new Scenario("dedicated-loot-keep", DedicatedScenarios::lootKeep),
        new Scenario("dedicated-flat-layer-rates", DedicatedScenarios::flatLayerRates),
        new Scenario(
            "dedicated-flat-layer-excludes-disabled",
            DedicatedScenarios::flatLayerExcludesDisabled),
        new Scenario(
            "dedicated-flat-layer-outside-tables", DedicatedScenarios::flatLayerOutsideTables),
        new Scenario(
            "dedicated-themed-layer-picks-and-rates", DedicatedScenarios::themedLayerPicksAndRates),
        new Scenario(
            "dedicated-desert-pyramid-combined-chance",
            DedicatedScenarios::desertPyramidCombinedChance),
        new Scenario(
            "dedicated-desert-pyramid-chest-opens", DedicatedScenarios::desertPyramidChestOpens),
        new Scenario(
            "dedicated-injected-books-survive-replace-and-remove",
            DedicatedScenarios::injectedBooksSurviveReplaceAndRemove),
        new Scenario(
            "dedicated-librarian-enchanted-book-trades",
            DedicatedScenarios::librarianEnchantedBookTrades),
        new Scenario("dedicated-sme-enchantments-registered", DedicatedScenarios::smeRegistered),
        new Scenario("dedicated-mod-icons-synced", DedicatedScenarios::modIconsSynced));
  }

  /**
   * The dedicated server's mod icon file decides the icons players see. The override is in the
   * server's config only, so the joining client draws the Enchanted Book on So Many Enchantments.
   */
  private static String modIconsSynced(Harness h) throws Exception {
    BlockPos table = referenceSetUp(h, 1720);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      ModFilterScenarios.holdTab(h, true);
      ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
      h.awaitTicks(10);
      String icon = ModIconScenarios.iconOf(h, "immersiveenchanting:mod_filter/somanyenchantments");
      h.check(
          "minecraft:enchanted_book".equals(icon),
          "the joining client draws " + icon + " for So Many Enchantments");
    } finally {
      ModFilterScenarios.cleanUp(h);
    }
    return "the server's mod icon file shows an Enchanted Book on the joining client";
  }

  /**
   * So Many Enchantments is loaded on both sides: the client's registry has its enchantments, and
   * the server lists one as disabled, since it has no cost file.
   */
  private static String smeRegistered(Harness h) throws Exception {
    List<String> registered = h.onClient(EnchantmentUtil::registeredIds);
    long clientCount =
        registered.stream().filter(id -> id.startsWith(Scenarios.SME_PREFIX)).count();
    h.check(clientCount > 0, "the client registry has no " + Scenarios.SME_PREFIX + " enchantment");

    h.onClient(
        () -> {
          ChatRecorder.clear();
          return null;
        });
    h.runServerCommand("immersiveenchanting disabledEnchantments");
    h.awaitUntil(
        "the server to list a " + Scenarios.SME_PREFIX + " enchantment",
        false,
        () ->
            ChatRecorder.texts().stream()
                .anyMatch(t -> t.startsWith(DISABLED_LINE) && t.contains(Scenarios.SME_PREFIX)),
        200);
    return clientCount + " " + Scenarios.SME_PREFIX + " enchantments are on both sides";
  }

  /**
   * One injection layer's rate and books per firing over seeded rolls of the layer alone. Each
   * firing's count must be in the layer's range, and every count in the range must come up.
   */
  private static String checkLayer(
      Harness h, String layer, String table, Sample sample, LayerSpec spec) {
    int firings = 0;
    double sum = 0;
    for (int books = spec.minBooks; books <= spec.maxBooks; books++) {
      int rolls = sample.rolls(books);
      firings += rolls;
      sum += (double) books * rolls;
      h.check(
          rolls > 0,
          table + " " + layer + " never gave " + books + " books: " + sample.rollsByBooks);
    }
    h.check(
        sample.rolls(0) + firings == FLAT_SAMPLES,
        table
            + " "
            + layer
            + " gave a count outside "
            + spec.minBooks
            + "-"
            + spec.maxBooks
            + ": "
            + sample.rollsByBooks);
    double rate = (double) firings / FLAT_SAMPLES;
    double rateTolerance = 4 * Math.sqrt(spec.chance * (1 - spec.chance) / FLAT_SAMPLES);
    h.check(
        Math.abs(rate - spec.chance) <= rateTolerance,
        table + " " + layer + " fired on " + rate + " of rolls, not " + spec.chance);
    int range = spec.maxBooks - spec.minBooks + 1;
    double mean = sum / firings;
    double expectedMean = (spec.minBooks + spec.maxBooks) / 2.0;
    double deviation = Math.sqrt((range * range - 1) / 12.0);
    double meanTolerance = 4 * deviation / Math.sqrt(firings);
    h.check(
        Math.abs(mean - expectedMean) <= meanTolerance,
        table + " " + layer + " gave " + mean + " books a firing, not " + expectedMean);
    String line =
        String.format(
            Locale.ROOT,
            "%s %s rate %.4f (chance %.2f), books a firing %.3f",
            table.replace("minecraft:chests/", ""),
            layer,
            rate,
            spec.chance,
            mean);
    Report.note(line);
    return line;
  }

  /** The flat layer's rate and count per table, over seeded rolls of the layer alone. */
  private static String flatLayerRates(Harness h) throws Exception {
    List<String> observed = new ArrayList<>();
    for (String table : FLAT_TABLES) {
      Sample sample = sample(h, table, FLAT_SAMPLES, FLAT_SEED, FLAT);
      observed.add(checkLayer(h, FLAT, table, sample, flatSpec(table)));
    }
    return "flat layer over " + FLAT_SAMPLES + " rolls a table, observed: " + observed;
  }

  /**
   * Every themed pick lies in its table's list, and no disabled enchantment is ever picked. The end
   * city and stronghold library draw from any Enabled enchantment. The rates and counts match the
   * upstream measurements.
   */
  private static String themedLayerPicksAndRates(Harness h) throws Exception {
    Set<String> disabled = disabledEnchantments(h);
    List<String> enabled = h.onClient(() -> CostRegistry.client().enabledEnchantments());
    List<String> observed = new ArrayList<>();
    for (String table : FLAT_TABLES) {
      Sample sample = sample(h, table, FLAT_SAMPLES, FLAT_SEED, THEMED);
      List<String> allowed = THEMED_LISTS.get(table);
      for (String id : sample.enchantments.keySet()) {
        h.check(
            allowed == null ? enabled.contains(id) : allowed.contains(id),
            table + " themed layer gave " + id + ", which is outside its list");
        h.check(!disabled.contains(id), table + " themed layer gave disabled " + id);
      }
      observed.add(checkLayer(h, THEMED, table, sample, themedSpec(table)));
    }
    return "themed layer over "
        + FLAT_SAMPLES
        + " rolls a table, every pick in its list, observed: "
        + observed;
  }

  /** A disabled enchantment never appears in the flat layer, and every enabled one does. */
  private static String flatLayerExcludesDisabled(Harness h) throws Exception {
    Set<String> disabled = disabledEnchantments(h);
    List<String> enabled = h.onClient(() -> CostRegistry.client().enabledEnchantments());
    Set<String> drawn = new TreeSet<>();
    for (String table : FLAT_TABLES) {
      drawn.addAll(sample(h, table, FLAT_SAMPLES, FLAT_SEED, FLAT).enchantments.keySet());
    }
    for (String id : disabled) {
      h.check(!drawn.contains(id), "the flat layer gave disabled " + id);
    }
    for (String id : enabled) {
      h.check(drawn.contains(id), "the flat layer never gave enabled " + id);
    }
    return "none of the "
        + disabled.size()
        + " disabled enchantments appeared, and all "
        + enabled.size()
        + " enabled ones did, over the ten tables";
  }

  private static Set<String> disabledEnchantments(Harness h) throws Exception {
    Set<String> disabled =
        new TreeSet<>(
            h.onClient(
                () -> CostRegistry.client().disabledEnchantments(EnchantmentUtil.registeredIds())));
    h.check(
        disabled.containsAll(SHIPPED_DISABLED),
        "the client does not list " + SHIPPED_DISABLED + " as disabled: " + disabled);
    return disabled;
  }

  /**
   * A desert pyramid chest gives at least one injected book on 1 - 0.9 x 0.75 = 32.5% of rolls: the
   * flat layer and the themed layer each roll their own chance. Checked over the whole table in
   * remove mode, so nothing but injected books is counted.
   */
  private static String desertPyramidCombinedChance(Harness h) throws Exception {
    Sample sample;
    setLootMode(h, "REMOVE");
    try {
      sample = sample(h, DESERT_PYRAMID, FLAT_SAMPLES, FLAT_SEED);
    } finally {
      setLootMode(h, "REPLACE");
    }
    int firings = sample.atLeast(1);
    double expected = 1 - (1 - FLAT_CHANCE) * (1 - THEMED_CHANCE);
    double rate = (double) firings / FLAT_SAMPLES;
    double tolerance = 4 * Math.sqrt(expected * (1 - expected) / FLAT_SAMPLES);
    h.check(
        Math.abs(rate - expected) <= tolerance,
        "desert pyramid gave an injected book on " + rate + " of rolls, not " + expected);
    String line =
        String.format(
            Locale.ROOT,
            "desert pyramid at least one injected book on %.4f of %d rolls (expected %.4f)",
            rate,
            FLAT_SAMPLES,
            expected);
    Report.note(line);
    return line;
  }

  /**
   * A desert pyramid chest opened on the server holds the same stacks as a roll of the table with
   * its seed, which include its own loot and no vanilla enchanted book. The seed is the first one
   * in the search whose roll gives an Ancient Book, so the injected book is part of the check.
   */
  private static String desertPyramidChestOpens(Harness h) throws Exception {
    BlockPos pyramidChest = new BlockPos(1906, 4, 0);
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    setLootMode(h, "REPLACE");
    long seed = LOOT_SEED;
    List<String> rolled = new ArrayList<>();
    for (int i = 0; i < SURVIVE_SEARCH; i++) {
      seed = LootCommand.sampleSeed(FLAT_SEED, i);
      rolled = roll(h, DESERT_PYRAMID, seed);
      if (!ancientBooks(rolled).isEmpty()) {
        break;
      }
    }
    h.check(
        !ancientBooks(rolled).isEmpty(),
        DESERT_PYRAMID + " gave no Ancient Book in " + SURVIVE_SEARCH + " rolls");
    List<String> opened = chest(h, pyramidChest, DESERT_PYRAMID, seed);
    List<String> others = new ArrayList<>(opened);
    others.removeAll(ancientBooks(opened));
    h.check(!others.isEmpty(), "the desert pyramid chest has none of its own loot: " + opened);
    h.check(
        sorted(opened).equals(sorted(rolled)),
        "the desert pyramid chest at seed " + seed + " holds " + opened + ", not " + rolled);
    for (String token : opened) {
      h.check(
          !token.startsWith(VANILLA_ID), "the desert pyramid chest has a vanilla book: " + opened);
    }
    return "a desert pyramid chest at seed "
        + seed
        + " holds the table's loot, "
        + ancientBooks(opened).size()
        + " Ancient Book(s) among "
        + opened.size()
        + " stacks, and no vanilla enchanted book";
  }

  private static List<String> sorted(List<String> tokens) {
    List<String> copy = new ArrayList<>(tokens);
    Collections.sort(copy);
    return copy;
  }

  /** Stronghold crossing and village blacksmith get no injected books, so none are generated. */
  private static String flatLayerOutsideTables(Harness h) throws Exception {
    setLootMode(h, "REMOVE");
    try {
      for (String table : NO_INJECTION_TABLES) {
        Sample sample = sample(h, table, FLAT_SAMPLES, FLAT_SEED);
        h.check(
            sample.rolls(0) == FLAT_SAMPLES, table + " gave Ancient Books: " + sample.rollsByBooks);
      }
    } finally {
      setLootMode(h, "REPLACE");
    }
    return "stronghold crossing and village blacksmith gave no Ancient Books over "
        + FLAT_SAMPLES
        + " rolls each";
  }

  /**
   * Injected books of either layer are not touched by replace or remove: each book of a roll in
   * remove mode is still there when the same roll runs in replace mode, and in remove mode again.
   */
  private static String injectedBooksSurviveReplaceAndRemove(Harness h) throws Exception {
    for (String table : Arrays.asList(DESERT_PYRAMID, STRONGHOLD_LIBRARY)) {
      List<Long> seeds = new ArrayList<>();
      List<List<String>> injected = new ArrayList<>();
      setLootMode(h, "REMOVE");
      try {
        for (int i = 0; i < SURVIVE_SEARCH && seeds.size() < SURVIVE_FIRINGS; i++) {
          long seed = LootCommand.sampleSeed(FLAT_SEED, i);
          List<String> books = ancientBooks(roll(h, table, seed));
          if (!books.isEmpty()) {
            seeds.add(seed);
            injected.add(books);
          }
        }
        h.check(
            seeds.size() == SURVIVE_FIRINGS,
            table + " injected only " + seeds.size() + " books in " + SURVIVE_SEARCH + " rolls");
        for (int i = 0; i < seeds.size(); i++) {
          expectKept(
              h, table, "remove", injected.get(i), ancientBooks(roll(h, table, seeds.get(i))));
        }
      } finally {
        setLootMode(h, "REPLACE");
      }
      for (int i = 0; i < seeds.size(); i++) {
        expectKept(
            h, table, "replace", injected.get(i), ancientBooks(roll(h, table, seeds.get(i))));
      }
    }
    return "every injected book of "
        + SURVIVE_FIRINGS
        + " rolls per table survived replace and remove mode";
  }

  private static void expectKept(
      Harness h, String table, String mode, List<String> injected, List<String> after) {
    for (String token : new LinkedHashSet<>(injected)) {
      h.check(
          Collections.frequency(after, token) >= Collections.frequency(injected, token),
          table + " lost " + token + " in " + mode + " mode: " + after);
    }
  }

  private static List<String> ancientBooks(List<String> tokens) {
    List<String> books = new ArrayList<>();
    for (String token : tokens) {
      if (token.startsWith(ANCIENT_BOOK)) {
        books.add(token);
      }
    }
    return books;
  }

  private static Map<String, List<String>> themedLists() {
    Map<String, List<String>> lists = new TreeMap<>();
    lists.put(
        "minecraft:chests/abandoned_mineshaft",
        Arrays.asList(
            "minecraft:bane_of_arthropods",
            "minecraft:blast_protection",
            "minecraft:knockback",
            "minecraft:looting",
            "minecraft:projectile_protection",
            "minecraft:protection",
            "minecraft:sharpness",
            "minecraft:silk_touch",
            "minecraft:smite",
            "minecraft:sweeping",
            "minecraft:unbreaking"));
    lists.put(
        DESERT_PYRAMID,
        Arrays.asList(
            "minecraft:efficiency",
            "minecraft:fortune",
            "minecraft:silk_touch",
            "minecraft:unbreaking"));
    lists.put("minecraft:chests/igloo_chest", Arrays.asList("minecraft:frost_walker"));
    lists.put(
        "minecraft:chests/jungle_temple",
        Arrays.asList(
            "minecraft:efficiency",
            "minecraft:fortune",
            "minecraft:silk_touch",
            "minecraft:unbreaking"));
    lists.put(
        "minecraft:chests/nether_bridge",
        Arrays.asList(
            "minecraft:bane_of_arthropods",
            "minecraft:fire_aspect",
            "minecraft:fire_protection",
            "minecraft:flame",
            "minecraft:knockback",
            "minecraft:looting",
            "minecraft:sharpness",
            "minecraft:smite",
            "minecraft:sweeping"));
    lists.put(
        LootRig.DUNGEON,
        Arrays.asList(
            "minecraft:bane_of_arthropods",
            "minecraft:blast_protection",
            "minecraft:knockback",
            "minecraft:looting",
            "minecraft:projectile_protection",
            "minecraft:protection",
            "minecraft:sharpness",
            "minecraft:smite",
            "minecraft:sweeping",
            "minecraft:thorns"));
    lists.put(
        "minecraft:chests/stronghold_corridor",
        Arrays.asList(
            "minecraft:blast_protection",
            "minecraft:projectile_protection",
            "minecraft:protection",
            "minecraft:thorns"));
    lists.put(
        "minecraft:chests/woodland_mansion",
        Arrays.asList("minecraft:infinity", "minecraft:power", "minecraft:punch"));
    return lists;
  }

  private static LayerSpec flatSpec(String table) {
    return new LayerSpec(flatChance(table), 1, 2);
  }

  private static LayerSpec themedSpec(String table) {
    if (END_CITY_TREASURE.equals(table)) {
      return new LayerSpec(THEMED_CHANCE, 1, 2);
    } else if (STRONGHOLD_LIBRARY.equals(table)) {
      return new LayerSpec(THEMED_CHANCE, 1, 3);
    }
    return new LayerSpec(THEMED_CHANCE, 1, 1);
  }

  private static double flatChance(String table) {
    return END_CITY_TREASURE.equals(table) || STRONGHOLD_LIBRARY.equals(table) ? 0.5 : 0.1;
  }

  /** The chance and the range of books of one layer. */
  private static final class LayerSpec {

    private final double chance;
    private final int minBooks;
    private final int maxBooks;

    LayerSpec(double chance, int minBooks, int maxBooks) {
      this.chance = chance;
      this.minBooks = minBooks;
      this.maxBooks = maxBooks;
    }
  }

  /** The reply to one sample command: rolls by Ancient Book count, and the books' enchantments. */
  static final class Sample {

    private final Map<Integer, Integer> rollsByBooks = new TreeMap<>();
    private final Map<String, Integer> enchantments = new TreeMap<>();

    /** The rolls that gave the given number of Ancient Books. */
    int rolls(int books) {
      return rollsByBooks.getOrDefault(books, 0);
    }

    /** The rolls that gave at least the given number of Ancient Books. */
    int atLeast(int books) {
      int total = 0;
      for (Map.Entry<Integer, Integer> entry : rollsByBooks.entrySet()) {
        if (entry.getKey() >= books) {
          total += entry.getValue();
        }
      }
      return total;
    }
  }

  static Sample sample(Harness h, String table, int count, long seed) throws Exception {
    return sample(h, table, count, seed, "");
  }

  /** Samples the whole table, or only the named injection layer when one is given. */
  private static Sample sample(Harness h, String table, int count, long seed, String layer)
      throws Exception {
    String suffix = layer.isEmpty() ? "" : " " + layer;
    List<String> tokens =
        reply(
            h,
            String.format(Locale.ROOT, "ietestloot sample %s %d %d%s", table, count, seed, suffix),
            LootCommand.SAMPLE_REPLY);
    Sample sample = new Sample();
    for (String token : tokens) {
      if (token.startsWith("generations=")) {
        continue;
      } else if (token.startsWith("ancient=")) {
        for (String pair : token.substring("ancient=".length()).split(",")) {
          String[] parts = pair.split(":");
          sample.rollsByBooks.put(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
      } else {
        int equals = token.lastIndexOf('=');
        sample.enchantments.put(
            token.substring(0, equals), Integer.parseInt(token.substring(equals + 1)));
      }
    }
    return sample;
  }

  /**
   * With the option on, forty new librarians and their level-ups offer no enchanted book. With it
   * off, enchanted book offers come back. A book already on a villager stays after the option is
   * on. The check runs in keep mode, which the option does not depend on.
   */
  private static String librarianEnchantedBookTrades(Harness h) throws Exception {
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    int withVanillaBook;
    setLootMode(h, "KEEP");
    try {
      setTradeOption(h, true);
      List<String> fresh = spawnedOffers(h, 40);
      expectBookCount(h, "40 new librarians with the option on", fresh, 0);
      List<String> leveled = levelUp(h, fresh, "the option on");
      expectBookCount(h, "40 librarians after level-up with the option on", leveled, 0);

      setTradeOption(h, false);
      List<String> vanilla = spawnedOffers(h, 40);
      withVanillaBook = bookHolders(vanilla);
      h.check(
          withVanillaBook >= 10 && withVanillaBook <= 30,
          "the option off gave "
              + withVanillaBook
              + " of 40 librarians an enchanted book, not 10 to 30");

      setTradeOption(h, false);
      reply(h, "ietesttrade spawn 1", TradeCommand.SPAWN_REPLY);
      reply(h, "ietesttrade givebook", TradeCommand.SPAWN_REPLY);
      List<String> given = tokens(h, "ietesttrade report");
      h.check(bookHolders(given) == 1, "the given book is not offered: " + given);
      setTradeOption(h, true);
      List<String> kept = levelUp(h, given, "a kept book");
      h.check(bookHolders(kept) == 1, "the librarian with a book lost it: " + kept);
    } finally {
      reply(h, "ietesttrade clear", TradeCommand.SPAWN_REPLY);
      setTradeOption(h, true);
      setLootMode(h, "REPLACE");
    }
    return "no enchanted book in 40 new librarians or after level-up, "
        + withVanillaBook
        + " of 40 get one with the option off, and a book already held is kept";
  }

  private static void setTradeOption(Harness h, boolean on) throws Exception {
    reply(h, "ietesttrade option " + on, TradeCommand.OPTION_REPLY);
  }

  /** Spawns the librarians and returns one offers:books token for each. */
  private static List<String> spawnedOffers(Harness h, int count) throws Exception {
    reply(h, "ietesttrade spawn " + count, TradeCommand.SPAWN_REPLY);
    return tokens(h, "ietesttrade report");
  }

  /**
   * Trades with each villager until each has levelled up, then returns the offers after the wait.
   */
  private static List<String> levelUp(Harness h, List<String> before, String what)
      throws Exception {
    reply(h, "ietesttrade levelup", TradeCommand.SPAWN_REPLY);
    h.awaitTicks(LEVEL_UP_TICKS);
    List<String> after = tokens(h, "ietesttrade report");
    h.check(
        after.size() == before.size(),
        "the villager count changed on level-up with " + what + ": " + after);
    for (int i = 0; i < after.size(); i++) {
      h.check(
          offers(after.get(i)) > offers(before.get(i)),
          "villager " + i + " did not level up with " + what + ": " + before + " to " + after);
    }
    return after;
  }

  private static List<String> tokens(Harness h, String command) throws Exception {
    return reply(h, command, TradeCommand.REPORT_REPLY);
  }

  private static void expectBookCount(Harness h, String what, List<String> tokens, int books) {
    h.check(
        bookHolders(tokens) == books,
        what
            + " gave "
            + bookHolders(tokens)
            + " enchanted book offers, not "
            + books
            + ": "
            + tokens);
  }

  private static int bookHolders(List<String> tokens) {
    int count = 0;
    for (String token : tokens) {
      if (!token.endsWith(":0")) {
        count++;
      }
    }
    return count;
  }

  private static int offers(String token) {
    return Integer.parseInt(token.split(":")[0]);
  }

  /**
   * The rigged book (Sharpness, Looting, Unbreaking) and the rigged Ancient Book, added to the
   * Simple Dungeon and fishing tables before the mod's wrapper, come out as one Ancient Book per
   * enchantment in replace mode, and as the Ancient Book alone in remove mode. A vanilla book in a
   * chest that already holds it stays, and an opened chest keeps its loot when the mode changes.
   */
  private static String lootReplaceAndRemove(Harness h) throws Exception {
    BlockPos dungeonChest = new BlockPos(1900, 4, 0);
    BlockPos prefilledChest = new BlockPos(1902, 4, 0);
    BlockPos removeChest = new BlockPos(1904, 4, 0);
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    setLootMode(h, "REPLACE");
    List<String> opened;
    List<String> prefilled;
    try {
      expectBooks(h, "the Simple Dungeon table", roll(h, LootRig.DUNGEON), 2, 1, 1);
      expectBooks(h, "the fishing table", roll(h, LootRig.FISHING), 2, 1, 1);
      opened = chest(h, dungeonChest, LootRig.DUNGEON);
      expectBooks(h, "the Simple Dungeon chest", opened, 2, 1, 1);
      expectSame(h, "reopening the Simple Dungeon chest", opened, chest(h, dungeonChest, "reopen"));
      prefilled = chest(h, prefilledChest, "prefilled");
      expectHas(h, "the prefilled chest", prefilled, VANILLA_BOOK);
    } finally {
      setLootMode(h, "REPLACE");
    }

    setLootMode(h, "REMOVE");
    try {
      expectBooks(h, "the Simple Dungeon table in remove mode", roll(h, LootRig.DUNGEON), 1, 0, 0);
      expectBooks(h, "the fishing table in remove mode", roll(h, LootRig.FISHING), 1, 0, 0);
      expectSame(
          h,
          "reopening the Simple Dungeon chest in remove mode",
          opened,
          chest(h, dungeonChest, "reopen"));
      expectSame(
          h,
          "reopening the prefilled chest in remove mode",
          prefilled,
          chest(h, prefilledChest, "reopen"));
      expectBooks(
          h,
          "a new Simple Dungeon chest in remove mode",
          chest(h, removeChest, LootRig.DUNGEON),
          1,
          0,
          0);
    } finally {
      setLootMode(h, "REPLACE");
    }
    return "one Ancient Book per enchantment in replace mode, none in remove mode, in the chest and"
        + " fishing tables, with containers and opened chests unchanged";
  }

  /**
   * Switches replace, keep and remove at runtime in one server. Each roll of the Simple Dungeon and
   * fishing tables follows the mode: keep gives the rigged vanilla book as one vanilla book with
   * its levels, and remove and replace behave as before. The rigged Ancient Book and the injected
   * Ancient Books are there in every mode, and an opened chest keeps its loot and a prefilled chest
   * keeps its book when the mode changes.
   */
  private static String lootKeep(Harness h) throws Exception {
    BlockPos dungeonChest = new BlockPos(1900, 4, 0);
    BlockPos prefilledChest = new BlockPos(1902, 4, 0);
    BlockPos keepChest = new BlockPos(1904, 4, 0);
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    setLootMode(h, "REPLACE");
    List<String> opened;
    List<String> prefilled;
    List<Long> injectedSeeds = new ArrayList<>();
    List<List<String>> injected = new ArrayList<>();
    try {
      opened = chest(h, dungeonChest, LootRig.DUNGEON);
      expectBooks(h, "the Simple Dungeon chest in replace mode", opened, 2, 1, 1);
      prefilled = chest(h, prefilledChest, "prefilled");
      for (int i = 0; i < SURVIVE_SEARCH && injectedSeeds.size() < SURVIVE_FIRINGS; i++) {
        long seed = LootCommand.sampleSeed(FLAT_SEED, i);
        List<String> books = ancientBooks(roll(h, DESERT_PYRAMID, seed));
        if (!books.isEmpty()) {
          injectedSeeds.add(seed);
          injected.add(books);
        }
      }
      h.check(
          injectedSeeds.size() == SURVIVE_FIRINGS,
          DESERT_PYRAMID + " injected only " + injectedSeeds.size() + " books in replace mode");
    } finally {
      setLootMode(h, "REPLACE");
    }

    for (String mode : Arrays.asList("KEEP", "REMOVE")) {
      setLootMode(h, mode);
      try {
        if ("KEEP".equals(mode)) {
          expectKeptBook(h, "the Simple Dungeon table in keep mode", roll(h, LootRig.DUNGEON));
          expectKeptBook(h, "the fishing table in keep mode", roll(h, LootRig.FISHING));
          expectKeptBook(
              h, "a new Simple Dungeon chest in keep mode", chest(h, keepChest, LootRig.DUNGEON));
        } else {
          expectBooks(
              h, "the Simple Dungeon table in remove mode", roll(h, LootRig.DUNGEON), 1, 0, 0);
          expectBooks(h, "the fishing table in remove mode", roll(h, LootRig.FISHING), 1, 0, 0);
        }
        expectSame(
            h,
            "reopening the Simple Dungeon chest in " + mode.toLowerCase(Locale.ROOT) + " mode",
            opened,
            chest(h, dungeonChest, "reopen"));
        expectSame(
            h,
            "reopening the prefilled chest in " + mode.toLowerCase(Locale.ROOT) + " mode",
            prefilled,
            chest(h, prefilledChest, "reopen"));
        for (int i = 0; i < injectedSeeds.size(); i++) {
          expectKept(
              h,
              DESERT_PYRAMID,
              mode.toLowerCase(Locale.ROOT),
              injected.get(i),
              ancientBooks(roll(h, DESERT_PYRAMID, injectedSeeds.get(i))));
        }
      } finally {
        setLootMode(h, "REPLACE");
      }
    }
    return "keep leaves the rigged book vanilla with its levels, remove deletes it, replace makes"
        + " Ancient Books, injected books survive every mode, and opened chests keep their loot";
  }

  static void setLootMode(Harness h, String mode) throws Exception {
    reply(h, "ietestloot mode " + mode, LootCommand.MODE_REPLY);
  }

  static List<String> roll(Harness h, String table) throws Exception {
    return roll(h, table, LOOT_SEED);
  }

  private static List<String> roll(Harness h, String table, long seed) throws Exception {
    return reply(h, "ietestloot table " + table + " " + seed, LootCommand.LOOT_REPLY);
  }

  /** Opens a new chest at the position with the table's loot, or the prefilled one. */
  static List<String> chest(Harness h, BlockPos pos, String source) throws Exception {
    return chest(h, pos, source, LOOT_SEED);
  }

  /** Opens a new chest at the position with the table's loot rolled from the seed. */
  private static List<String> chest(Harness h, BlockPos pos, String source, long seed)
      throws Exception {
    String command =
        String.format(
            Locale.ROOT, "ietestloot chest %d %d %d ", pos.getX(), pos.getY(), pos.getZ());
    String tail =
        "reopen".equals(source) || "prefilled".equals(source) ? source : source + " " + seed;
    return reply(h, command + tail, LootCommand.CHEST_REPLY);
  }

  /** Clears the chat, runs the command, and returns the tokens of the reply that has the prefix. */
  static List<String> reply(Harness h, String command, String prefix) throws Exception {
    clearChat(h);
    h.runServerCommand(command);
    h.awaitUntil(
        "the server to reply to " + command,
        false,
        () -> ChatRecorder.texts().stream().anyMatch(t -> t.startsWith(prefix)),
        200);
    String line =
        h.onClient(
            () ->
                ChatRecorder.texts().stream().filter(t -> t.startsWith(prefix)).findFirst().get());
    String body = line.substring(prefix.length());
    List<String> tokens = new ArrayList<>();
    if (!"none".equals(body)) {
      tokens.addAll(Arrays.asList(body.split(" ")));
    }
    return tokens;
  }

  /** Each enchantment appears in exactly the given number of Ancient Books, and no vanilla book. */
  static void expectBooks(
      Harness h, String what, List<String> tokens, int sharpness, int looting, int unbreaking) {
    expectCount(h, what, tokens, ANCIENT_SHARPNESS, sharpness);
    expectCount(h, what, tokens, ANCIENT_LOOTING, looting);
    expectCount(h, what, tokens, ANCIENT_UNBREAKING, unbreaking);
    for (String token : tokens) {
      h.check(!token.startsWith(VANILLA_ID), what + " still has a vanilla book: " + tokens);
    }
  }

  /**
   * The rigged vanilla book comes out whole, with its levels, and the rigged Ancient Book stays.
   */
  private static void expectKeptBook(Harness h, String what, List<String> tokens) {
    expectCount(h, what, tokens, RIGGED_VANILLA_BOOK, 1);
    expectCount(h, what, tokens, ANCIENT_SHARPNESS, 1);
    expectCount(h, what, tokens, ANCIENT_LOOTING, 0);
    expectCount(h, what, tokens, ANCIENT_UNBREAKING, 0);
  }

  private static void expectCount(
      Harness h, String what, List<String> tokens, String token, int expected) {
    int count = Collections.frequency(tokens, token);
    h.check(
        count == expected,
        what + " gave " + count + " of " + token + ", not " + expected + ": " + tokens);
  }

  static void expectHas(Harness h, String what, List<String> tokens, String token) {
    h.check(tokens.contains(token), what + " lost " + token + ": " + tokens);
  }

  private static void expectSame(Harness h, String what, List<String> before, List<String> after) {
    h.check(before.equals(after), what + " changed from " + before + " to " + after);
  }

  /** The server's sharpness override reaches the client, and locked titles are not obfuscated. */
  private static String costsSynced(Harness h) throws Exception {
    h.awaitUntil(
        "the client to receive the cost registry",
        false,
        () -> CostRegistry.client().isRegistered(CostRegistry.ENCHANTING_FUELS),
        400);
    String sharpness =
        h.onClient(() -> Scenarios.describeLevelOne(CostRegistry.client(), SHARPNESS));
    h.check(
        sharpness.equals("minecraft:flint x2"),
        "the client sharpness level 1 costs " + sharpness + ", not 2 flint");
    int xp = h.onClient(() -> levelOneXp(SHARPNESS));
    h.check(xp == 1, "the client sharpness level 1 takes " + xp + " XP levels, not 1");
    boolean obfuscated = h.onClient(() -> ServerSettings.client().obfuscateLockedEnchantments());
    h.check(!obfuscated, "the client still obfuscates locked enchantments");
    return "the client has the server's sharpness override (2 flint and 1 XP level) and no obfuscation";
  }

  private static int levelOneXp(String enchantment) {
    CostHolder holder = CostRegistry.client().get(enchantment).levelCosts().getLevel(1);
    Cost cost = holder.costs().get(0);
    return cost.xpLevels();
  }

  /** The override is what the client pays: 2 flint and 1 XP level for Sharpness I. */
  private static String enchantPaysOverride(Harness h) throws Exception {
    BlockPos table = referenceSetUp(h, 1000);
    resetPlayer(h, 5);
    give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
    give(h, "minecraft:dye", Items.DYE, 4, 10);
    give(h, "minecraft:flint", Items.FLINT, 0, 3);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.moveToTable(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.moveToTable(h, Items.DYE, 4, EnchantScenarios::fuel);
    EnchantScenarios.moveToTable(h, Items.FLINT, 0, EnchantScenarios::cost);
    h.awaitUntil(
        "the table to hold the sword, 10 lapis and 3 flint",
        false,
        () -> {
          EnchantingTableMenu menu = EnchantScenarios.clientMenu();
          return menu != null
              && menu.getToolSlot().getStack().getItem() == Items.DIAMOND_SWORD
              && menu.getFuelSlot().getStack().getCount() == 10
              && menu.getCostSlot().getStack().getCount() == 3;
        },
        200);
    EnchantScenarios.awaitClientNode(h, SHARPNESS, 1);

    EnchantScenarios.clickNode(h, SHARPNESS, 1);
    EnchantScenarios.awaitClientEnchant(h, Enchantments.SHARPNESS, 1);
    int fuel = clientCount(h, EnchantScenarios::fuel);
    h.check(fuel == 9, "lapis is " + fuel + ", not 9");
    int flint = clientCount(h, EnchantScenarios::cost);
    h.check(flint == 1, "flint is " + flint + ", not 1");
    int xp = h.onClient(() -> Minecraft.getMinecraft().player.experienceLevel);
    h.check(xp == 4, "experience is " + xp + ", not 4");

    EnchantScenarios.awaitClientNode(h, LOOTING, 1);
    NodeScenarios.Snapshot looting = NodeScenarios.hover(h, LOOTING);
    h.check(
        LOOTING.equals(looting.tooltipBranch),
        "hovering the looting node did not open its tooltip, got " + looting.tooltipBranch);
    h.check(!looting.galactic, "the locked looting title is galactic: " + looting.title);
    h.check(looting.title.contains("Looting"), "the looting title is " + looting.title);
    EnchantingScenarios.closeScreen(h);
    return "Sharpness I took 2 flint and 1 XP level on the server's override, and Looting reads";
  }

  /** A table changed by another player reaches the client, with and without a chunk watch. */
  private static String tableSyncToOthers(Harness h) throws Exception {
    BlockPos near = new BlockPos(1200, 4, 0);
    h.teleport(near.getX() + 0.5, 4, near.getZ() + 3.5, 180F, 0F);
    h.placeBlock(near, Blocks.ENCHANTING_TABLE.getDefaultState());
    tablePut(h, near, 0, "minecraft:diamond");
    h.awaitUntil(
        "the client to show the diamond in the table",
        false,
        () -> clientTableStack(near, 0).getItem() == Items.DIAMOND,
        200);
    h.check(
        !h.onClient(() -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        "the table screen is open, so the check did not use the tile entity alone");

    // The server only loads chunks near a player, so the far table is placed while the client is
    // close, then the client leaves, so its chunk is unwatched, and approaches again.
    BlockPos far = new BlockPos(1400, 4, 0);
    h.teleport(far.getX() + 0.5, 4, far.getZ() + 3.5, 180F, 0F);
    h.placeBlock(far, Blocks.ENCHANTING_TABLE.getDefaultState());
    tablePut(h, far, 2, "minecraft:emerald");
    h.teleport(1000.5, 4, 0.5, 90F, 0F);
    h.awaitUntil(
        "the far table to leave the client",
        false,
        () -> Minecraft.getMinecraft().world.getTileEntity(far) == null,
        200);
    h.teleport(far.getX() + 0.5, 4, far.getZ() + 3.5, 180F, 0F);
    h.awaitUntil(
        "the table to show the emerald once its chunk is watched",
        false,
        () -> clientTableStack(far, 2).getItem() == Items.EMERALD,
        200);
    return "a diamond put in by another player and an emerald placed before the approach both show"
        + " on the client, without the GUI";
  }

  /** One short pass each of removal, replicate and transmute, checked on the client. */
  private static String removeReplicateTransmute(Harness h) throws Exception {
    removePass(h);
    replicatePass(h);
    transmutePass(h);
    return "holding removes a level, replicate drops two copies and transmute drops one book,"
        + " all seen on the client";
  }

  private static void removePass(Harness h) throws Exception {
    BlockPos table = referenceSetUp(h, 1600);
    resetPlayer(h, 10);
    give(h, "minecraft:dye", Items.DYE, 4, 10);
    give(h, "minecraft:cactus", Item.getItemFromBlock(Blocks.CACTUS), 0, 10);
    RemovalScenarios.giveEnchanted(
        h,
        "minecraft:diamond_sword",
        SHARPNESS_TWO,
        Items.DIAMOND_SWORD,
        Enchantments.SHARPNESS,
        2);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.moveToTable(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.moveToTable(h, Items.DYE, 4, EnchantScenarios::fuel);
    EnchantScenarios.moveToTable(
        h, Item.getItemFromBlock(Blocks.CACTUS), 0, EnchantScenarios::cost);
    EnchantScenarios.awaitClientNode(h, SHARPNESS, 2);

    int[] at = RemovalScenarios.hover(h, 2);
    RemovalScenarios.holdUntil(
        h,
        at[0],
        at[1],
        null,
        stack -> EnchantmentUtil.getEnchantmentLevel(stack, Enchantments.SHARPNESS) == 1);
    EnchantScenarios.awaitClientEnchant(h, Enchantments.SHARPNESS, 1);
    h.check(clientCount(h, EnchantScenarios::fuel) == 10, "lapis changed on removal");
    h.check(clientCount(h, EnchantScenarios::cost) == 10, "cactus changed on removal");
    int xp = h.onClient(() -> Minecraft.getMinecraft().player.experienceLevel);
    h.check(xp == 10, "experience is " + xp + ", not 10");
    EnchantingScenarios.closeScreen(h);
  }

  private static void replicatePass(Harness h) throws Exception {
    BlockPos table = referenceSetUp(h, 1640);
    resetPlayer(h, 10);
    giveBook(h, SHARPNESS_BOOK);
    give(h, "minecraft:dye", Items.DYE, 4, 10);
    give(h, "minecraft:writable_book", Items.WRITABLE_BOOK, 0, 1);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.moveToTable(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.moveToTable(h, Items.DYE, 4, EnchantScenarios::fuel);
    EnchantScenarios.moveToTable(h, Items.WRITABLE_BOOK, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitNode(h, REPLICATE, 1);
    EnchantScenarios.clickNode(h, REPLICATE, 1);
    awaitScreenClosed(h);

    h.awaitUntil(
        "the two copies to drop on the client",
        false,
        () -> droppedOnClient(table).size() == 2,
        200);
    List<ItemStack> copies = h.onClient(() -> droppedStacks(table));
    int replicated = 0;
    for (ItemStack copy : copies) {
      h.check(copy.getItem() == ModItems.ANCIENT_BOOK, "a dropped copy is not an Ancient Book");
      h.check(
          EnchantmentUtil.getStoredEnchantment(copy) == Enchantments.SHARPNESS,
          "a dropped copy lost its Sharpness");
      h.check(copy.getCount() == 1, "a dropped copy has " + copy.getCount() + " books");
      if (EnchantmentUtil.isReplicated(copy)) {
        replicated++;
      }
    }
    h.check(replicated == 1, replicated + " dropped copies are replicated, not 1");
    int xp = h.onClient(() -> Minecraft.getMinecraft().player.experienceLevel);
    h.check(xp == 0, "experience is " + xp + ", not 0");
  }

  private static void transmutePass(Harness h) throws Exception {
    BlockPos table = referenceSetUp(h, 1680);
    resetPlayer(h, 10);
    giveBook(h, SHARPNESS_BOOK);
    give(h, "minecraft:dye", Items.DYE, 4, 10);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.moveToTable(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.moveToTable(h, Items.DYE, 4, EnchantScenarios::fuel);
    EnchantScenarios.awaitClientNode(h, TRANSMUTE, 1);
    EnchantScenarios.clickNode(h, TRANSMUTE, 1);
    awaitScreenClosed(h);

    h.awaitUntil(
        "the Ancient Book to drop on the client",
        false,
        () -> droppedOnClient(table).size() == 1,
        200);
    ItemStack book = h.onClient(() -> droppedStacks(table).get(0));
    h.check(book.getItem() == ModItems.ANCIENT_BOOK, "the dropped stack is not an Ancient Book");
    h.check(!EnchantmentUtil.isReplicated(book), "the dropped book is marked replicated");
    Enchantment stored = EnchantmentUtil.getStoredEnchantment(book);
    h.check(
        stored != null && stored != Enchantments.SHARPNESS && stored != Enchantments.UNBREAKING,
        "the dropped book stores " + stored + ", not a new enchantment");
    String id = stored.getRegistryName().toString();
    boolean enabled = h.onClient(() -> CostRegistry.client().enabledEnchantments().contains(id));
    h.check(enabled, id + " is not an enabled enchantment on the client");
    int xp = h.onClient(() -> Minecraft.getMinecraft().player.experienceLevel);
    h.check(xp == 0, "experience is " + xp + ", not 0");
  }

  /**
   * The enabled and disabled lists match the shipped cost files, where Binding and Vanishing Curse
   * and Mending are switched off, and a non-op gets neither list.
   */
  private static String enchantmentLists(Harness h) throws Exception {
    List<String> registered = h.onClient(EnchantmentUtil::registeredIds);
    Set<String> enabled = new TreeSet<>(registered);
    enabled.removeAll(SHIPPED_DISABLED);
    // SME ids have no shipped costs, and the test config disables them.
    Set<String> disabled = new TreeSet<>(SHIPPED_DISABLED);
    for (String id : registered) {
      if (Scenarios.isTestMod(id)) {
        enabled.remove(id);
        disabled.add(id);
      }
    }
    awaitListLine(h, "enabledEnchantments", ENABLED_LINE + String.join(", ", enabled));
    awaitListLine(h, "disabledEnchantments", DISABLED_LINE + String.join(", ", disabled));

    String player = h.clientPlayerName();
    h.runServerCommand("ietestop deop " + player);
    try {
      h.onClient(
          () -> {
            ChatRecorder.clear();
            return null;
          });
      h.runServerCommand("immersiveenchanting enabledEnchantments");
      h.runServerCommand("immersiveenchanting disabledEnchantments");
      h.awaitUntil(
          "the server to refuse both commands to a non-op",
          false,
          () -> ChatRecorder.count(NO_PERMISSION) >= 2,
          200);
      List<String> texts = h.onClient(ChatRecorder::texts);
      h.check(
          texts.stream().noneMatch(t -> t.startsWith(ENABLED_LINE) || t.startsWith(DISABLED_LINE)),
          "a non-op got a list: " + texts);
    } finally {
      h.runServerCommand("ietestop op " + player);
    }
    awaitListLine(h, "enabledEnchantments", ENABLED_LINE + String.join(", ", enabled));
    return "the enabled and disabled lists match the shipped cost files, and a non-op gets neither";
  }

  /**
   * The generator writes stubs for the registry into the folder the reply names, replaces that
   * folder on every run, and refuses a level-2 op.
   */
  private static String generateStubs(Harness h) throws Exception {
    String player = h.clientPlayerName();
    Path root = Paths.get(runGenerate(h));
    List<String> registered = h.onClient(EnchantmentUtil::registeredIds);
    for (String id : registered) {
      Path stub = root.resolve(id.replace(':', '/') + ".json");
      h.check(Files.isRegularFile(stub), "no stub at " + stub);
    }
    Path fuels = root.resolve("immersiveenchanting/enchanting_fuels.json");
    h.check(Files.isRegularFile(fuels), "no stub at " + fuels);

    Path stale = Files.createFile(root.resolve("stale.json"));
    runGenerate(h);
    h.check(!Files.exists(stale), "the second run kept " + stale);
    h.check(Files.isRegularFile(fuels), "the second run did not rewrite " + fuels);

    h.runServerCommand("ietestop level " + player + " 2");
    try {
      Path kept = Files.createFile(root.resolve("kept.json"));
      clearChat(h);
      h.runServerCommand("immersiveenchanting enabledEnchantments");
      h.awaitUntil(
          "the server to answer the admin list to a level-2 op",
          false,
          () -> ChatRecorder.texts().stream().anyMatch(t -> t.startsWith(ENABLED_LINE)),
          200);
      clearChat(h);
      h.runServerCommand("immersiveenchanting generateEmptyDatapack");
      h.awaitUntil(
          "the server to refuse the generator to a level-2 op",
          false,
          () -> ChatRecorder.count(NO_PERMISSION) >= 1,
          200);
      h.check(Files.exists(kept), "a refused run still replaced " + root);
    } finally {
      h.runServerCommand("ietestop level " + player + " 4");
    }
    return "stubs for the registry and the special entries, a rerun replaces, level 2 is refused";
  }

  /** Clears the chat, runs the generator as the op, and returns the folder its reply names. */
  private static String runGenerate(Harness h) throws Exception {
    clearChat(h);
    h.runServerCommand("immersiveenchanting generateEmptyDatapack");
    h.awaitUntil(
        "the chat to show the generated folder",
        false,
        () -> ChatRecorder.texts().stream().anyMatch(t -> t.startsWith(GENERATED_LINE)),
        200);
    return h.onClient(
        () ->
            ChatRecorder.texts().stream()
                .filter(t -> t.startsWith(GENERATED_LINE))
                .findFirst()
                .get()
                .substring(GENERATED_LINE.length()));
  }

  /**
   * A non-op is refused and gets no book, a missing target is refused with its message, and each op
   * give adds one book for an enabled enchantment. The server kicks a deopped player who chats too
   * fast: each chat line adds 20 to a counter that drains by 1 a tick and kicks past 200. The wait
   * lets the scenarios before this one drain it before the deop.
   */
  private static String giveRandomBook(Harness h) throws Exception {
    String player = h.clientPlayerName();
    int before = bookCount(h.onClient(DedicatedScenarios::clientBooks));
    h.awaitTicks(DRAIN_TICKS);
    h.awaitTicks(DRAIN_TICKS);

    h.runServerCommand("ietestop deop " + player);
    try {
      clearChat(h);
      h.runServerCommand("immersiveenchanting giveRandomAncientBook " + player);
      h.awaitUntil(
          "the server to refuse the give to a non-op",
          false,
          () -> ChatRecorder.count(NO_PERMISSION) >= 1,
          200);
      h.check(
          bookCount(h.onClient(DedicatedScenarios::clientBooks)) == before,
          "a non-op was given a book");
    } finally {
      h.runServerCommand("ietestop op " + player);
    }

    clearChat(h);
    h.runServerCommand("immersiveenchanting giveRandomAncientBook");
    h.awaitUntil(
        "the server to report that no target was given",
        false,
        () -> ChatRecorder.count(NO_TARGET) >= 1,
        200);
    h.check(
        bookCount(h.onClient(DedicatedScenarios::clientBooks)) == before,
        "a command with no target gave a book");

    Set<String> enabled =
        new HashSet<>(h.onClient(() -> CostRegistry.client().enabledEnchantments()));
    for (int i = 1; i <= GIVE_COUNT; i++) {
      int expected = before + i;
      h.runServerCommand("immersiveenchanting giveRandomAncientBook " + player);
      h.awaitUntil(
          "the random Ancient Book " + i + " to reach the client",
          false,
          () -> bookCount(clientBooks()) == expected,
          200);
    }
    for (String id : h.onClient(DedicatedScenarios::storedIds)) {
      h.check(enabled.contains(id), id + " was given but is not enabled");
      h.check(!SHIPPED_DISABLED.contains(id), id + " was given but is disabled");
    }
    return "a non-op and a missing target get nothing, and five random books are all enabled";
  }

  private static void clearChat(Harness h) throws Exception {
    h.onClient(
        () -> {
          ChatRecorder.clear();
          return null;
        });
  }

  /** Clears the chat, runs the command, and waits until the reply shows the given line. */
  private static void awaitListLine(Harness h, String subcommand, String line) throws Exception {
    h.onClient(
        () -> {
          ChatRecorder.clear();
          return null;
        });
    h.runServerCommand("immersiveenchanting " + subcommand);
    h.awaitUntil("the chat to show " + line, false, () -> ChatRecorder.texts().contains(line), 200);
  }

  // Setup.

  /**
   * The reference setup at x: a table, a shelf with Sharpness I and Unbreaking I, an empty shelf.
   */
  private static BlockPos referenceSetUp(Harness h, int x) throws Exception {
    BlockPos table = new BlockPos(x, 4, 0);
    BlockPos shelf = new BlockPos(x + 2, 4, 0);
    BlockPos empty = new BlockPos(x, 4, -2);
    h.teleport(x + 0.5, 4, 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    Scenarios.placeShelf(h, shelf);
    insertBook(h, shelf, 0, Enchantments.SHARPNESS);
    insertBook(h, shelf, 1, Enchantments.UNBREAKING);
    Scenarios.placeShelf(h, empty);
    return table;
  }

  /** Holds a named Ancient Book and right-clicks the shelf slot with it, as a player does. */
  static void insertBook(Harness h, BlockPos shelf, int slot, Enchantment enchantment)
      throws Exception {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    h.holdOnServer(book);
    h.check(
        Scenarios.useSlot(h, shelf, slot) == EnumActionResult.SUCCESS,
        "the shelf refused " + enchantment.getRegistryName());
    h.awaitUntil(
        "the shelf to take the book",
        false,
        () -> Minecraft.getMinecraft().player.getHeldItemMainhand().isEmpty(),
        200);
  }

  /** Empties the op player's inventory and sets the experience to the given levels. */
  static void resetPlayer(Harness h, int levels) throws Exception {
    String player = h.clientPlayerName();
    h.runServerCommand("clear " + player);
    h.awaitUntil(
        "the inventory to clear",
        false,
        () -> Minecraft.getMinecraft().player.inventory.isEmpty(),
        200);
    h.runServerCommand("xp -100000L " + player);
    h.runServerCommand("xp " + levels + "L " + player);
    h.awaitUntil(
        "the experience to be " + levels + " levels",
        false,
        () -> Minecraft.getMinecraft().player.experienceLevel == levels,
        200);
  }

  private static void give(Harness h, String id, Item item, int meta, int count) throws Exception {
    EnchantScenarios.give(h, id, item, meta, count);
  }

  private static void giveBook(Harness h, String nbt) throws Exception {
    h.runServerCommand("give " + h.clientPlayerName() + " " + ANCIENT_BOOK + " 1 0 " + nbt);
    h.awaitUntil(
        "the Ancient Book to reach the client",
        false,
        () ->
            Minecraft.getMinecraft()
                .player
                .inventory
                .hasItemStack(new ItemStack(ModItems.ANCIENT_BOOK)),
        200);
  }

  /** Puts an item into a table's slot with the server's table command, as another player would. */
  private static void tablePut(Harness h, BlockPos pos, int slot, String item) throws Exception {
    h.runServerCommand(
        String.format(
            Locale.ROOT,
            "ietest tableput %d %d %d %d %s",
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            slot,
            item));
  }

  // Observation. These run on the client thread.

  private static int clientCount(Harness h, Function<EnchantingTableMenu, Slot> slot)
      throws Exception {
    return h.onClient(() -> slot.apply(EnchantScenarios.clientMenu()).getStack().getCount());
  }

  private static List<ItemStack> clientBooks() {
    List<ItemStack> books = new ArrayList<>();
    for (ItemStack stack : Minecraft.getMinecraft().player.inventory.mainInventory) {
      if (stack.getItem() == ModItems.ANCIENT_BOOK) {
        books.add(stack.copy());
      }
    }
    return books;
  }

  private static int bookCount(List<ItemStack> books) {
    int count = 0;
    for (ItemStack book : books) {
      count += book.getCount();
    }
    return count;
  }

  private static List<String> storedIds() {
    List<String> ids = new ArrayList<>();
    for (ItemStack book : clientBooks()) {
      Enchantment stored = EnchantmentUtil.getStoredEnchantment(book);
      ids.add(stored == null ? "nothing" : stored.getRegistryName().toString());
    }
    return ids;
  }

  private static ItemStack clientTableStack(BlockPos pos, int slot) {
    TileEntity tile = Minecraft.getMinecraft().world.getTileEntity(pos);
    IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
    return inventory == null ? ItemStack.EMPTY : inventory.getStack(slot).copy();
  }

  private static List<EntityItem> droppedOnClient(BlockPos table) {
    return new ArrayList<>(
        Minecraft.getMinecraft()
            .world
            .getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(table).grow(DROP_REACH)));
  }

  private static List<ItemStack> droppedStacks(BlockPos table) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem entity : droppedOnClient(table)) {
      stacks.add(entity.getItem().copy());
    }
    return stacks;
  }

  private static void awaitScreenClosed(Harness h) throws Exception {
    h.awaitUntil(
        "the table screen to close",
        false,
        () -> !(Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        200);
  }
}
