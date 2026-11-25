package com.dinoyoshi.immersiveenchanting.datapack.mod_icons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModIconMapTest {

  private static final String JSON =
      "{\"all\": \"immersiveenchanting:creative_bookshelf\","
          + " \"minecraft\": \"minecraft:grass\"}";

  private static final Set<String> ITEMS =
      new HashSet<>(
          Arrays.asList(
              "immersiveenchanting:creative_bookshelf",
              "immersiveenchanting:ancient_book",
              "minecraft:grass"));

  private static boolean known(String id) {
    return ITEMS.contains(id);
  }

  @Test
  void entryNamesTheItemForItsMod() {
    Optional<String> item = ModIconMap.parse(JSON).itemFor("minecraft", ModIconMapTest::known);

    assertEquals(Optional.of("minecraft:grass"), item);
  }

  @Test
  void modWithoutEntryGetsTheAncientBook() {
    Optional<String> item =
        ModIconMap.parse(JSON).itemFor("somanyenchantments", ModIconMapTest::known);

    assertEquals(Optional.of("immersiveenchanting:ancient_book"), item);
  }

  @Test
  void entryNamingMissingItemGivesNoIcon() {
    ModIconMap map = ModIconMap.parse("{\"minecraft\": \"minecraft:not_an_item\"}");

    assertEquals(Optional.empty(), map.itemFor("minecraft", ModIconMapTest::known));
  }

  @Test
  void unparseableTextIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> ModIconMap.parse("{\"minecraft\": "));
  }

  @Test
  void valueThatIsNotAStringIsRejected() {
    assertThrows(
        IllegalArgumentException.class, () -> ModIconMap.parse("{\"minecraft\": [\"a\"]}"));
  }

  @Test
  void brokenTextFallsBackToTheBundledMap() {
    ModIconMap map = ModIconMap.parseOrBundled("not json at all");

    assertEquals(
        Optional.of("immersiveenchanting:creative_bookshelf"),
        map.itemFor("all", ModIconMapTest::known));
    assertEquals(Optional.of("minecraft:grass"), map.itemFor("minecraft", ModIconMapTest::known));
  }

  @Test
  void bundledMapHasUpstreamsTwoEntries() {
    ModIconMap map = ModIconMap.bundled();

    assertEquals(Optional.of("minecraft:grass"), map.itemFor("minecraft", ModIconMapTest::known));
    assertEquals(
        Optional.of("immersiveenchanting:creative_bookshelf"),
        map.itemFor("all", ModIconMapTest::known));
  }

  @Test
  void modWithoutEntryInBundledMapGetsTheAncientBook() {
    assertEquals(
        Optional.of("immersiveenchanting:ancient_book"),
        ModIconMap.bundled().itemFor("somanyenchantments", ModIconMapTest::known));
  }
}
