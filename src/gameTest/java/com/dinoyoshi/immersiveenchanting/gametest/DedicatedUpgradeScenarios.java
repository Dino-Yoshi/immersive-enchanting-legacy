package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.RemoveEnchantmentPacket;
import com.dinoyoshi.immersiveenchanting.upgrade.TierUpgrade;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.util.math.BlockPos;

/**
 * Tier upgrades on a dedicated server whose So Many Enchantments config differs from the client's.
 * The client draws the server's upgrade list, and the server refuses what the client sends outside
 * it. Every check reads the client's copy of the server's table and experience.
 */
final class DedicatedUpgradeScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String FIRE_ASPECT = "minecraft:fire_aspect";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String SMITE = "minecraft:smite";
  private static final String ADVANCED_SHARPNESS = "somanyenchantments:advancedsharpness";
  private static final String SUPREME_SHARPNESS = "somanyenchantments:supremesharpness";
  private static final String SUPREME_FIRE_ASPECT = "somanyenchantments:supremefireaspect";
  private static final String SHARPNESS_FIVE = "{ench:[{id:16s,lvl:5s}]}";
  private static final String SHARPNESS_FOUR = "{ench:[{id:16s,lvl:4s}]}";
  private static final int XP_LEVELS = 10;
  private static final int DYE_COUNT = 10;
  private static final int EMERALD_COUNT = 2;

  private DedicatedUpgradeScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "dedicated-upgrade-client-list-is-the-servers",
            DedicatedUpgradeScenarios::clientListIsTheServers),
        new Scenario(
            "dedicated-upgrade-direct-advanced-refused",
            DedicatedUpgradeScenarios::directAdvancedRefused),
        new Scenario(
            "dedicated-upgrade-wrong-tier-refused", DedicatedUpgradeScenarios::wrongTierRefused),
        new Scenario(
            "dedicated-upgrade-source-not-max-refused",
            DedicatedUpgradeScenarios::sourceNotMaxRefused),
        new Scenario(
            "dedicated-upgrade-without-book-refused",
            DedicatedUpgradeScenarios::withoutBookRefused),
        new Scenario(
            "dedicated-upgrade-buy-and-remove-falls-back",
            DedicatedUpgradeScenarios::buyAndRemoveFallsBack),
        new Scenario("dedicated-upgrade-clash-refused", DedicatedUpgradeScenarios::clashRefused),
        new Scenario("dedicated-upgrade-clash-removal", DedicatedUpgradeScenarios::clashRemoval));
  }

  /** The client's list is the server's configured list, not SME's defaults. */
  private static String clientListIsTheServers(Harness h) throws Exception {
    h.awaitUntil(
        "the client to receive the upgrade list",
        false,
        () -> UpgradeList.client().upgradeFor(SHARPNESS, 5, 5).isPresent(),
        400);
    String sharpness =
        h.onClient(
            () ->
                UpgradeList.client()
                    .upgradeFor(SHARPNESS, 5, 5)
                    .map(TierUpgrade::toId)
                    .orElse("none"));
    h.check(
        ADVANCED_SHARPNESS.equals(sharpness),
        "the client offers " + sharpness + " for Sharpness V, not Advanced Sharpness I");
    String fire =
        h.onClient(
            () ->
                UpgradeList.client()
                    .upgradeFor(FIRE_ASPECT, 2, 2)
                    .map(TierUpgrade::toId)
                    .orElse("none"));
    h.check(
        SUPREME_FIRE_ASPECT.equals(fire),
        "the client offers " + fire + " for Fire Aspect II, not Supreme Fire Aspect I");
    boolean direct =
        h.onClient(() -> UpgradeList.client().allowsDirectPurchase(ADVANCED_SHARPNESS, 0));
    h.check(!direct, "a fresh sword may buy Advanced Sharpness directly on the client");
    return "the client offers Advanced Sharpness I and Supreme Fire Aspect I, and hides Advanced"
        + " Sharpness on a fresh sword";
  }

  /** Advanced Sharpness is upgrade-only, so a fresh sword refuses it even with its book. */
  private static String directAdvancedRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 2000, ADVANCED_SHARPNESS);
    giveFresh(h);
    openWithSword(h, table);
    sendEnchant(h, ADVANCED_SHARPNESS, 1);
    EnchantScenarios.awaitRefused(h);
    checkUnchanged(h, SHARPNESS, 0, ADVANCED_SHARPNESS);
    EnchantingScenarios.closeScreen(h);
    return "a raw packet for Advanced Sharpness I on a fresh sword changes nothing and takes no cost";
  }

  /** Supreme Sharpness is upgrade-only and not the tier Sharpness V leads to. */
  private static String wrongTierRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 2020, SUPREME_SHARPNESS);
    giveEnchanted(h, SHARPNESS_FIVE, Enchantments.SHARPNESS, 5);
    openWithSword(h, table);
    sendEnchant(h, SUPREME_SHARPNESS, 1);
    EnchantScenarios.awaitRefused(h);
    checkUnchanged(h, SHARPNESS, 5, SUPREME_SHARPNESS);
    EnchantingScenarios.closeScreen(h);
    return "a raw packet for Supreme Sharpness I on Sharpness V changes nothing and takes no cost";
  }

  /** Advanced Sharpness I on Sharpness IV is refused: its source is not at max level. */
  private static String sourceNotMaxRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 2040, ADVANCED_SHARPNESS);
    giveEnchanted(h, SHARPNESS_FOUR, Enchantments.SHARPNESS, 4);
    openWithSword(h, table);
    sendEnchant(h, ADVANCED_SHARPNESS, 1);
    EnchantScenarios.awaitRefused(h);
    checkUnchanged(h, SHARPNESS, 4, ADVANCED_SHARPNESS);
    EnchantingScenarios.closeScreen(h);
    return "a raw packet for Advanced Sharpness I on Sharpness IV changes nothing and takes no cost";
  }

  /** Advanced Sharpness I on Sharpness V is refused when its book is not on the shelves. */
  private static String withoutBookRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 2060);
    giveEnchanted(h, SHARPNESS_FIVE, Enchantments.SHARPNESS, 5);
    openWithSword(h, table);
    sendEnchant(h, ADVANCED_SHARPNESS, 1);
    EnchantScenarios.awaitRefused(h);
    checkUnchanged(h, SHARPNESS, 5, ADVANCED_SHARPNESS);
    EnchantingScenarios.closeScreen(h);
    return "Advanced Sharpness I on Sharpness V without its book changes nothing and takes no cost";
  }

  /** The valid upgrade is bought from the server's list, then removal drops back to Sharpness V. */
  private static String buyAndRemoveFallsBack(Harness h) throws Exception {
    BlockPos table = setUp(h, 2080, ADVANCED_SHARPNESS);
    giveEnchanted(h, SHARPNESS_FIVE, Enchantments.SHARPNESS, 5);
    openWithSword(h, table);
    EnchantScenarios.awaitNode(h, SHARPNESS, 6);
    EnchantScenarios.clickNode(h, SHARPNESS, 6);
    EnchantScenarios.awaitClientEnchant(
        h, EnchantingScenarios.enchantmentOf(ADVANCED_SHARPNESS), 1);
    h.check(clientLevel(h, Enchantments.SHARPNESS) == 0, "Sharpness V is still on the sword");
    h.check(clientCount(h, EnchantScenarios::cost) == 1, "the emerald count is not 1 after buying");
    h.check(clientCount(h, EnchantScenarios::fuel) == DYE_COUNT - 1, "lapis was not taken once");
    h.check(clientXp(h) == XP_LEVELS, "experience changed on buying");

    sendRemove(h, ADVANCED_SHARPNESS);
    EnchantScenarios.awaitClientEnchant(h, Enchantments.SHARPNESS, 5);
    h.check(
        clientLevel(h, EnchantingScenarios.enchantmentOf(ADVANCED_SHARPNESS)) == 0,
        "Advanced Sharpness is still on the sword after removal");
    EnchantingScenarios.closeScreen(h);
    return "Advanced Sharpness I is bought for 1 emerald and 1 lapis, and removing it leaves"
        + " Sharpness V";
  }

  /**
   * Advanced Sharpness I would clash with the Supreme Sharpness I on the sword, so it is refused.
   */
  private static String clashRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 2100, ADVANCED_SHARPNESS);
    int supreme =
        h.onClient(
            () ->
                Enchantment.getEnchantmentID(EnchantingScenarios.enchantmentOf(SUPREME_SHARPNESS)));
    giveEnchanted(
        h, "{ench:[{id:16s,lvl:5s},{id:" + supreme + "s,lvl:1s}]}", Enchantments.SHARPNESS, 5);
    openWithSword(h, table);
    sendEnchant(h, ADVANCED_SHARPNESS, 1);
    EnchantScenarios.awaitRefused(h);
    checkUnchanged(h, SHARPNESS, 5, ADVANCED_SHARPNESS);
    EnchantingScenarios.closeScreen(h);
    return "a raw packet for Advanced Sharpness I beside Supreme Sharpness I changes nothing";
  }

  /**
   * Removing Advanced Sharpness I beside Smite V sent raw leaves Smite V and no Sharpness, as the
   * server's removal rule says.
   */
  private static String clashRemoval(Harness h) throws Exception {
    BlockPos table = setUp(h, 2120, ADVANCED_SHARPNESS);
    int advanced = enchantmentId(h, ADVANCED_SHARPNESS);
    int smite = enchantmentId(h, SMITE);
    giveEnchanted(
        h,
        "{ench:[{id:" + advanced + "s,lvl:1s},{id:" + smite + "s,lvl:5s}]}",
        EnchantingScenarios.enchantmentOf(ADVANCED_SHARPNESS),
        1);
    openWithSword(h, table);
    sendRemove(h, ADVANCED_SHARPNESS);
    EnchantScenarios.awaitClientEnchant(
        h, EnchantingScenarios.enchantmentOf(ADVANCED_SHARPNESS), 0);
    h.check(clientLevel(h, Enchantments.SHARPNESS) == 0, "Sharpness came back beside Smite V");
    h.check(clientLevel(h, Enchantments.SMITE) == 5, "Smite V was changed");
    EnchantingScenarios.closeScreen(h);
    return "a raw removal of Advanced Sharpness I beside Smite V leaves Smite V and no Sharpness";
  }

  // Setup.

  /**
   * A table with a shelf of Sharpness and Unbreaking, the extra books after them, and the player at
   * 10 levels with lapis and emeralds to spend.
   */
  private static BlockPos setUp(Harness h, int x, String... extraBooks) throws Exception {
    BlockPos table = new BlockPos(x, 4, 0);
    BlockPos shelf = new BlockPos(x + 2, 4, 0);
    BlockPos empty = new BlockPos(x, 4, -2);
    h.teleport(x + 0.5, 4, 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    Scenarios.placeShelf(h, shelf);
    DedicatedScenarios.insertBook(h, shelf, 0, EnchantingScenarios.enchantmentOf(SHARPNESS));
    DedicatedScenarios.insertBook(h, shelf, 1, EnchantingScenarios.enchantmentOf(UNBREAKING));
    for (int i = 0; i < extraBooks.length; i++) {
      DedicatedScenarios.insertBook(
          h, shelf, 2 + i, EnchantingScenarios.enchantmentOf(extraBooks[i]));
    }
    Scenarios.placeShelf(h, empty);
    DedicatedScenarios.resetPlayer(h, XP_LEVELS);
    EnchantScenarios.give(h, "minecraft:dye", Items.DYE, 4, DYE_COUNT);
    EnchantScenarios.give(h, "minecraft:emerald", Items.EMERALD, 0, EMERALD_COUNT);
    return table;
  }

  /** The numeric id the server writes into the item's NBT, read on the client. */
  private static int enchantmentId(Harness h, String id) throws Exception {
    return h.onClient(() -> Enchantment.getEnchantmentID(EnchantingScenarios.enchantmentOf(id)));
  }

  private static void giveFresh(Harness h) throws Exception {
    EnchantScenarios.give(h, "minecraft:diamond_sword", Items.DIAMOND_SWORD, 0, 1);
  }

  private static void giveEnchanted(Harness h, String nbt, Enchantment enchantment, int level)
      throws Exception {
    RemovalScenarios.giveEnchanted(
        h, "minecraft:diamond_sword", nbt, Items.DIAMOND_SWORD, enchantment, level);
  }

  /**
   * Opens the table with the sword in the tool slot, lapis in the fuel and emeralds in the cost.
   */
  private static void openWithSword(Harness h, BlockPos table) throws Exception {
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.moveToTable(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.moveToTable(h, Items.DYE, 4, EnchantScenarios::fuel);
    EnchantScenarios.moveToTable(h, Items.EMERALD, 0, EnchantScenarios::cost);
    h.awaitUntil(
        "the table to hold the sword, lapis and emeralds",
        false,
        () -> {
          EnchantingTableMenu menu = EnchantScenarios.clientMenu();
          return menu != null
              && menu.getToolSlot().getStack().getItem() == Items.DIAMOND_SWORD
              && menu.getFuelSlot().getStack().getCount() == DYE_COUNT
              && menu.getCostSlot().getStack().getCount() == EMERALD_COUNT;
        },
        200);
  }

  // Packets, as a client sends them.

  private static void sendEnchant(Harness h, String enchantmentId, int level) throws Exception {
    h.onClient(
        () -> {
          ModPackets.sendToServer(new EnchantPacket(enchantmentId, level));
          return null;
        });
  }

  private static void sendRemove(Harness h, String enchantmentId) throws Exception {
    h.onClient(
        () -> {
          ModPackets.sendToServer(new RemoveEnchantmentPacket(enchantmentId));
          return null;
        });
  }

  // Observation. These run on the client thread.

  /** Checks the sword keeps its source at its level, the target is absent, and nothing was paid. */
  private static void checkUnchanged(Harness h, String sourceId, int sourceLevel, String targetId)
      throws Exception {
    int source = clientLevel(h, EnchantingScenarios.enchantmentOf(sourceId));
    h.check(source == sourceLevel, sourceId + " is " + source + ", not " + sourceLevel);
    int target = clientLevel(h, EnchantingScenarios.enchantmentOf(targetId));
    h.check(target == 0, targetId + " was added to the sword");
    int fuel = clientCount(h, EnchantScenarios::fuel);
    h.check(fuel == DYE_COUNT, "lapis is " + fuel + ", not " + DYE_COUNT);
    int cost = clientCount(h, EnchantScenarios::cost);
    h.check(cost == EMERALD_COUNT, "emeralds are " + cost + ", not " + EMERALD_COUNT);
    int xp = clientXp(h);
    h.check(xp == XP_LEVELS, "experience is " + xp + ", not " + XP_LEVELS);
  }

  private static int clientLevel(Harness h, Enchantment enchantment) throws Exception {
    return h.onClient(
        () ->
            EnchantmentUtil.getEnchantmentLevel(
                EnchantScenarios.clientMenu().getToolSlot().getStack(), enchantment));
  }

  private static int clientCount(Harness h, Function<EnchantingTableMenu, Slot> slot)
      throws Exception {
    return h.onClient(() -> slot.apply(EnchantScenarios.clientMenu()).getStack().getCount());
  }

  private static int clientXp(Harness h) throws Exception {
    return h.onClient(() -> Minecraft.getMinecraft().player.experienceLevel);
  }
}
