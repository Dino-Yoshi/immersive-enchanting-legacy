package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CostPaymentTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final List<String> ENCHANTMENTS = Collections.singletonList(SHARPNESS);
  private static final String FUELS =
      "{\"levels\": {\"1\": [{\"item_cost\": {\"tag\": \"gemLapis\", \"count\": 1}}]}}";

  @TempDir Path configDir;

  @Test
  void firstValidOptionIsPaid() {
    CostRegistry registry =
        load(
            level(
                "[{\"item_cost\": {\"item\": \"minecraft:cactus\"}},"
                    + "{\"item_cost\": {\"item\": \"minecraft:diamond\"}}]"));
    FakeStack cactus = FakeStack.of("minecraft:cactus", 2);
    FakeStack diamond = FakeStack.of("minecraft:diamond", 2);
    FakePayer payer = new FakePayer(false, 0);
    assertTrue(registry.pay(SHARPNESS, 1, cactus, lapis(1), payer));
    assertEquals(1, cactus.count());
    assertEquals(2, diamond.count());
  }

  @Test
  void secondOptionIsPaidWhenFirstIsMissing() {
    CostRegistry registry =
        load(
            level(
                "[{\"item_cost\": {\"item\": \"minecraft:cactus\"}},"
                    + "{\"item_cost\": {\"item\": \"minecraft:diamond\"}}]"));
    FakeStack diamond = FakeStack.of("minecraft:diamond", 1);
    assertTrue(registry.pay(SHARPNESS, 1, diamond, lapis(1), new FakePayer(false, 0)));
    assertEquals(0, diamond.count());
  }

  @Test
  void failedPaymentConsumesNothing() {
    CostRegistry registry = load(level("[{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]"));
    FakeStack cactus = FakeStack.of("minecraft:cactus", 1);
    FakeStack noLapis = FakeStack.of("minecraft:dye", 4, 0);
    FakePayer payer = new FakePayer(false, 30);
    assertFalse(registry.pay(SHARPNESS, 1, cactus, noLapis, payer));
    assertEquals(1, cactus.count());
    assertEquals(30, payer.experienceLevel());
  }

  @Test
  void levelWithoutOptionsFails() {
    CostRegistry registry = load(level("[{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]"));
    FakeStack cactus = FakeStack.of("minecraft:cactus", 1);
    assertFalse(registry.pay(SHARPNESS, 2, cactus, lapis(2), new FakePayer(false, 0)));
    assertEquals(1, cactus.count());
  }

  @Test
  void xpCheckFailsWithoutConsuming() {
    CostRegistry registry =
        load(level("[{\"item_cost\": {\"item\": \"minecraft:cactus\"}, \"xp_levels\": 10}]"));
    FakeStack cactus = FakeStack.of("minecraft:cactus", 1);
    FakeStack lapis = lapis(1);
    FakePayer payer = new FakePayer(false, 9);
    assertFalse(registry.pay(SHARPNESS, 1, cactus, lapis, payer));
    assertEquals(1, cactus.count());
    assertEquals(1, lapis.count());
    assertEquals(9, payer.experienceLevel());
  }

  @Test
  void successfulPaymentTakesXpLevels() {
    CostRegistry registry =
        load(level("[{\"item_cost\": {\"item\": \"minecraft:cactus\"}, \"xp_levels\": 10}]"));
    FakePayer payer = new FakePayer(false, 10);
    assertTrue(registry.pay(SHARPNESS, 1, FakeStack.of("minecraft:cactus", 1), lapis(1), payer));
    assertEquals(0, payer.experienceLevel());
  }

  @Test
  void airCostNeedsNoItems() {
    CostRegistry registry =
        load(
            level(
                "[{\"item_cost\": {\"item\": \"minecraft:air\", \"count\": 1}, \"xp_levels\": 10}]"));
    FakeStack nothing = FakeStack.empty();
    FakePayer payer = new FakePayer(false, 10);
    assertTrue(registry.pay(SHARPNESS, 1, nothing, lapis(1), payer));
    assertEquals(0, payer.experienceLevel());
  }

  @Test
  void airCostStillNeedsXp() {
    CostRegistry registry =
        load(level("[{\"item_cost\": {\"item\": \"minecraft:air\"}, \"xp_levels\": 10}]"));
    assertFalse(registry.pay(SHARPNESS, 1, FakeStack.empty(), lapis(1), new FakePayer(false, 9)));
  }

  @Test
  void creativePlayerPaysNothing() {
    CostRegistry registry =
        load(level("[{\"item_cost\": {\"item\": \"minecraft:cactus\"}, \"xp_levels\": 10}]"));
    FakeStack cactus = FakeStack.of("minecraft:cactus", 1);
    FakePayer payer = new FakePayer(true, 0);
    assertTrue(registry.pay(SHARPNESS, 1, FakeStack.empty(), FakeStack.empty(), payer));
    assertTrue(registry.pay(SHARPNESS, 1, cactus, lapis(1), payer));
    assertEquals(1, cactus.count());
    assertEquals(0, payer.experienceLevel());
  }

  @Test
  void unregisteredEnchantmentCannotBePaid() {
    CostRegistry registry = load(level("[{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]"));
    assertFalse(
        registry.pay(
            "minecraft:nope",
            1,
            FakeStack.of("minecraft:cactus", 1),
            lapis(1),
            new FakePayer(false, 0)));
  }

  // Helpers.

  private CostRegistry load(String sharpness) {
    Map<String, String> defaults = new HashMap<>();
    defaults.put("minecraft/sharpness", sharpness);
    defaults.put("immersiveenchanting/enchanting_fuels", FUELS);
    defaults.put("immersiveenchanting/replicate", FUELS);
    defaults.put("immersiveenchanting/transmute", FUELS);
    return CostRegistry.load(defaults, configDir, FakeItems.known(), ENCHANTMENTS);
  }

  private static String level(String options) {
    return "{\"levels\": {\"1\": " + options + "}}";
  }

  private static FakeStack lapis(int count) {
    return FakeStack.ore("gemLapis", count);
  }
}
