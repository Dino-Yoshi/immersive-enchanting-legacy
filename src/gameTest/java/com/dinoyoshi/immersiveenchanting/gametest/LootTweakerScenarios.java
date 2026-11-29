package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.Arrays;
import java.util.List;
import net.minecraft.util.math.BlockPos;

/**
 * Scenarios for a dedicated server that runs LootTweaker and CraftTweaker. The server's loot.zs
 * script adds a marker item to the Simple Dungeon and fishing tables, so these check that the
 * edited tables roll it.
 */
final class LootTweakerScenarios {

  /** The token LootCommand gives the marker stack. Neither table gives it on its own. */
  private static final String MARKER = "minecraft:prismarine_crystals";

  private static final BlockPos DUNGEON_CHEST = new BlockPos(1900, 4, 0);

  private LootTweakerScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("loottweaker-dungeon-table-marker", LootTweakerScenarios::dungeonTable),
        new Scenario("loottweaker-fishing-table-marker", LootTweakerScenarios::fishingTable),
        new Scenario("loottweaker-dungeon-chest-marker", LootTweakerScenarios::dungeonChest));
  }

  private static String dungeonTable(Harness h) throws Exception {
    expectMarker(h, "the Simple Dungeon table", DedicatedScenarios.roll(h, LootRig.DUNGEON));
    return "the Simple Dungeon table rolls the script's " + MARKER;
  }

  private static String fishingTable(Harness h) throws Exception {
    expectMarker(h, "the fishing table", DedicatedScenarios.roll(h, LootRig.FISHING));
    return "the fishing table rolls the script's " + MARKER;
  }

  private static String dungeonChest(Harness h) throws Exception {
    h.teleport(1901.5, 4, 3.5, 180F, 0F);
    expectMarker(
        h, "the Simple Dungeon chest", DedicatedScenarios.chest(h, DUNGEON_CHEST, LootRig.DUNGEON));
    return "a new Simple Dungeon chest holds the script's " + MARKER;
  }

  private static void expectMarker(Harness h, String what, List<String> tokens) {
    h.check(tokens.contains(MARKER), what + " lost the marker " + MARKER + ": " + tokens);
  }
}
