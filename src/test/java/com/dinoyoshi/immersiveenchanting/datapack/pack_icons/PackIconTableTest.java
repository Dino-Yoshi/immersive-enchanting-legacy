package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PackIconTableTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String MENDING = "minecraft:mending";
  private static final String MCPATCHER = "assets/minecraft/mcpatcher/cit/enchbooks/";
  private static final String OPTIFINE = "assets/minecraft/optifine/cit/";

  @Test
  void exactLevelRuleGivesItsTexture() {
    PackIconTable table =
        build(pack(MCPATCHER + "sharpness3.properties", rule(SHARPNESS, "3", "sharp3")));

    assertEquals(texture("sharp3"), table.texture(SHARPNESS, 3));
    assertEquals(Optional.empty(), PackIconTable.empty().texture(SHARPNESS, 3));
  }

  @Test
  void ruleWithoutLevelsMatchesEveryLevel() {
    PackIconTable table =
        build(pack(MCPATCHER + "mending.properties", rule(MENDING, null, "mending")));

    for (int level = 1; level <= 5; level++) {
      assertEquals(texture("mending"), table.texture(MENDING, level));
    }
  }

  @Test
  void pngIsAddedToTheTexturePath() {
    PackIconTable table =
        build(pack(MCPATCHER + "sharpness1.properties", rule(SHARPNESS, "1", "sharp1")));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:textures/enchbooks/minecraft/sharp1.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void pngIsNotAddedTwice() {
    PackIconTable table =
        build(pack(MCPATCHER + "sharpness1.properties", rule(SHARPNESS, "1", "sharp1.png")));

    assertEquals(texture("sharp1"), table.texture(SHARPNESS, 1));
  }

  @Test
  void bothFoldersAreReadIncludingNestedSubfolders() {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put(MCPATCHER + "sharpness1.properties", rule(SHARPNESS, "1", "mcp1"));
    pack.put(OPTIFINE + "books/mending.properties", rule(MENDING, null, "opti"));
    PackIconTable table = build(pack);

    assertEquals(texture("mcp1"), table.texture(SHARPNESS, 1));
    assertEquals(texture("opti"), table.texture(MENDING, 4));
    assertEquals(2, table.ruleFiles());
    assertEquals(0, table.rejected());
  }

  @Test
  void propertiesOutsideTheFoldersAndOtherFilesInsideThemAreIgnored() {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put("assets/minecraft/textures/elsewhere.properties", rule(SHARPNESS, "1", "outside"));
    pack.put(MCPATCHER + "notes.txt", rule(SHARPNESS, "2", "text"));
    PackIconTable table = build(pack);

    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
    assertEquals(Optional.empty(), table.texture(SHARPNESS, 2));
    assertEquals(0, table.ruleFiles());
    assertEquals(0, table.rejected());
  }

  @Test
  void higherPackWinsOverlap() {
    PackIconTable table =
        build(
            pack(MCPATCHER + "sharpness1.properties", rule(SHARPNESS, "1", "low")),
            pack(OPTIFINE + "sharpness1.properties", rule(SHARPNESS, "1", "high")));

    assertEquals(texture("high"), table.texture(SHARPNESS, 1));
  }

  @Test
  void alphabeticallyFirstPathWinsInsideOnePack() {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put(MCPATCHER + "b.properties", rule(SHARPNESS, "1", "second"));
    pack.put(MCPATCHER + "a.properties", rule(SHARPNESS, "1", "first"));
    PackIconTable table = build(pack);

    assertEquals(texture("first"), table.texture(SHARPNESS, 1));
  }

  @Test
  void levelAboveTheArtUsesTheTopLevel() {
    PackIconTable table =
        build(
            pack(MCPATCHER + "1.properties", rule(SHARPNESS, "1", "one")),
            pack(MCPATCHER + "3.properties", rule(SHARPNESS, "3", "three")));

    assertEquals(texture("three"), table.texture(SHARPNESS, 5));
    assertEquals(texture("one"), table.texture(SHARPNESS, 2));
  }

  @Test
  void levelBelowTheArtUsesTheLowestLevel() {
    PackIconTable table =
        build(
            pack(MCPATCHER + "2.properties", rule(SHARPNESS, "2", "two")),
            pack(MCPATCHER + "3.properties", rule(SHARPNESS, "3", "three")));

    assertEquals(texture("two"), table.texture(SHARPNESS, 1));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "type=armor",
        "items=diamond_sword",
        "enchantmentLevels=x",
        "enchantmentLevels=0",
        "damage=0",
        "nbt.StoredEnchantments.0.id=16"
      })
  void unsupportedRulesAreRejected(String change) {
    PackIconTable table =
        build(pack(MCPATCHER + "bad.properties", changed(rule(SHARPNESS, "1", "bad"), change)));

    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
    assertEquals(0, table.ruleFiles());
    assertEquals(1, table.rejected());
  }

  @Test
  void ruleWithoutEnchantmentIsRejected() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "bad.properties",
                "type=item\nitems=enchanted_book\ntexture=textures/x\n"));

    assertEquals(1, table.rejected());
  }

  @Test
  void ruleWithTwoEnchantmentIdsIsRejected() {
    PackIconTable table =
        build(pack(MCPATCHER + "bad.properties", rule(SHARPNESS + " minecraft:smite", "1", "bad")));

    assertEquals(1, table.rejected());
    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
  }

  @Test
  void ruleWithoutTextureIsRejected() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "bad.properties",
                "type=item\nitems=enchanted_book\nenchantmentIDs=minecraft:sharpness\n"));

    assertEquals(1, table.rejected());
  }

  @Test
  void rejectedFileLeavesOtherRulesWorking() {
    PackIconTable table =
        build(
            pack(MCPATCHER + "a.properties", changed(rule(SHARPNESS, "1", "bad"), "type=armor")),
            pack(MCPATCHER + "b.properties", rule(SHARPNESS, "2", "good")));

    assertEquals(texture("good"), table.texture(SHARPNESS, 2));
    assertEquals(1, table.rejected());
    assertEquals(1, table.ruleFiles());
  }

  @Test
  void noPacksGiveNoTextures() {
    PackIconTable table = PackIconTable.build(Collections.emptyList());

    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
    assertEquals(0, table.ruleFiles());
    assertEquals(0, table.rejected());
  }

  @Test
  void emptyTableGivesNoTextures() {
    assertEquals(Optional.empty(), PackIconTable.empty().texture(MENDING, 1));
  }

  @Test
  void sweepFindsTheRightPictureForEveryEnchantmentAndLevel() {
    List<String> ids =
        Arrays.asList(
            "minecraft:sharpness",
            "minecraft:smite",
            "minecraft:bane_of_arthropods",
            "minecraft:knockback",
            "minecraft:fire_aspect",
            "minecraft:looting",
            "minecraft:efficiency",
            "minecraft:silk_touch",
            "minecraft:fortune",
            "minecraft:unbreaking");
    List<String> anyLevel = Arrays.asList(MENDING, "minecraft:infinity");
    Map<String, String> pack = new LinkedHashMap<>();
    for (String id : ids) {
      String name = id.substring("minecraft:".length());
      for (int level = 1; level <= 5; level++) {
        pack.put(
            MCPATCHER + name + level + ".properties",
            rule(id, String.valueOf(level), name + level));
      }
    }
    for (String id : anyLevel) {
      String name = id.substring("minecraft:".length());
      pack.put(MCPATCHER + name + ".properties", rule(id, null, name));
    }
    PackIconTable table = build(pack);

    assertEquals(ids.size() * 5 + anyLevel.size(), table.ruleFiles());
    assertEquals(0, table.rejected());
    for (String id : ids) {
      String name = id.substring("minecraft:".length());
      for (int level = 1; level <= 7; level++) {
        assertEquals(
            texture(name + Math.min(level, 5)), table.texture(id, level), id + " " + level);
      }
    }
    for (String id : anyLevel) {
      String name = id.substring("minecraft:".length());
      for (int level = 1; level <= 7; level++) {
        assertEquals(texture(name), table.texture(id, level), id + " " + level);
      }
    }
  }

  @SafeVarargs
  private static PackIconTable build(Map<String, String>... packs) {
    return PackIconTable.build(Arrays.asList(packs));
  }

  private static Map<String, String> pack(String path, String text) {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put(path, text);
    return pack;
  }

  private static String rule(String id, String level, String texture) {
    StringBuilder text = new StringBuilder();
    text.append("type=item\n");
    text.append("items=enchanted_book\n");
    text.append("texture=textures/enchbooks/minecraft/").append(texture).append('\n');
    text.append("#nbt.StoredEnchantments.0.id=16\n");
    text.append("enchantmentIDs=").append(id).append('\n');
    text.append("#nbt.StoredEnchantments.0.lvl=1\n");
    if (level != null) {
      text.append("enchantmentLevels=").append(level).append('\n');
    }
    return text.toString();
  }

  private static String changed(String text, String change) {
    return text + change + "\n";
  }

  private static Optional<ResourceLocation> texture(String name) {
    return Optional.of(
        new ResourceLocation("minecraft:textures/enchbooks/minecraft/" + name + ".png"));
  }
}
