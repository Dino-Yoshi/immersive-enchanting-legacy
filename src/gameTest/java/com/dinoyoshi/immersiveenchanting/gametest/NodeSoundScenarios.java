package com.dinoyoshi.immersiveenchanting.gametest;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.FolderResourcePack;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/** Scenarios for node hover sounds that a resource pack replaces. */
final class NodeSoundScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String BUNDLED_SOUND = "immersiveenchanting:item.spear.attack";
  private static final String PACK_SOUND = "immersiveenchanting:block.amethyst_block.resonate";
  private static final float PACK_VOLUME = 0.8F;
  private static final String PACK_DIR = "node-sounds-pack";
  private static final String DEFAULT_PACKS_FIELD = "field_110449_ao";
  private static final int TABLE_X = 0;
  private static final int TABLE_Z = -600;

  private NodeSoundScenarios() {}

  static List<Scenario> all() {
    return Collections.singletonList(
        new Scenario("node-sound-resource-pack", NodeSoundScenarios::resourcePack));
  }

  /**
   * A test pack with its own node_sounds.json gives sharpness another sound. The pack is added and
   * resources reloaded, then removed and reloaded again in a finally, so later scenarios hear the
   * bundled sounds.
   */
  private static String resourcePack(Harness h) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, TABLE_X, TABLE_Z);
    List<IResourcePack> packs = defaultPacks(h);
    FolderResourcePack pack = packFolder();
    try {
      h.onClient(
          () -> {
            packs.add(pack);
            Minecraft.getMinecraft().refreshResources();
            return null;
          });
      NodeScenarios.openWithSword(h, table);
      NodeScenarios.awaitNodes(h);

      NodeScenarios.Snapshot packed = NodeScenarios.hover(h, SHARPNESS);
      h.check(
          SHARPNESS.equals(packed.tooltipBranch),
          "the sharpness tooltip did not open with the pack");
      SoundRecorder.Played sound = find(packed.sounds, PACK_SOUND);
      h.check(sound != null, "no pack sound played, heard " + names(packed.sounds));
      h.check(sound.volume == PACK_VOLUME, "the pack sound is at volume " + sound.volume);
      float pitch = Math.min(0.7F + 0.5F * packed.position, 2.0F);
      h.check(sound.pitch == pitch, "the pack sound is at pitch " + sound.pitch + ", not " + pitch);
      h.check(
          find(packed.sounds, BUNDLED_SOUND) == null,
          "the bundled sound played with the pack in place");
      NodeScenarios.closeScreen(h);
    } finally {
      h.onClient(
          () -> {
            packs.remove(pack);
            Minecraft.getMinecraft().refreshResources();
            return null;
          });
    }

    NodeScenarios.openWithSword(h, table);
    NodeScenarios.awaitNodes(h);
    NodeScenarios.Snapshot bundled = NodeScenarios.hover(h, SHARPNESS);
    h.check(
        SHARPNESS.equals(bundled.tooltipBranch),
        "the sharpness tooltip did not open after the pack was removed");
    h.check(
        find(bundled.sounds, BUNDLED_SOUND) != null,
        "no bundled sound after the pack was removed, heard " + names(bundled.sounds));
    NodeScenarios.closeScreen(h);
    return "a pack's node_sounds.json replaces the sharpness sound until it is removed";
  }

  private static List<IResourcePack> defaultPacks(Harness h) throws Exception {
    return h.onClient(
        () ->
            ObfuscationReflectionHelper.<List<IResourcePack>, Minecraft>getPrivateValue(
                Minecraft.class, Minecraft.getMinecraft(), DEFAULT_PACKS_FIELD));
  }

  private static FolderResourcePack packFolder() throws Exception {
    File marker =
        new File(
            NodeSoundScenarios.class
                .getClassLoader()
                .getResource(PACK_DIR + "/pack.mcmeta")
                .toURI());
    return new FolderResourcePack(marker.getParentFile());
  }

  private static SoundRecorder.Played find(List<SoundRecorder.Played> sounds, String name) {
    SoundRecorder.Played found = null;
    for (SoundRecorder.Played played : sounds) {
      if (played.name.equals(name)) {
        found = played;
      }
    }
    return found;
  }

  private static List<String> names(List<SoundRecorder.Played> sounds) {
    List<String> names = new ArrayList<>();
    for (SoundRecorder.Played played : sounds) {
      names.add(played.name);
    }
    return names;
  }
}
