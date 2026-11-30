package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

/**
 * Scenarios for which enchantments the table offers, from the bookshelves and the server config.
 */
final class EnchantingScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String KNOCKBACK = "minecraft:knockback";
  private static final int SETTLE_TICKS = 40;

  private EnchantingScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("available-enchantments", EnchantingScenarios::availableEnchantments),
        new Scenario("shelf-out-of-range", EnchantingScenarios::shelfOutOfRange),
        new Scenario("plain-bookshelf-unlocks-nothing", EnchantingScenarios::plainBookshelf),
        new Scenario("client-registry-synced", EnchantingScenarios::clientRegistrySynced),
        new Scenario("ancient-book-requirement-off", EnchantingScenarios::requirementOff));
  }

  /**
   * Sharpness I and Unbreaking I in a shelf two blocks away are offered, and an empty shelf adds
   * nothing.
   */
  private static String availableEnchantments(Harness h) throws Exception {
    BlockPos table = new BlockPos(100, 4, 0);
    BlockPos shelf = new BlockPos(102, 4, 0);
    BlockPos empty = new BlockPos(100, 4, -2);
    placeTable(h, table);
    Scenarios.placeShelf(h, shelf);
    insertBook(h, shelf, 0, SHARPNESS);
    insertBook(h, shelf, 1, UNBREAKING);
    Scenarios.placeShelf(h, empty);

    openTable(h, table);
    awaitAvailable(h, SHARPNESS, UNBREAKING);
    h.screenshot("available-enchantments");
    closeScreen(h);
    return "the table offers exactly Sharpness and Unbreaking from the shelf in range";
  }

  /** A shelf five blocks away contributes nothing. */
  private static String shelfOutOfRange(Harness h) throws Exception {
    BlockPos table = new BlockPos(120, 4, 0);
    BlockPos shelf = new BlockPos(125, 4, 0);
    placeTable(h, table);
    Scenarios.placeShelf(h, shelf);
    insertBook(h, shelf, 0, SHARPNESS);

    openTable(h, table);
    awaitNothingAvailable(h);
    closeScreen(h);
    return "a shelf five blocks away unlocks nothing";
  }

  /** A vanilla bookshelf next to the table unlocks nothing. */
  private static String plainBookshelf(Harness h) throws Exception {
    BlockPos table = new BlockPos(108, 4, 0);
    placeTable(h, table);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table.west(2), Blocks.BOOKSHELF.getDefaultState());

    openTable(h, table);
    awaitNothingAvailable(h);
    closeScreen(h);
    return "a vanilla bookshelf two blocks away unlocks nothing";
  }

  /** The client copy of the registry holds the server's resolved costs, overrides and fuel. */
  private static String clientRegistrySynced(Harness h) throws Exception {
    h.awaitUntil(
        "the client to receive the cost registry",
        false,
        () -> CostRegistry.client().isRegistered(CostRegistry.ENCHANTING_FUELS),
        400);
    String sharpness =
        h.onClient(() -> Scenarios.describeLevelOne(CostRegistry.client(), SHARPNESS));
    h.check(
        sharpness.equals("minecraft:cactus x1"), "the client sharpness level 1 costs " + sharpness);
    String knockback =
        h.onClient(() -> Scenarios.describeLevelOne(CostRegistry.client(), KNOCKBACK));
    h.check(
        knockback.equals("minecraft:clay_ball x3"),
        "the client knockback level 1 costs " + knockback + ", not the override");
    String fuel =
        h.onClient(
            () ->
                CostRegistry.client()
                    .get(CostRegistry.ENCHANTING_FUELS)
                    .levelCosts()
                    .getLevel(1)
                    .costs()
                    .get(0)
                    .itemCost()
                    .tag());
    h.check("gemLapis".equals(fuel), "the client fuel level 1 is " + fuel);
    return "the client registry has sharpness, the knockback override and the fuel entry";
  }

  /** With the requirement off, the table offers every enchantment in the game, as upstream does. */
  private static String requirementOff(Harness h) throws Exception {
    BlockPos table = new BlockPos(112, 4, 0);
    placeTable(h, table);
    Set<String> all =
        h.onServer(
            () -> {
              Set<String> ids = new HashSet<>();
              for (Enchantment enchantment : Enchantment.REGISTRY) {
                ids.add(enchantment.getRegistryName().toString());
              }
              return ids;
            });

    h.onServer(
        () -> {
          ServerConfig.enchantingtable.disableAncientBookRequirement = true;
          ServerConfig.loot.enchantedBookLootMode = ServerConfig.EnchantedBookLootMode.KEEP;
          return null;
        });
    try {
      openTable(h, table);
      h.awaitUntil(
          "the table to offer every enchantment",
          false,
          () -> new HashSet<>(availableOnClient()).equals(all),
          200);
      closeScreen(h);
    } finally {
      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = false;
            ServerConfig.loot.enchantedBookLootMode = ServerConfig.EnchantedBookLootMode.REPLACE;
            return null;
          });
    }
    return "with the requirement off the table offers all " + all.size() + " enchantments";
  }

  // Setup and clicking.

  /** Walks next to the table, so the client has its chunk, then sets the table block. */
  private static void placeTable(Harness h, BlockPos table) throws Exception {
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
  }

  /** Puts a named Ancient Book in a slot of a shelf by right-clicking it, as a player does. */
  static void insertBook(Harness h, BlockPos shelf, int slot, String enchantment) throws Exception {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantmentOf(enchantment));
    h.holdOnServer(book);
    h.check(
        Scenarios.useSlot(h, shelf, slot) == EnumActionResult.SUCCESS,
        "the shelf refused " + enchantment);
    Scenarios.awaitHeldCount(h, 0);
  }

  static Enchantment enchantmentOf(String id) {
    return Enchantment.REGISTRY.getObject(new ResourceLocation(id));
  }

  /** Walks next to the table and right-clicks it, and waits for the mod's screen. */
  static void openTable(Harness h, BlockPos table) throws Exception {
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    EnumActionResult result = h.rightClick(table, EnumFacing.UP, 0.5, 1.0, 0.5);
    h.check(result == EnumActionResult.SUCCESS, "the right-click was not handled: " + result);
    h.awaitUntil(
        "the table screen to open",
        false,
        () -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen,
        200);
  }

  static void closeScreen(Harness h) throws Exception {
    h.onClient(
        () -> {
          Minecraft.getMinecraft().player.closeScreen();
          return null;
        });
    h.awaitUntil(
        "the table screen to close",
        false,
        () -> !(Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        200);
  }

  // Observation.

  private static void awaitAvailable(Harness h, String... expected) throws Exception {
    Set<String> wanted = new HashSet<>(Arrays.asList(expected));
    h.awaitUntil(
        "the table to offer " + wanted,
        false,
        () -> new HashSet<>(availableOnClient()).equals(wanted),
        200);
  }

  private static void awaitNothingAvailable(Harness h) throws Exception {
    h.awaitTicks(SETTLE_TICKS);
    h.check(
        h.onClient(() -> availableOnClient().isEmpty()),
        "the table offers " + h.onClient(() -> availableOnClient()));
  }

  private static List<String> availableOnClient() {
    Container menu = Minecraft.getMinecraft().player.openContainer;
    return menu instanceof EnchantingTableMenu
        ? ((EnchantingTableMenu) menu).getAvailableEnchantments()
        : Collections.<String>emptyList();
  }
}
