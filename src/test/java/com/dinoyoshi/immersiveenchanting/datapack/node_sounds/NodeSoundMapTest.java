package com.dinoyoshi.immersiveenchanting.datapack.node_sounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import org.junit.jupiter.api.Test;

class NodeSoundMapTest {

  private static final String JSON =
      "{\"enchantments\": {"
          + "\"minecraft:sharpness\": {\"sound\": \"immersiveenchanting:item.spear.attack\","
          + " \"volume\": 0.5, \"pitch\": 1.0}}}";

  @Test
  void parsedEntryKeepsItsSoundVolumeAndPitch() {
    NodeSound sound = NodeSoundMap.parse(JSON).get("minecraft:sharpness");

    assertEquals("immersiveenchanting:item.spear.attack", sound.sound());
    assertEquals(0.5F, sound.volume());
    assertEquals(1.0F, sound.pitch());
  }

  @Test
  void brokenFileFallsBackToTheBundledMap() {
    NodeSoundMap map =
        NodeSoundMap.parseOrBundled(new StringReader("{\"enchantments\": {"), "broken.json");

    assertEquals(
        NodeSoundMap.bundled().get("minecraft:sharpness").sound(),
        map.get("minecraft:sharpness").sound());
    assertTrue(map.contains("immersiveenchanting:replicate"));
  }

  @Test
  void fileWithoutEnchantmentsFallsBackToTheBundledMap() {
    NodeSoundMap map =
        NodeSoundMap.parseOrBundled(new StringReader("{\"other\": {}}"), "broken.json");

    assertTrue(map.contains("minecraft:sharpness"));
  }

  @Test
  void validFileReplacesTheBundledMapEntirely() {
    NodeSoundMap map = NodeSoundMap.parseOrBundled(new StringReader(JSON), "pack.json");

    assertEquals("immersiveenchanting:item.spear.attack", map.get("minecraft:sharpness").sound());
    assertFalse(map.contains("immersiveenchanting:replicate"));
  }

  @Test
  void unknownEnchantmentHasNoSound() {
    NodeSoundMap map = NodeSoundMap.parse(JSON);

    assertFalse(map.contains("minecraft:binding_curse"));
    assertNull(map.get("minecraft:binding_curse"));
  }

  @Test
  void bundledMapHasASoundForEverySwordEnchantmentAndForReplicateAndTransmute() {
    NodeSoundMap map = NodeSoundMap.bundled();

    for (String id :
        new String[] {
          "minecraft:sharpness",
          "minecraft:smite",
          "minecraft:bane_of_arthropods",
          "minecraft:knockback",
          "minecraft:fire_aspect",
          "minecraft:looting",
          "minecraft:sweeping",
          "minecraft:unbreaking",
          "immersiveenchanting:replicate",
          "immersiveenchanting:transmute"
        }) {
      assertTrue(map.contains(id), id + " has no node sound");
    }
  }

  @Test
  void bundledMapUsesTheOneTwelveTwoNameForSweepingEdge() {
    assertNotNull(NodeSoundMap.bundled().get("minecraft:sweeping"));
    assertFalse(NodeSoundMap.bundled().contains("minecraft:sweeping_edge"));
  }

  @Test
  void hoverPitchRisesHalfAStepPerPositionFromTheSoundsPitch() {
    NodeSound sound = new NodeSound("minecraft:block.anvil.place", 0.5F, 1.0F);

    assertEquals(1.0F, sound.hoverPitch(0));
    assertEquals(1.5F, sound.hoverPitch(1));
    assertEquals(2.0F, sound.hoverPitch(2));
  }

  @Test
  void hoverPitchNeverGoesAboveTwo() {
    NodeSound sound = new NodeSound("minecraft:block.anvil.place", 0.5F, 1.0F);

    assertEquals(2.0F, sound.hoverPitch(10));
  }
}
