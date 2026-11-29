package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.math.BlockPos;

/**
 * Scenarios for a dedicated server that runs LootTweaker and CraftTweaker. The server's loot.zs
 * script edits the Simple Dungeon and fishing tables, so these check that the edited tables keep
 * their original loot, roll the script's items, convert their enchanted books and get injected
 * Ancient Books.
 */
final class LootTweakerScenarios {

  /** The token LootCommand gives the marker stack. Neither table gives it on its own. */
  private static final String MARKER = "minecraft:prismarine_crystals";

  /** The emerald the script adds to the vanilla pool named main, which always rolls. */
  private static final String EMERALD = "minecraft:emerald";

  /** The vanilla book in the script's own pool, which must come out as an Ancient Book. */
  private static final String PROTECTION_ANCIENT =
      "immersiveenchanting:ancient_book=minecraft:protection";

  /** The Simple Dungeon table's last pool always rolls three of these. */
  private static final List<String> DUNGEON_ORIGINAL =
      Arrays.asList(
          "minecraft:bone", "minecraft:gunpowder", "minecraft:rotten_flesh", "minecraft:string");

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String ANCIENT_SHARPNESS = ANCIENT_BOOK + "=minecraft:sharpness";
  private static final String ANCIENT_LOOTING = ANCIENT_BOOK + "=minecraft:looting";
  private static final String ANCIENT_UNBREAKING = ANCIENT_BOOK + "=minecraft:unbreaking";
  private static final String VANILLA_BOOK = "minecraft:enchanted_book";
  private static final int INJECTION_SAMPLES = 4000;
  private static final long SEED = 7L;
  private static final BlockPos DUNGEON_CHEST = new BlockPos(1900, 4, 0);

  private LootTweakerScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "loottweaker-dungeon-table-original-loot",
            LootTweakerScenarios::dungeonTableOriginalLoot),
        new Scenario("loottweaker-dungeon-table-marker", LootTweakerScenarios::dungeonTableMarker),
        new Scenario(
            "loottweaker-dungeon-table-converts-books",
            LootTweakerScenarios::dungeonTableConvertsBooks),
        new Scenario(
            "loottweaker-dungeon-table-injects-books",
            LootTweakerScenarios::dungeonTableInjectsBooks),
        new Scenario(
            "loottweaker-dungeon-table-existing-pool",
            LootTweakerScenarios::dungeonTableExistingPool),
        new Scenario(
            "loottweaker-dungeon-chest-original-loot",
            LootTweakerScenarios::dungeonChestOriginalLoot),
        new Scenario("loottweaker-dungeon-chest-marker", LootTweakerScenarios::dungeonChestMarker),
        new Scenario(
            "loottweaker-dungeon-chest-converts-books",
            LootTweakerScenarios::dungeonChestConvertsBooks),
        new Scenario(
            "loottweaker-fishing-table-original-loot",
            LootTweakerScenarios::fishingTableOriginalLoot),
        new Scenario("loottweaker-fishing-table-marker", LootTweakerScenarios::fishingTableMarker),
        new Scenario(
            "loottweaker-fishing-table-converts-books",
            LootTweakerScenarios::fishingTableConvertsBooks));
  }

  private static String dungeonTableOriginalLoot(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    List<String> rolled = DedicatedScenarios.roll(h, LootRig.DUNGEON);
    expectOriginalDungeonLoot(h, "the Simple Dungeon table", rolled);
    return "the Simple Dungeon table keeps its own loot";
  }

  private static String dungeonTableMarker(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    expectMarker(h, "the Simple Dungeon table", DedicatedScenarios.roll(h, LootRig.DUNGEON));
    return "the Simple Dungeon table rolls the script's " + MARKER;
  }

  private static String dungeonTableConvertsBooks(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    expectConvertedBooks(
        h, "the Simple Dungeon table", DedicatedScenarios.roll(h, LootRig.DUNGEON));
    return "the Simple Dungeon table converts its enchanted books to Ancient Books";
  }

  private static String dungeonTableInjectsBooks(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REMOVE");
    try {
      DedicatedScenarios.Sample sample =
          DedicatedScenarios.sample(h, LootRig.DUNGEON, INJECTION_SAMPLES, SEED);
      // LootRig always adds one Ancient Book to this table, so an injected book shows as two.
      h.check(
          sample.atLeast(2) > 0,
          "the Simple Dungeon table gave no injected Ancient Book in "
              + INJECTION_SAMPLES
              + " rolls");
    } finally {
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "the Simple Dungeon table gets injected Ancient Books";
  }

  private static String dungeonTableExistingPool(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    List<String> rolled = DedicatedScenarios.roll(h, LootRig.DUNGEON);
    h.check(
        rolled.contains(EMERALD),
        "the Simple Dungeon table lost the emerald " + EMERALD + ": " + rolled);
    return "the script's change to the existing pool main reaches the Simple Dungeon table";
  }

  private static String dungeonChestOriginalLoot(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    expectOriginalDungeonLoot(
        h, "the Simple Dungeon chest", DedicatedScenarios.chest(h, DUNGEON_CHEST, LootRig.DUNGEON));
    return "a new Simple Dungeon chest keeps its own loot";
  }

  private static String dungeonChestMarker(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    expectMarker(
        h, "the Simple Dungeon chest", DedicatedScenarios.chest(h, DUNGEON_CHEST, LootRig.DUNGEON));
    return "a new Simple Dungeon chest holds the script's " + MARKER;
  }

  private static String dungeonChestConvertsBooks(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    expectConvertedBooks(
        h, "the Simple Dungeon chest", DedicatedScenarios.chest(h, DUNGEON_CHEST, LootRig.DUNGEON));
    return "a new Simple Dungeon chest converts its enchanted books to Ancient Books";
  }

  private static String fishingTableOriginalLoot(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    expectOriginalFishingLoot(h, "the fishing table", DedicatedScenarios.roll(h, LootRig.FISHING));
    return "the fishing table keeps its own catch";
  }

  private static String fishingTableMarker(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    expectMarker(h, "the fishing table", DedicatedScenarios.roll(h, LootRig.FISHING));
    return "the fishing table rolls the script's " + MARKER;
  }

  private static String fishingTableConvertsBooks(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    List<String> rolled = DedicatedScenarios.roll(h, LootRig.FISHING);
    DedicatedScenarios.expectBooks(h, "the fishing table", rolled, 2, 1, 1);
    return "the fishing table converts its enchanted books to Ancient Books";
  }

  /** The table's own dungeon loot, and the script's converted book. */
  private static void expectOriginalDungeonLoot(Harness h, String what, List<String> tokens) {
    h.check(
        DUNGEON_ORIGINAL.stream().anyMatch(tokens::contains),
        what + " lost its original loot: " + tokens);
  }

  private static void expectOriginalFishingLoot(Harness h, String what, List<String> tokens) {
    List<String> others = new ArrayList<>();
    for (String token : tokens) {
      if (!token.equals(MARKER) && !token.startsWith(ANCIENT_BOOK)) {
        others.add(token);
      }
    }
    h.check(!others.isEmpty(), what + " lost its original loot: " + tokens);
  }

  /**
   * The rigged books come out as Ancient Books, and so does the script's own book. The dungeon also
   * gets injected Ancient Books, which can add more, so the rigged counts are minimums.
   */
  private static void expectConvertedBooks(Harness h, String what, List<String> tokens) {
    expectAtLeast(h, what, tokens, ANCIENT_SHARPNESS, 2);
    expectAtLeast(h, what, tokens, ANCIENT_LOOTING, 1);
    expectAtLeast(h, what, tokens, ANCIENT_UNBREAKING, 1);
    DedicatedScenarios.expectHas(h, what, tokens, PROTECTION_ANCIENT);
    h.check(!tokens.contains(VANILLA_BOOK), what + " still has a vanilla book: " + tokens);
  }

  private static void expectAtLeast(
      Harness h, String what, List<String> tokens, String token, int minimum) {
    int count = Collections.frequency(tokens, token);
    h.check(
        count >= minimum,
        what + " gave " + count + " of " + token + ", not at least " + minimum + ": " + tokens);
  }

  private static void expectMarker(Harness h, String what, List<String> tokens) {
    h.check(tokens.contains(MARKER), what + " lost the marker " + MARKER + ": " + tokens);
  }
}
