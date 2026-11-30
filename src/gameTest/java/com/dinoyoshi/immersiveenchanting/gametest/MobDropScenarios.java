package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/**
 * Scenarios for the books another mod adds to a mob's drops, and for the drops that must stay as
 * they are. The dedicated server runs them through {@link MobDropCommand}, one mode at a time in
 * one process, with the test listener registered only while a scenario needs it.
 */
final class MobDropScenarios {

  private static final String REPLY = MobDropCommand.REPLY;
  private static final String ZOMBIE = "minecraft:zombie";
  private static final String SILVERFISH = "minecraft:silverfish";
  private static final String VANILLA_ID = "minecraft:enchanted_book";
  private static final String CARRIED = VANILLA_ID + "=minecraft:sharpness@2+minecraft:looting@1";
  private static final String ADDED =
      VANILLA_ID + "=minecraft:sharpness@2+minecraft:looting@1+minecraft:unbreaking@3";
  private static final String ANCIENT = "immersiveenchanting:ancient_book=";
  private static final String ANCIENT_SHARPNESS = ANCIENT + "minecraft:sharpness";
  private static final String ANCIENT_LOOTING = ANCIENT + "minecraft:looting";
  private static final String ANCIENT_UNBREAKING = ANCIENT + "minecraft:unbreaking";
  private static final List<String> MODES = Arrays.asList("REPLACE", "REMOVE", "KEEP");
  private static final String STRONGHOLD_LIBRARY = "minecraft:chests/stronghold_library";
  private static final int CHEST_ROLLS = 200;

  private MobDropScenarios() {}

  static List<Scenario> dedicated() {
    return Arrays.asList(
        new Scenario("mob-drops-added-book-follows-mode", MobDropScenarios::addedBookFollowsMode),
        new Scenario("mob-drops-added-ancient-book-left", MobDropScenarios::addedAncientBookLeft),
        new Scenario("mob-drops-carried-book-unchanged", MobDropScenarios::carriedBookUnchanged),
        new Scenario(
            "mob-drops-carried-and-added-books-together",
            MobDropScenarios::carriedAndAddedTogether),
        new Scenario(
            "mob-drops-chested-animal-contents-unchanged",
            MobDropScenarios::chestedAnimalUnchanged),
        new Scenario("mob-drops-dead-player-book-unchanged", MobDropScenarios::playerBookUnchanged),
        new Scenario("mob-drops-no-listener-changes-nothing", MobDropScenarios::noListener));
  }

  /** Runs in the game launch with no So Many Enchantments, in the integrated server. */
  static List<Scenario> noSme() {
    return Arrays.asList(
        new Scenario("mob-drops-chest-and-mob-no-sme", MobDropScenarios::chestAndMob));
  }

  private static String addedBookFollowsMode(Harness h) throws Exception {
    setListener(h, "book");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> drops = drops(h, "ietestdrops mob " + ZOMBIE + " 2000 4 0");
        String what = "the added book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, drops, ADDED, "KEEP".equals(mode) ? 1 : 0);
        expectCount(h, what, drops, ANCIENT_SHARPNESS, "REPLACE".equals(mode) ? 1 : 0);
        expectCount(h, what, drops, ANCIENT_LOOTING, "REPLACE".equals(mode) ? 1 : 0);
        expectCount(h, what, drops, ANCIENT_UNBREAKING, "REPLACE".equals(mode) ? 1 : 0);
        h.check(ancientCount(drops) == ("REPLACE".equals(mode) ? 3 : 0), what + " gave " + drops);
      }
    } finally {
      setListener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "an added enchanted book gives one Ancient Book per enchantment in replace mode,"
        + " nothing in remove mode, and stays vanilla in keep mode";
  }

  private static String addedAncientBookLeft(Harness h) throws Exception {
    setListener(h, "ancient");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> drops = drops(h, "ietestdrops mob " + ZOMBIE + " 2000 4 0");
        String what = "the added Ancient Book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, drops, ANCIENT_SHARPNESS, 1);
        expectCount(h, what, drops, ADDED, 0);
        h.check(ancientCount(drops) == 1, what + " gave " + drops);
      }
    } finally {
      setListener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "an added Ancient Book is left as it is in every mode";
  }

  private static String carriedBookUnchanged(Harness h) throws Exception {
    setListener(h, "none");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> drops = drops(h, "ietestdrops carried " + ZOMBIE + " 2000 4 0");
        String what = "the carried book in " + mode.toLowerCase() + " mode";
        expectCount(h, what, drops, CARRIED, 1);
        h.check(ancientCount(drops) == 0, what + " gave Ancient Books: " + drops);
      }
    } finally {
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a book a mob carried drops unchanged in every mode";
  }

  private static String carriedAndAddedTogether(Harness h) throws Exception {
    setListener(h, "book");
    try {
      DedicatedScenarios.setLootMode(h, "REPLACE");
      List<String> replaced = drops(h, "ietestdrops carried " + ZOMBIE + " 2000 4 0");
      expectCount(h, "the carried book in replace mode", replaced, CARRIED, 1);
      expectCount(h, "the added book in replace mode", replaced, ANCIENT_SHARPNESS, 1);
      expectCount(h, "the added book in replace mode", replaced, ADDED, 0);
      h.check(ancientCount(replaced) == 3, "replace mode gave " + replaced);

      DedicatedScenarios.setLootMode(h, "KEEP");
      List<String> kept = drops(h, "ietestdrops carried " + ZOMBIE + " 2000 4 0");
      expectCount(h, "the carried book in keep mode", kept, CARRIED, 1);
      expectCount(h, "the added book in keep mode", kept, ADDED, 1);
      h.check(ancientCount(kept) == 0, "keep mode gave Ancient Books: " + kept);
    } finally {
      setListener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a carried book stays while an added book follows the mode";
  }

  private static String chestedAnimalUnchanged(Harness h) throws Exception {
    setListener(h, "book");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        for (String animal : Arrays.asList("donkey", "llama")) {
          List<String> drops = drops(h, "ietestdrops animal " + animal + " 2010 4 0");
          String what = "the " + animal + " chest in " + mode.toLowerCase() + " mode";
          expectCount(h, what, drops, CARRIED, 1);
          expectCount(h, what, drops, ADDED, "KEEP".equals(mode) ? 1 : 0);
          h.check(ancientCount(drops) == ("REPLACE".equals(mode) ? 3 : 0), what + " gave " + drops);
        }
      }
    } finally {
      setListener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a chested donkey's and llama's book drops unchanged in every mode";
  }

  private static String playerBookUnchanged(Harness h) throws Exception {
    setListener(h, "book");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        h.holdOnServer(MobDropCommand.carriedBook());
        List<String> drops = drops(h, "ietestdrops player " + h.clientPlayerName());
        String what = "the dead player's drops in " + mode.toLowerCase() + " mode";
        expectCount(h, what, drops, CARRIED, 1);
        expectCount(h, what, drops, ADDED, 1);
        h.check(ancientCount(drops) == 0, what + " gave Ancient Books: " + drops);
        h.holdOnServer(MobDropCommand.carriedBook());
      }
    } finally {
      setListener(h, "none");
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "a dead player's book drops unchanged, even when a listener adds one to the drops";
  }

  private static String noListener(Harness h) throws Exception {
    setListener(h, "none");
    try {
      for (String mode : MODES) {
        DedicatedScenarios.setLootMode(h, mode);
        List<String> silverfish = drops(h, "ietestdrops mob " + SILVERFISH + " 2000 4 0");
        h.check(silverfish.isEmpty(), "a silverfish with no drop table dropped " + silverfish);
        List<String> zombie = drops(h, "ietestdrops mob " + ZOMBIE + " 2000 4 0");
        h.check(
            zombie.stream()
                .noneMatch(token -> token.startsWith(VANILLA_ID) || token.startsWith(ANCIENT)),
            "a zombie with no listener dropped a book in " + mode + " mode: " + zombie);
      }
    } finally {
      DedicatedScenarios.setLootMode(h, "REPLACE");
    }
    return "with no listener, the drops are the mob's own, in every mode";
  }

  /**
   * In the no-SME launch, a chest rolled from a loot table and a mob's added book, in the
   * integrated server: replace mode gives Ancient Books, and no vanilla book reaches the chest.
   */
  private static String chestAndMob(Harness h) throws Exception {
    BlockPos chestPos = new BlockPos(0, 4, -26);
    h.onServer(
        () -> {
          Harness.world().setBlockState(chestPos, Blocks.CHEST.getDefaultState());
          ServerConfig.loot.enchantedBookLootMode = ServerConfig.EnchantedBookLootMode.REPLACE;
          MobDropCommand.setListener(MobDropCommand.Listener.BOOK);
          return null;
        });
    try {
      List<ItemStack> mob =
          h.onServer(
              () -> MobDropCommand.killSpawned(Harness.world(), new EntityZombie(Harness.world())));
      long mobAncient =
          mob.stream().filter(stack -> stack.getItem() == ModItems.ANCIENT_BOOK).count();
      h.check(mobAncient == 3, "the mob's added book gave " + mobAncient + " Ancient Books");
      h.check(
          mob.stream().noneMatch(stack -> stack.getItem() == Items.ENCHANTED_BOOK),
          "a vanilla book reached the mob drops");

      List<ItemStack> chest = h.onServer(() -> rollChest(chestPos));
      long chestAncient =
          chest.stream().filter(stack -> stack.getItem() == ModItems.ANCIENT_BOOK).count();
      h.check(chestAncient > 0, "no Ancient Book in " + CHEST_ROLLS + " chest rolls");
      h.check(
          chest.stream().noneMatch(stack -> stack.getItem() == Items.ENCHANTED_BOOK),
          "a vanilla book reached a chest rolled from a loot table");
    } finally {
      h.onServer(
          () -> {
            MobDropCommand.setListener(MobDropCommand.Listener.NONE);
            ServerConfig.loot.enchantedBookLootMode = ServerConfig.EnchantedBookLootMode.REPLACE;
            return null;
          });
    }
    return "a chest from a loot table and a mob's added book follow replace mode in the no-SME launch";
  }

  /** Rolls the stronghold library table into one chest, many times, and returns every stack. */
  private static List<ItemStack> rollChest(BlockPos pos) {
    WorldServer world = Harness.world();
    TileEntityChest chest = (TileEntityChest) world.getTileEntity(pos);
    List<ItemStack> stacks = new ArrayList<>();
    for (int i = 0; i < CHEST_ROLLS; i++) {
      chest.setLootTable(new ResourceLocation(STRONGHOLD_LIBRARY), LootCommand.sampleSeed(1L, i));
      chest.fillWithLoot(null);
      for (int slot = 0; slot < chest.getSizeInventory(); slot++) {
        stacks.add(chest.getStackInSlot(slot));
      }
      chest.clear();
    }
    return stacks;
  }

  private static void setListener(Harness h, String kind) throws Exception {
    DedicatedScenarios.reply(h, "ietestdrops listener " + kind, REPLY);
  }

  private static List<String> drops(Harness h, String command) throws Exception {
    return DedicatedScenarios.reply(h, command, REPLY);
  }

  private static long ancientCount(List<String> tokens) {
    return tokens.stream().filter(token -> token.startsWith(ANCIENT)).count();
  }

  private static void expectCount(
      Harness h, String what, List<String> tokens, String token, int expected) {
    int count = Collections.frequency(tokens, token);
    h.check(count == expected, what + ": " + token + " x" + expected + " expected, got " + tokens);
  }
}
