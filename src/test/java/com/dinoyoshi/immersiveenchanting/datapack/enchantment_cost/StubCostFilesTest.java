package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StubCostFilesTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String MENDING = "minecraft:mending";

  @TempDir Path root;

  private Map<String, Integer> maxLevels;

  @BeforeEach
  void enchantments() {
    maxLevels = new HashMap<>();
    maxLevels.put(SHARPNESS, 5);
    maxLevels.put(MENDING, 1);
  }

  @Test
  void writesOneLevelPerMaxLevelForEachEnchantment() throws IOException {
    StubCostFiles.write(root, maxLevels);
    CostRegistry registry = load();
    assertEquals(5, registry.get(SHARPNESS).levelCosts().maxLevel());
    assertEquals(1, registry.get(MENDING).levelCosts().maxLevel());
  }

  @Test
  void writesTheThreeSpecialEntriesWithTheirLevelCounts() throws IOException {
    StubCostFiles.write(root, maxLevels);
    CostRegistry registry = load();
    assertEquals(5, registry.get(CostRegistry.ENCHANTING_FUELS).levelCosts().maxLevel());
    assertEquals(1, registry.get(CostRegistry.REPLICATE).levelCosts().maxLevel());
    assertEquals(1, registry.get(CostRegistry.TRANSMUTE).levelCosts().maxLevel());
  }

  @Test
  void everyStubIsEnabledAndCostsOneAirAndNoExperience() throws IOException {
    StubCostFiles.write(root, maxLevels);
    CostRegistry registry = load();
    for (String id : Arrays.asList(SHARPNESS, MENDING, CostRegistry.REPLICATE)) {
      CostData data = registry.get(id);
      assertTrue(data.enabled(), id + " is not enabled");
      for (Cost cost : data.levelCosts().getAllLevels()) {
        assertEquals("minecraft:air", cost.itemCost().items().get(0));
        assertEquals(1, cost.itemCost().count());
        assertEquals(0, cost.xpLevels());
      }
    }
  }

  @Test
  void generatedFilesLoadThroughTheRegistryWithoutProblems() throws IOException {
    StubCostFiles.write(root, maxLevels);
    CostRegistry registry = load();
    assertEquals(Collections.emptyList(), registry.problems());
    assertEquals(Arrays.asList(MENDING, SHARPNESS), registry.enabledEnchantments());
  }

  @Test
  void writingAgainReplacesTheFolder() throws IOException {
    StubCostFiles.write(root, maxLevels);
    Path stale = Files.createFile(root.resolve("stale.json"));
    Files.createFile(root.resolve("minecraft").resolve("old_enchantment.json"));

    StubCostFiles.write(root, maxLevels);

    assertFalse(Files.exists(stale));
    assertFalse(Files.exists(root.resolve("minecraft").resolve("old_enchantment.json")));
    assertTrue(Files.exists(root.resolve("minecraft").resolve("sharpness.json")));
  }

  @Test
  void stubFilesSitInNamespaceFoldersWithNoWrapper() throws IOException {
    StubCostFiles.write(root, maxLevels);
    assertTrue(Files.isRegularFile(root.resolve("minecraft").resolve("sharpness.json")));
    assertTrue(
        Files.isRegularFile(root.resolve("immersiveenchanting").resolve("enchanting_fuels.json")));
    assertFalse(Files.exists(root.resolve("data")));
    assertFalse(Files.exists(root.resolve("pack.mcmeta")));
  }

  private CostRegistry load() {
    List<String> enchantments = Arrays.asList(SHARPNESS, MENDING);
    return CostRegistry.load(
        Collections.<String, String>emptyMap(), root, FakeItems.known(), enchantments);
  }
}
