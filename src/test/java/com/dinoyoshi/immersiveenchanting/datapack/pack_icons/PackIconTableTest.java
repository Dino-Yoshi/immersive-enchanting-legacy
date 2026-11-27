package com.dinoyoshi.immersiveenchanting.datapack.pack_icons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PackIconTableTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String SMITE = "minecraft:smite";
  private static final String MENDING = "minecraft:mending";
  private static final String MCPATCHER = "assets/minecraft/mcpatcher/cit/enchbooks/";
  private static final String OPTIFINE = "assets/minecraft/optifine/cit/";
  private static final ToIntFunction<String> NO_NUMERIC_IDS = id -> -1;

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

    assertEquals(texture("sharp1"), table.texture(SHARPNESS, 1));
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
  void higherWeightWinsInsideOnePack() {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put(MCPATCHER + "a.properties", rule(SHARPNESS, "1", "light") + "weight=1\n");
    pack.put(MCPATCHER + "b.properties", rule(SHARPNESS, "1", "heavy") + "weight=5\n");
    PackIconTable table = build(pack);

    assertEquals(texture("heavy"), table.texture(SHARPNESS, 1));
  }

  @Test
  void packPriorityBeatsWeight() {
    PackIconTable table =
        build(
            pack(MCPATCHER + "a.properties", rule(SHARPNESS, "1", "low") + "weight=9\n"),
            pack(OPTIFINE + "a.properties", rule(SHARPNESS, "1", "high")));

    assertEquals(texture("high"), table.texture(SHARPNESS, 1));
  }

  @Test
  void equalWeightFallsBackToThePath() {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put(MCPATCHER + "b.properties", rule(SHARPNESS, "1", "second") + "weight=3\n");
    pack.put(MCPATCHER + "a.properties", rule(SHARPNESS, "1", "first") + "weight=3\n");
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

  @Test
  void levelAboveAClosedRangeUsesItsTopLevel() {
    PackIconTable table = build(pack(MCPATCHER + "a.properties", rule(SHARPNESS, "2-4", "range")));

    assertEquals(texture("range"), table.texture(SHARPNESS, 9));
    assertEquals(texture("range"), table.texture(SHARPNESS, 3));
  }

  @Test
  void levelBelowEveryRangeUsesTheLowestStart() {
    PackIconTable table =
        build(
            pack(MCPATCHER + "a.properties", rule(SHARPNESS, "3-4", "three")),
            pack(MCPATCHER + "b.properties", rule(SHARPNESS, "5-", "five")));

    assertEquals(texture("three"), table.texture(SHARPNESS, 1));
  }

  @Test
  void levelListMatchesEachListedLevel() {
    PackIconTable table = build(pack(MCPATCHER + "a.properties", rule(SHARPNESS, "1 3", "odd")));

    assertEquals(texture("odd"), table.texture(SHARPNESS, 1));
    assertEquals(texture("odd"), table.texture(SHARPNESS, 3));
    assertEquals(texture("odd"), table.texture(SHARPNESS, 2));
  }

  @Test
  void openRangeMatchesFromItsStart() {
    PackIconTable table = build(pack(MCPATCHER + "a.properties", rule(SHARPNESS, "3-", "top")));

    assertEquals(texture("top"), table.texture(SHARPNESS, 3));
    assertEquals(texture("top"), table.texture(SHARPNESS, 7));
  }

  @Test
  void mixedLevelListMatchesSingleAndOpenParts() {
    PackIconTable table = build(pack(MCPATCHER + "a.properties", rule(SHARPNESS, "1 4-", "mix")));

    assertEquals(texture("mix"), table.texture(SHARPNESS, 1));
    assertEquals(texture("mix"), table.texture(SHARPNESS, 5));
  }

  @Test
  void enchantmentsKeyNamesTheEnchantment() {
    PackIconTable table =
        build(pack(MCPATCHER + "a.properties", rule("enchantments", SHARPNESS, "1", "named")));

    assertEquals(texture("named"), table.texture(SHARPNESS, 1));
  }

  @Test
  void shortNameMeansMinecraftNamespace() {
    PackIconTable table =
        build(pack(MCPATCHER + "a.properties", rule("enchantments", "sharpness", "1", "short")));

    assertEquals(texture("short"), table.texture(SHARPNESS, 1));
  }

  @Test
  void numericIdIsMatchedThroughTheLookup() {
    ToIntFunction<String> ids = id -> SHARPNESS.equals(id) ? 16 : -1;
    PackIconTable table = build(ids, pack(MCPATCHER + "a.properties", rule("16", "1", "numeric")));

    assertEquals(texture("numeric"), table.texture(SHARPNESS, 1));
    assertEquals(Optional.empty(), table.texture(SMITE, 1));
  }

  @Test
  void numericIdIsNotMatchedWhenTheLookupGivesAnotherNumber() {
    ToIntFunction<String> ids = id -> SHARPNESS.equals(id) ? 17 : -1;
    PackIconTable table = build(ids, pack(MCPATCHER + "a.properties", rule("16", "1", "numeric")));

    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
  }

  @Test
  void numericIdIsNotMatchedWhenTheEnchantmentIsUnknown() {
    PackIconTable table = build(pack(MCPATCHER + "a.properties", rule("16", "1", "numeric")));

    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
  }

  @Test
  void ruleWithTwoEnchantmentsAppliesToEach() {
    PackIconTable table =
        build(pack(MCPATCHER + "a.properties", rule(SHARPNESS + " " + SMITE, "1", "pair")));

    assertEquals(texture("pair"), table.texture(SHARPNESS, 1));
    assertEquals(texture("pair"), table.texture(SMITE, 1));
  }

  @Test
  void enchantmentsAndLegacyIdsAreTakenTogether() {
    ToIntFunction<String> ids = id -> MENDING.equals(id) ? 16 : -1;
    PackIconTable table =
        build(
            ids,
            pack(
                MCPATCHER + "a.properties",
                "type=item\nitems=enchanted_book\nenchantments=sharpness\n"
                    + "enchantmentIDs=16\ntexture=textures/enchbooks/minecraft/both\n"));

    assertEquals(texture("both"), table.texture(SHARPNESS, 1));
    assertEquals(texture("both"), table.texture(MENDING, 1));
  }

  @Test
  void ruleWithoutEnchantmentIdsIsRejected() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "bad.properties",
                "type=item\nitems=enchanted_book\ntexture=textures/x\n"));

    assertEquals(1, table.rejected());
    assertEquals(0, table.ruleFiles());
  }

  @Test
  void emptyEnchantmentListIsRejected() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "bad.properties",
                "type=item\nitems=enchanted_book\nenchantments=\ntexture=textures/x\n"));

    assertEquals(1, table.rejected());
  }

  @Test
  void missingTypeIsAccepted() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "a.properties",
                "items=enchanted_book\nenchantmentIDs=sharpness\nenchantmentLevels=1\n"
                    + "texture=textures/enchbooks/minecraft/untyped\n"));

    assertEquals(texture("untyped"), table.texture(SHARPNESS, 1));
  }

  @Test
  void itemsListWithTheBookAmongOthersIsAccepted() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "a.properties",
                changed(
                    rule(SHARPNESS, "1", "list"), "items=diamond_sword minecraft:enchanted_book")));

    assertEquals(texture("list"), table.texture(SHARPNESS, 1));
  }

  @Test
  void namespacedBookIdIsAccepted() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "a.properties",
                changed(rule(SHARPNESS, "1", "ns"), "items=minecraft:enchanted_book")));

    assertEquals(texture("ns"), table.texture(SHARPNESS, 1));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "type=armor",
        "items=diamond_sword",
        "enchantmentLevels=x",
        "enchantmentLevels=0",
        "enchantmentLevels=0-3",
        "enchantmentLevels=4-2",
        "enchantmentLevels=-3",
        "enchantmentLevels=2-a",
        "enchantmentLevels=",
        "weight=heavy",
        "weight=",
        "nbt.StoredEnchantments.0.id=16"
      })
  void unsupportedRulesAreRejected(String change) {
    PackIconTable table =
        build(pack(MCPATCHER + "bad.properties", changed(rule(SHARPNESS, "1", "bad"), change)));

    assertEquals(Optional.empty(), table.texture(SHARPNESS, 1));
    assertEquals(0, table.ruleFiles());
    assertEquals(1, table.rejected());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "nbt.display.Name=x",
        "damage=0",
        "damageMask=1",
        "stackSize=2",
        "hand=main",
        "matchItems=true"
      })
  void rejectedKeysAreCountedAsRejectedFiles(String change) {
    PackIconTable table =
        build(pack(MCPATCHER + "bad.properties", changed(rule(SHARPNESS, "1", "bad"), change)));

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
  void textureWithNamespaceIsUsedAsItIs() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "a.properties",
                changed(rule(SHARPNESS, "1", "x"), "texture=mymod:icons/book")));

    assertEquals(
        Optional.of(new ResourceLocation("mymod:icons/book.png")), table.texture(SHARPNESS, 1));
  }

  @Test
  void textureWithDotSlashIsRelativeToTheRuleFolder() {
    PackIconTable table =
        build(
            pack(
                OPTIFINE + "books/a.properties",
                "type=item\nitems=enchanted_book\nenchantmentIDs=sharpness\n"
                    + "texture=./art/x\n"));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:optifine/cit/books/art/x.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void textureWithTildeIsRelativeToTheOptifineFolder() {
    PackIconTable table =
        build(
            pack(
                OPTIFINE + "books/a.properties",
                "type=item\nitems=enchanted_book\nenchantmentIDs=sharpness\n"
                    + "texture=~/art/x\n"));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:optifine/art/x.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void textureWithTildeIsRelativeToTheMcpatcherFolder() {
    PackIconTable table =
        build(
            pack(
                MCPATCHER + "a.properties", changed(rule(SHARPNESS, "1", "x"), "texture=~/art/x")));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:mcpatcher/art/x.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void texturePlainNameIsInTheRuleFolder() {
    PackIconTable table =
        build(
            pack(
                OPTIFINE + "books/a.properties",
                "type=item\nitems=enchanted_book\nenchantmentIDs=sharpness\ntexture=plain\n"));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:optifine/cit/books/plain.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void missingTextureIsTheRuleFileName() {
    PackIconTable table =
        build(
            pack(
                OPTIFINE + "books/own.properties",
                "type=item\nitems=enchanted_book\nenchantmentIDs=sharpness\n"));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:optifine/cit/books/own.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void pngIsNotAddedTwiceToAPlainTextureName() {
    PackIconTable table =
        build(
            pack(
                OPTIFINE + "books/own.properties",
                "type=item\nitems=enchanted_book\nenchantmentIDs=sharpness\ntexture=x.png\n"));

    assertEquals(
        Optional.of(new ResourceLocation("minecraft:optifine/cit/books/x.png")),
        table.texture(SHARPNESS, 1));
  }

  @Test
  void noPacksGiveNoTextures() {
    PackIconTable table = PackIconTable.build(Collections.emptyList(), NO_NUMERIC_IDS);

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

  @Test
  void sweepOverMixedFormsFindsTheRightPictureForEveryIdAndLevel() {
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
    Map<String, Integer> numeric = new LinkedHashMap<>();
    for (int index = 0; index < ids.size(); index++) {
      numeric.put(ids.get(index), 10 + index);
    }
    ToIntFunction<String> numericIds = id -> numeric.getOrDefault(id, -1);
    Map<String, String> pack = new LinkedHashMap<>();
    for (int index = 0; index < ids.size(); index++) {
      String name = ids.get(index).substring("minecraft:".length());
      pack.put(
          MCPATCHER + name + "_a.properties",
          "type=item\nitems=enchanted_book\nenchantments="
              + name
              + "\nenchantmentLevels=1-2\nweight="
              + index
              + "\ntexture=textures/enchbooks/minecraft/"
              + name
              + "_low\n");
      pack.put(
          MCPATCHER + name + "_b.properties",
          "type=item\nitems=enchanted_book\nenchantmentIDs="
              + (10 + index)
              + "\nenchantmentLevels=4-\ntexture=textures/enchbooks/minecraft/"
              + name
              + "_high\n");
    }
    PackIconTable table = build(numericIds, pack);

    assertEquals(ids.size() * 2, table.ruleFiles());
    assertEquals(0, table.rejected());
    for (String id : ids) {
      String name = id.substring("minecraft:".length());
      assertEquals(texture(name + "_low"), table.texture(id, 1), id + " 1");
      assertEquals(texture(name + "_low"), table.texture(id, 2), id + " 2");
      assertEquals(texture(name + "_low"), table.texture(id, 3), id + " 3 (fallback)");
      assertEquals(texture(name + "_high"), table.texture(id, 4), id + " 4");
      assertEquals(texture(name + "_high"), table.texture(id, 7), id + " 7");
    }
  }

  @SafeVarargs
  private static PackIconTable build(Map<String, String>... packs) {
    return build(NO_NUMERIC_IDS, packs);
  }

  @SafeVarargs
  private static PackIconTable build(
      ToIntFunction<String> numericIdOf, Map<String, String>... packs) {
    return PackIconTable.build(Arrays.asList(packs), numericIdOf);
  }

  private static Map<String, String> pack(String path, String text) {
    Map<String, String> pack = new LinkedHashMap<>();
    pack.put(path, text);
    return pack;
  }

  private static String rule(String id, String level, String texture) {
    return rule("enchantmentIDs", id, level, texture);
  }

  private static String rule(String key, String id, String level, String texture) {
    StringBuilder text = new StringBuilder();
    text.append("type=item\n");
    text.append("items=enchanted_book\n");
    text.append("texture=textures/enchbooks/minecraft/").append(texture).append('\n');
    text.append("#nbt.StoredEnchantments.0.id=16\n");
    text.append(key).append('=').append(id).append('\n');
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
