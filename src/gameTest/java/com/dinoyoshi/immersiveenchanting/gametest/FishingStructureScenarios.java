package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

/**
 * Scenarios for loot that the server makes outside a chest roll: a real fishing catch, and the
 * chests of a naturally generated stronghold, opened as a player opens them. Each follows the
 * enchanted book mode, and a book stored in a chest or an item frame never changes.
 */
final class FishingStructureScenarios {

  /** Ticks for the chunks around a teleport to finish generating. */
  private static final int SETTLE_TICKS = 100;

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String ANCIENT_SHARPNESS = ANCIENT_BOOK + "=minecraft:sharpness";
  private static final String ANCIENT_LOOTING = ANCIENT_BOOK + "=minecraft:looting";
  private static final String ANCIENT_UNBREAKING = ANCIENT_BOOK + "=minecraft:unbreaking";
  private static final String VANILLA_ID = "minecraft:enchanted_book";
  private static final String RIGGED_VANILLA_BOOK =
      "minecraft:enchanted_book=minecraft:sharpness@2+minecraft:looting@1+minecraft:unbreaking@3";

  private static final List<String> MODES = Arrays.asList("REPLACE", "REMOVE", "KEEP");
  private static final int CATCHES = 3;
  private static final String STRONGHOLD = "Stronghold";
  private static final int MIN_CHESTS = MODES.size();
  private static final int TELEPORT_Y = 4;
  private static final int STRUCTURE_TICKS = 200;
  private static final int CHEST_WAIT_TICKS = 20;
  private static final int CHEST_ATTEMPTS = 30;

  private FishingStructureScenarios() {}

  static List<Scenario> fishing() {
    return Collections.singletonList(
        new Scenario(
            "fishing-real-catch-follows-mode", FishingStructureScenarios::catchFollowsMode));
  }

  static List<Scenario> structures() {
    return Collections.singletonList(
        new Scenario(
            "worldgen-structure-chests-follow-mode", FishingStructureScenarios::chestsFollowMode));
  }

  /**
   * Each catch of the rigged fishing table gives the rigged vanilla book and the rigged Ancient
   * Book. Replace makes one Ancient Book per enchantment, remove leaves only the rigged Ancient
   * Book, and keep gives the vanilla book whole with its levels.
   */
  private static String catchFollowsMode(Harness h) throws Exception {
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> caught =
            DedicatedScenarios.reply(h, "ietestcatch fish " + CATCHES, CatchCommand.CATCH_REPLY);
        expectCatch(h, mode, caught);
      }
    } finally {
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a real catch gives one Ancient Book per enchantment in replace mode, only the rigged"
        + " Ancient Book in remove mode, and the vanilla book whole in keep mode";
  }

  private static void expectCatch(Harness h, String mode, List<String> caught) {
    String what = "a catch in " + mode.toLowerCase(Locale.ROOT) + " mode";
    switch (mode) {
      case "REPLACE":
        expectAtLeast(h, what, caught, ANCIENT_SHARPNESS, 2 * CATCHES);
        expectAtLeast(h, what, caught, ANCIENT_LOOTING, CATCHES);
        expectAtLeast(h, what, caught, ANCIENT_UNBREAKING, CATCHES);
        expectNoVanillaBook(h, what, caught);
        break;
      case "REMOVE":
        expectCount(h, what, caught, ANCIENT_SHARPNESS, CATCHES);
        expectCount(h, what, caught, ANCIENT_LOOTING, 0);
        expectCount(h, what, caught, ANCIENT_UNBREAKING, 0);
        expectNoVanillaBook(h, what, caught);
        break;
      default:
        expectCount(h, what, caught, RIGGED_VANILLA_BOOK, CATCHES);
        expectCount(h, what, caught, ANCIENT_SHARPNESS, CATCHES);
        expectCount(h, what, caught, ANCIENT_LOOTING, 0);
        expectCount(h, what, caught, ANCIENT_UNBREAKING, 0);
        break;
    }
  }

  /**
   * The natural stronghold corridor chests, one per mode, each opened in its own mode. The rigged
   * tables give each chest the rigged vanilla book and Ancient Book. A book in an item frame and
   * one in a chest, placed before the modes change, read back the same after every mode and
   * opening.
   */
  private static String chestsFollowMode(Harness h) throws Exception {
    DedicatedScenarios.setLootMode(h, "REPLACE");
    List<String> at =
        DedicatedScenarios.reply(
            h, "ietestloot structure " + STRONGHOLD, LootCommand.STRUCTURE_REPLY);
    int x = Integer.parseInt(at.get(0));
    int z = Integer.parseInt(at.get(1));
    h.teleport(x + 0.5, TELEPORT_Y, z + 0.5, 0F, 0F);
    int chests = awaitChests(h);
    h.awaitTicks(SETTLE_TICKS);

    BlockPos frame = new BlockPos(x - 2, TELEPORT_Y, z);
    BlockPos container = new BlockPos(x + 2, TELEPORT_Y, z);
    List<String> frameBefore =
        DedicatedScenarios.reply(h, placeFrameCommand(frame), CatchCommand.FRAME_REPLY);
    List<String> containerBefore = DedicatedScenarios.chest(h, container, "prefilled");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> opened =
            DedicatedScenarios.reply(
                h,
                "ietestcatch chest " + LootRig.STRONGHOLD_CHESTS + " open",
                LootCommand.NATURAL_REPLY);
        expectChest(h, mode, opened.subList(1, opened.size()));
        expectSame(
            h,
            "the item frame in " + mode.toLowerCase(Locale.ROOT) + " mode",
            frameBefore,
            DedicatedScenarios.reply(h, readFrameCommand(frame), CatchCommand.FRAME_REPLY));
        expectSame(
            h,
            "the stored book in " + mode.toLowerCase(Locale.ROOT) + " mode",
            containerBefore,
            DedicatedScenarios.chest(h, container, "reopen"));
      }
    } finally {
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "the "
        + chests
        + " stronghold corridor chests follow each mode, and a stored book in a chest and in an item"
        + " frame stays unchanged";
  }

  /** Waits until the world has loaded enough stronghold chests for one per mode. */
  private static int awaitChests(Harness h) throws Exception {
    String count = "ietestcatch chest " + LootRig.STRONGHOLD_CHESTS;
    int chests = countOf(DedicatedScenarios.reply(h, count, LootCommand.NATURAL_REPLY));
    for (int attempt = 1; chests < MIN_CHESTS && attempt < CHEST_ATTEMPTS; attempt++) {
      h.awaitTicks(CHEST_WAIT_TICKS);
      chests = countOf(DedicatedScenarios.reply(h, count, LootCommand.NATURAL_REPLY));
    }
    h.check(
        chests >= MIN_CHESTS, "the stronghold has " + chests + " loaded chests, not " + MIN_CHESTS);
    return chests;
  }

  private static int countOf(List<String> tokens) {
    return Integer.parseInt(tokens.get(0).substring("chests=".length()));
  }

  /**
   * A stronghold chest in replace mode gives the rigged book as one Ancient Book per enchantment,
   * in remove mode no vanilla book, and in keep mode the rigged vanilla book whole.
   */
  private static void expectChest(Harness h, String mode, List<String> loot) {
    String what = "a stronghold chest in " + mode.toLowerCase(Locale.ROOT) + " mode";
    switch (mode) {
      case "REPLACE":
        expectAtLeast(h, what, loot, ANCIENT_SHARPNESS, 2);
        expectAtLeast(h, what, loot, ANCIENT_LOOTING, 1);
        expectAtLeast(h, what, loot, ANCIENT_UNBREAKING, 1);
        expectNoVanillaBook(h, what, loot);
        break;
      case "REMOVE":
        expectAtLeast(h, what, loot, ANCIENT_SHARPNESS, 1);
        expectNoVanillaBook(h, what, loot);
        break;
      default:
        expectCount(h, what, loot, RIGGED_VANILLA_BOOK, 1);
        expectAtLeast(h, what, loot, ANCIENT_SHARPNESS, 1);
        break;
    }
  }

  private static String placeFrameCommand(BlockPos pos) {
    return "ietestcatch frame " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
  }

  private static String readFrameCommand(BlockPos pos) {
    return "ietestcatch frame read " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
  }

  private static void expectNoVanillaBook(Harness h, String what, List<String> tokens) {
    h.check(
        tokens.stream().noneMatch(t -> t.startsWith(VANILLA_ID)),
        what + " still has a vanilla book: " + tokens);
  }

  private static void expectCount(
      Harness h, String what, List<String> tokens, String token, int expected) {
    int count = Collections.frequency(tokens, token);
    h.check(
        count == expected,
        what + " gave " + count + " of " + token + ", not " + expected + ": " + tokens);
  }

  private static void expectAtLeast(
      Harness h, String what, List<String> tokens, String token, int minimum) {
    int count = Collections.frequency(tokens, token);
    h.check(
        count >= minimum,
        what + " gave " + count + " of " + token + ", not at least " + minimum + ": " + tokens);
  }

  private static void expectSame(Harness h, String what, List<String> before, List<String> after) {
    h.check(before.equals(after), what + " changed from " + before + " to " + after);
  }
}
