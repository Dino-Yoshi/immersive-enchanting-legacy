package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

final class InspirationsBookshelfScenarios {

  private InspirationsBookshelfScenarios() {}

  static List<Scenario> all() {
    if (!Loader.isModLoaded("inspirations")) {
      return Collections.emptyList();
    }
    return Collections.singletonList(
        new Scenario(
            "inspirations-bookshelf-unlocks",
            Scenario.Launch.INSPIRATIONS,
            InspirationsBookshelfScenarios::unlocks));
  }

  private static String unlocks(Harness h) throws Exception {
    JsonObject fixture;
    try (Reader reader =
        Files.newBufferedReader(
            Paths.get(System.getProperty("immersiveenchanting.inspirationsFixture")),
            StandardCharsets.UTF_8)) {
      fixture = new JsonParser().parse(reader).getAsJsonObject();
    }
    ResourceLocation id = new ResourceLocation(fixture.get("block").getAsString());
    int slots = 0;
    JsonArray rows = fixture.getAsJsonArray("rows");
    for (int row = 0; row < rows.size(); row++) {
      JsonArray columns = rows.get(row).getAsJsonArray();
      for (int column = 0; column < columns.size(); column++) {
        h.check(columns.get(column).getAsInt() == slots, "the recorded slots are not consecutive");
        slots++;
      }
    }
    final int recordedSlots = slots;
    BlockPos table = new BlockPos(470, 4, 40);
    BlockPos shelf = table.east(2);
    h.teleport(table.getX() + 0.5, 4, table.getZ() + 3.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    Block block = ForgeRegistries.BLOCKS.getValue(id);
    h.check(block != null && block != Blocks.AIR, "no shelf is registered as " + id);
    h.placeBlock(shelf, block.getDefaultState());
    boolean enabled = h.onServer(() -> ServerConfig.bookshelves.enableInspirationsBookshelves);
    try {
      h.onServer(
          () -> {
            h.check(ServerConfig.areAncientBooksRequired(), "Ancient Books are not required");
            TileEntity tile = Harness.world().getTileEntity(shelf);
            h.check(tile instanceof IInventory, "the live Inspirations shelf is not an IInventory");
            IInventory inventory = (IInventory) tile;
            h.check(
                inventory.getSizeInventory() == recordedSlots,
                "the live shelf has "
                    + inventory.getSizeInventory()
                    + " slots; the fixture records "
                    + recordedSlots);
            inventory.clear();
            ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
            EnchantmentUtil.setStoredEnchantment(book, Enchantments.SHARPNESS);
            h.check(
                inventory.isItemValidForSlot(recordedSlots - 1, book),
                "the Inspirations shelf rejects an Ancient Book under its default config");
            inventory.setInventorySlotContents(recordedSlots - 1, book);
            inventory.markDirty();
            ServerConfig.bookshelves.enableInspirationsBookshelves = true;
            return null;
          });
      EnchantingScenarios.openTable(h, table);
      h.awaitUntil(
          "the table to offer only Sharpness from the Inspirations shelf",
          false,
          () -> available().equals(Collections.singletonList("minecraft:sharpness")),
          200);
      EnchantingScenarios.closeScreen(h);
      h.onServer(
          () -> {
            ServerConfig.bookshelves.enableInspirationsBookshelves = false;
            return null;
          });
      EnchantingScenarios.openTable(h, table);
      h.awaitTicks(20);
      List<String> disabled = h.onClient(InspirationsBookshelfScenarios::available);
      h.check(
          disabled.isEmpty(), "with Inspirations compatibility off the table offers " + disabled);
      EnchantingScenarios.closeScreen(h);
    } finally {
      h.onServer(
          () -> {
            ServerConfig.bookshelves.enableInspirationsBookshelves = enabled;
            return null;
          });
    }
    return "the live IInventory matches the "
        + recordedSlots
        + " recorded slots; its Ancient Book unlocks Sharpness, and nothing with compatibility off";
  }

  private static List<String> available() {
    return ((EnchantingTableMenu) Minecraft.getMinecraft().player.openContainer)
        .getAvailableEnchantments();
  }
}
