package com.dinoyoshi.immersiveenchanting.datapack.mod_icons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModIconMapTest {

  @TempDir Path root;

  private static final String JSON =
      "{\"all\": \"immersiveenchanting:creative_bookshelf\","
          + " \"minecraft\": \"minecraft:grass\"}";

  private static final Set<String> ITEMS =
      new HashSet<>(
          Arrays.asList(
              "immersiveenchanting:creative_bookshelf",
              "immersiveenchanting:ancient_book",
              "minecraft:enchanted_book",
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

  @Test
  void configFileReplacesTheBundledMapEntirely() throws IOException {
    Path file = write("{\"somanyenchantments\": \"minecraft:enchanted_book\"}");

    ModIconMap map = ModIconMap.load(file);

    assertEquals(
        Optional.of("minecraft:enchanted_book"),
        map.itemFor("somanyenchantments", ModIconMapTest::known));
    assertEquals(
        Optional.of("immersiveenchanting:ancient_book"),
        map.itemFor("minecraft", ModIconMapTest::known));
    assertEquals(
        Optional.of("immersiveenchanting:ancient_book"), map.itemFor("all", ModIconMapTest::known));
  }

  @Test
  void absentConfigFileGivesTheBundledMap() {
    ModIconMap map = ModIconMap.load(root.resolve("mod_icons.json"));

    assertEquals(Optional.of("minecraft:grass"), map.itemFor("minecraft", ModIconMapTest::known));
    assertEquals(
        Optional.of("immersiveenchanting:creative_bookshelf"),
        map.itemFor("all", ModIconMapTest::known));
  }

  @Test
  void brokenConfigFileGivesTheBundledMap() throws IOException {
    Path file = write("{\"minecraft\": ");

    ModIconMap map = ModIconMap.load(file);

    assertEquals(Optional.of("minecraft:grass"), map.itemFor("minecraft", ModIconMapTest::known));
  }

  @Test
  void writtenMapReadsBackWithEveryEntry() {
    ByteBuf buf = Unpooled.buffer();
    ModIconMap.parse("{\"minecraft\": \"minecraft:enchanted_book\"}").write(buf);

    ModIconMap map = ModIconMap.read(buf);

    assertEquals(
        Optional.of("minecraft:enchanted_book"), map.itemFor("minecraft", ModIconMapTest::known));
  }

  private Path write(String json) throws IOException {
    Path file = root.resolve("mod_icons.json");
    Files.write(file, json.getBytes(StandardCharsets.UTF_8));
    return file;
  }
}
