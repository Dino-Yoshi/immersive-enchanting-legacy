package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CostRegistryRoundTripTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String KNOCKBACK = "minecraft:knockback";
  private static final String UNKNOWN = "minecraft:not_an_enchantment";
  private static final List<String> ENCHANTMENTS = Arrays.asList(SHARPNESS, KNOCKBACK);
  private static final String CACTUS_ONCE =
      "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}";

  @Test
  void decodedRegistryEncodesToTheSameBytes() {
    CostRegistry server = registry(defaults());

    byte[] first = bytes(server);
    byte[] second = bytes(CostRegistry.read(Unpooled.wrappedBuffer(first)));

    assertArrayEquals(first, second);
  }

  @Test
  void decodedRegistryKeepsLevelsOptionsTagsCountsAndExperience() {
    CostRegistry decoded = roundTrip(registry(defaults()));

    List<Cost> options = decoded.get(SHARPNESS).levelCosts().getLevel(2).costs();
    assertEquals(2, options.size());
    assertEquals(Arrays.asList("minecraft:diamond"), options.get(0).itemCost().items());
    assertEquals(2, options.get(0).itemCost().count());
    assertEquals(3, options.get(0).xpLevels());
    assertEquals("gemLapis", options.get(1).itemCost().tag());
    assertEquals(0, options.get(1).xpLevels());
    assertEquals(
        Arrays.asList("minecraft:dye", "minecraft:obsidian"),
        decoded.get(KNOCKBACK).levelCosts().getLevel(1).costs().get(0).itemCost().items());
  }

  @Test
  void decodedRegistryKeepsDisabledEntriesAndTheUnrecognisedFileFlag() {
    CostRegistry decoded = roundTrip(registry(defaults()));

    assertFalse(decoded.get(KNOCKBACK).enabled());
    assertTrue(decoded.get(SHARPNESS).enabled());
    assertTrue(decoded.hasUnrecognised());
    assertTrue(decoded.isRegistered(CostRegistry.ENCHANTING_FUELS));
    assertFalse(decoded.isRegistered("minecraft:unbreaking"));
  }

  @Test
  void decodedRegistryListsOnlyTheEnabledEnchantments() {
    CostRegistry decoded = roundTrip(registry(defaults()));

    assertEquals(Arrays.asList(SHARPNESS), decoded.enabledEnchantments());
  }

  private static Map<String, String> defaults() {
    Map<String, String> defaults = new HashMap<>();
    defaults.put("minecraft/sharpness", SHARPNESS_FILE);
    defaults.put("minecraft/knockback", KNOCKBACK_FILE);
    defaults.put("minecraft/not_an_enchantment", CACTUS_ONCE);
    defaults.put("immersiveenchanting/enchanting_fuels", FUEL_FILE);
    defaults.put("immersiveenchanting/replicate", CACTUS_ONCE);
    defaults.put("immersiveenchanting/transmute", CACTUS_ONCE);
    return defaults;
  }

  private static final String SHARPNESS_FILE =
      "{\"levels\": {"
          + "\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}],"
          + "\"2\": [{\"item_cost\": {\"item\": \"minecraft:diamond\", \"count\": 2}, \"xp_levels\": 3},"
          + " {\"item_cost\": {\"tag\": \"gemLapis\", \"count\": 2}}]}}";

  private static final String KNOCKBACK_FILE =
      "{\"enabled\": false, \"levels\": {\"1\": [{\"item_cost\": {"
          + "\"items\": [\"minecraft:dye:4\", \"minecraft:obsidian\"]}}]}}";

  private static final String FUEL_FILE =
      "{\"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:dye:4\"}}]}}";

  private static CostRegistry registry(Map<String, String> defaults) {
    return CostRegistry.load(defaults, null, FakeItems.known(), ENCHANTMENTS);
  }

  private static byte[] bytes(CostRegistry registry) {
    ByteBuf buf = Unpooled.buffer();
    registry.write(buf);
    byte[] bytes = new byte[buf.readableBytes()];
    buf.readBytes(bytes);
    return bytes;
  }

  private static CostRegistry roundTrip(CostRegistry registry) {
    return CostRegistry.read(Unpooled.wrappedBuffer(bytes(registry)));
  }
}
