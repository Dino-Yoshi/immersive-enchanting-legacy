package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostHolder;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.ItemCost;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraftforge.fml.common.Loader;

/** The scenario list. */
final class Scenarios {

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String SHARPNESS_BOOK = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final String REPLICATED_UNBREAKING_BOOK =
      "{StoredEnchantments:[{id:34s,lvl:1s}],\"immersiveenchanting:replicated\":1b}";

  private Scenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("smoke", Scenarios::smoke),
        new Scenario("ancient-book-tooltip", Scenarios::ancientBookTooltip),
        new Scenario("cost-override", Scenarios::costOverride));
  }

  /** The world loads, the player is in survival, and the mod is present. */
  private static String smoke(Harness h) throws Exception {
    h.check(Loader.isModLoaded(ImmersiveEnchanting.MODID), "the mod is not loaded");
    h.check(!h.clientInCreativeMode(), "the client player is in creative mode");
    GameType type = h.serverGameType();
    h.check(type == GameType.SURVIVAL, "the server game type is " + type);
    h.screenshot("smoke");
    return "survival world with " + ImmersiveEnchanting.MODID + " loaded";
  }

  /** Books from /give show upstream's tooltip lines, and the added-by line follows the config. */
  private static String ancientBookTooltip(Harness h) throws Exception {
    String player = h.clientPlayerName();
    h.runServerCommand("give " + player + " " + ANCIENT_BOOK + " 1 0 " + SHARPNESS_BOOK);
    h.runServerCommand(
        "give " + player + " " + ANCIENT_BOOK + " 1 0 " + REPLICATED_UNBREAKING_BOOK);

    h.check(
        h.onServer(() -> serverBooks(h.serverPlayer().inventory.mainInventory)).size() >= 2,
        "the server did not give two Ancient Books");
    h.awaitUntil(
        "the books to reach the client",
        false,
        () -> clientBookSlot(false) >= 0 && clientBookSlot(true) >= 0,
        200);

    int sharpnessSlot = h.onClient(() -> clientBookSlot(false));
    h.check(
        sharpnessSlot < 9, "the Sharpness book is in slot " + sharpnessSlot + ", not the hotbar");
    int replicatedSlot = h.onClient(() -> clientBookSlot(true));

    List<String> sharpness =
        h.onClient(
            () -> tooltip(Minecraft.getMinecraft().player.inventory.getStackInSlot(sharpnessSlot)));
    List<String> replicated =
        h.onClient(
            () ->
                tooltip(Minecraft.getMinecraft().player.inventory.getStackInSlot(replicatedSlot)));

    h.check(
        hasLine(sharpness, TextFormatting.GOLD, "Knowledge of Sharpness"),
        "no gold Knowledge of Sharpness line in " + sharpness);
    h.check(!hasText(sharpness, "Sharpness I"), "a vanilla Sharpness line is shown: " + sharpness);
    h.check(!hasText(sharpness, "Replicated"), "a plain book is marked Replicated: " + sharpness);
    h.check(
        hasLine(replicated, TextFormatting.GOLD, "Knowledge of Unbreaking"),
        "no gold Knowledge of Unbreaking line in " + replicated);
    h.check(
        hasLine(replicated, TextFormatting.GRAY, "Replicated"),
        "no gray Replicated line in " + replicated);
    h.check(!hasText(sharpness, "Added by"), "an added-by line shows with the config off");

    h.onClient(
        () -> {
          ClientConfig.showAddedByTooltip = true;
          return null;
        });
    List<String> withAddedBy;
    try {
      withAddedBy =
          h.onClient(
              () ->
                  tooltip(Minecraft.getMinecraft().player.inventory.getStackInSlot(sharpnessSlot)));
    } finally {
      h.onClient(
          () -> {
            ClientConfig.showAddedByTooltip = false;
            return null;
          });
    }
    h.check(
        hasLine(withAddedBy, TextFormatting.BLUE, "Added by Minecraft"),
        "no blue Added by Minecraft line in " + withAddedBy);

    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          mc.displayGuiScreen(new GuiInventory(mc.player));
          return null;
        });
    h.screenshot("ancient-book-tooltip");
    h.onClient(
        () -> {
          Minecraft.getMinecraft().displayGuiScreen(null);
          return null;
        });
    return "Knowledge of Sharpness, Replicated and Added by lines as upstream";
  }

  /** Slot of the first client-side Ancient Book that is, or is not, replicated; -1 if none. */
  private static int clientBookSlot(boolean replicated) {
    NonNullList<ItemStack> inventory = Minecraft.getMinecraft().player.inventory.mainInventory;
    for (int slot = 0; slot < inventory.size(); slot++) {
      ItemStack stack = inventory.get(slot);
      if (stack.getItem() == ModItems.ANCIENT_BOOK
          && EnchantmentUtil.isReplicated(stack) == replicated) {
        return slot;
      }
    }
    return -1;
  }

  private static List<ItemStack> serverBooks(NonNullList<ItemStack> inventory) {
    List<ItemStack> books = new ArrayList<>();
    for (ItemStack stack : inventory) {
      if (stack.getItem() == ModItems.ANCIENT_BOOK) {
        books.add(stack);
      }
    }
    return books;
  }

  private static List<String> tooltip(ItemStack stack) {
    return stack.getTooltip(Minecraft.getMinecraft().player, ITooltipFlag.TooltipFlags.NORMAL);
  }

  /** A line whose text is exactly the given text and whose colour is the given code. */
  private static boolean hasLine(List<String> lines, TextFormatting color, String text) {
    for (String line : lines) {
      if (line.startsWith(color.toString()) && stripped(line).equals(text)) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasText(List<String> lines, String text) {
    for (String line : lines) {
      if (stripped(line).equals(text) || stripped(line).contains(text)) {
        return true;
      }
    }
    return false;
  }

  private static String stripped(String line) {
    return TextFormatting.getTextWithoutFormattingCodes(line);
  }

  /** The config override replaces knockback level 1, and the other defaults stay as shipped. */
  private static String costOverride(Harness h) throws Exception {
    List<String> problems = h.onServer(() -> CostRegistry.server().problems());
    h.check(problems.isEmpty(), "cost files have problems: " + problems);
    String knockback = h.onServer(() -> describeLevelOne("minecraft:knockback"));
    h.check(
        knockback.equals("minecraft:clay_ball x3"),
        "knockback level 1 costs " + knockback + ", not the override");
    String sharpness = h.onServer(() -> describeLevelOne("minecraft:sharpness"));
    h.check(sharpness.equals("minecraft:cactus x1"), "sharpness level 1 costs " + sharpness);
    return "knockback level 1 is the config override and sharpness level 1 is the default";
  }

  private static String describeLevelOne(String enchantment) {
    CostHolder holder = CostRegistry.server().get(enchantment).levelCosts().getLevel(1);
    StringBuilder text = new StringBuilder();
    for (Cost cost : holder.costs()) {
      ItemCost itemCost = cost.itemCost();
      for (String item : itemCost.items()) {
        if (text.length() > 0) {
          text.append(", ");
        }
        text.append(item).append(" x").append(itemCost.count());
      }
    }
    return text.toString();
  }
}
