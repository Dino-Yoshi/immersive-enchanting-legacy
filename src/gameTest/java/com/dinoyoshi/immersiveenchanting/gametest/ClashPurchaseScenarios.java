package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.networking.EnchantPacket;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;

/** Normal purchases that would clash with the tool's enchantments, in launch NO_SME. */
final class ClashPurchaseScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final Item IRON_BLOCK = Item.getItemFromBlock(Blocks.IRON_BLOCK);
  private static final int XP_LEVELS = 10;

  private ClashPurchaseScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("clash-purchase-refused", ClashPurchaseScenarios::refused),
        new Scenario("clash-purchase-book-allowed", ClashPurchaseScenarios::bookAllowed),
        new Scenario("clash-purchase-unaffected", ClashPurchaseScenarios::unaffected));
  }

  /** Smite on a sword with Sharpness is refused, and nothing is taken or changed. */
  private static String refused(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3600, SMITE);
    UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SHARPNESS, 1));
    EnchantScenarios.give(h, "minecraft:bone", Items.BONE, 0, 2);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, Items.BONE, 0, EnchantScenarios::cost);

    UpgradeScenarios.refusePurchase(h, SMITE, 1);

    h.check(serverLevel(h, Enchantments.SMITE) == 0, "smite was applied");
    h.check(serverLevel(h, Enchantments.SHARPNESS) == 1, "sharpness changed");
    h.check(EnchantScenarios.fuelCount(h) == 10, "lapis is " + EnchantScenarios.fuelCount(h));
    h.check(EnchantScenarios.costCount(h) == 2, "bones are " + EnchantScenarios.costCount(h));
    h.check(EnchantScenarios.experience(h) == XP_LEVELS, "experience changed");
    EnchantingScenarios.closeScreen(h);
    return "Smite on a Sharpness sword is refused with nothing consumed";
  }

  /** Smite on a book holding Sharpness is bought: the book is exempt from the clash rule. */
  private static String bookAllowed(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3620, SMITE);
    UpgradeScenarios.giveItem(
        h, "minecraft:enchanted_book", Items.ENCHANTED_BOOK, UpgradeScenarios.sword(SHARPNESS, 1));
    EnchantScenarios.give(h, "minecraft:bone", Items.BONE, 0, 2);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.ENCHANTED_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, Items.BONE, 0, EnchantScenarios::cost);

    sendPurchase(h, SMITE, 1);
    EnchantScenarios.awaitServerEnchant(h, Enchantments.SMITE, 1);

    h.check(EnchantScenarios.costCount(h) == 1, "bones are " + EnchantScenarios.costCount(h));
    h.check(serverLevel(h, Enchantments.SHARPNESS) == 1, "sharpness was removed");
    EnchantingScenarios.closeScreen(h);
    return "Smite I was bought onto a book that holds Sharpness I";
  }

  /** The next level of an owned enchantment and a non-clashing new one both go through. */
  private static String unaffected(Harness h) throws Exception {
    BlockPos table = EnchantScenarios.setUp(h, 3640);
    UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SHARPNESS, 1));
    EnchantScenarios.give(h, "minecraft:flint", Items.FLINT, 0, 2);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, Items.FLINT, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitClientEnchant(h, Enchantments.SHARPNESS, 1);

    sendPurchase(h, SHARPNESS, 2);
    EnchantScenarios.awaitServerEnchant(h, Enchantments.SHARPNESS, 2);
    EnchantingScenarios.closeScreen(h);

    table = EnchantScenarios.setUp(h, 3660);
    UpgradeScenarios.giveSword(h, UpgradeScenarios.sword(SHARPNESS, 1));
    EnchantScenarios.give(h, "minecraft:iron_block", IRON_BLOCK, 0, 1);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, Items.DIAMOND_SWORD, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.load(h, IRON_BLOCK, 0, EnchantScenarios::cost);
    EnchantScenarios.awaitClientEnchant(h, Enchantments.SHARPNESS, 1);

    sendPurchase(h, UNBREAKING, 1);
    EnchantScenarios.awaitServerEnchant(h, Enchantments.UNBREAKING, 1);

    h.check(serverLevel(h, Enchantments.SHARPNESS) == 1, "sharpness was removed");
    EnchantingScenarios.closeScreen(h);
    return "Sharpness II and a non-clashing Unbreaking I were both bought";
  }

  private static void sendPurchase(Harness h, String enchantmentId, int level) throws Exception {
    h.onClient(
        () -> {
          ModPackets.sendToServer(new EnchantPacket(enchantmentId, level));
          return null;
        });
  }

  private static int serverLevel(Harness h, Enchantment enchantment) throws Exception {
    return h.onServer(
        () ->
            EnchantmentUtil.getEnchantmentLevel(
                EnchantScenarios.serverMenu(h).getToolSlot().getStack(), enchantment));
  }
}
