package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.datapack.node_sounds.NodeSoundMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Keeps the sounds the client starts, so a scenario can check what a player hears. */
final class SoundRecorder {

  private static final String MODID = "immersiveenchanting";
  private static final List<Played> HEARD = new ArrayList<>();

  /** Vanilla sounds the mod plays at the table, which the playthrough scenarios check. */
  private static final Set<String> VANILLA =
      new HashSet<>(
          Arrays.asList(
              "minecraft:block.enchantment_table.use",
              "minecraft:block.dispenser.dispense",
              "minecraft:block.enderchest.open",
              "minecraft:entity.firework.large_blast",
              "minecraft:entity.evocation_illager.cast_spell",
              "minecraft:entity.evocation_illager.prepare_summon"));

  private static Set<String> nodeSounds;

  /** The hover sounds the mod maps to enchantments, vanilla or its own. */
  private static synchronized Set<String> nodeSounds() {
    if (nodeSounds == null) {
      nodeSounds = new HashSet<>();
      NodeSoundMap map = NodeSoundMap.bundled();
      for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
        if (map.contains(key.toString())) {
          nodeSounds.add(map.get(key.toString()).sound());
        }
      }
    }
    return nodeSounds;
  }

  /**
   * Records the mod's sounds and the vanilla ones it plays at the table, with the volume and pitch
   * they are asked for. The event fires before the game resolves the sound file, so the record's
   * own fields are read.
   */
  @SubscribeEvent
  public void onPlaySound(PlaySoundEvent event) {
    ISound sound = event.getSound();
    String name = sound.getSoundLocation().toString();
    if (!(name.startsWith(MODID + ":") || VANILLA.contains(name) || nodeSounds().contains(name))
        || !(sound instanceof PositionedSound)) {
      return;
    }
    PositionedSound record = (PositionedSound) sound;
    float volume = ReflectionHelper.getPrivateValue(PositionedSound.class, record, "volume");
    float pitch = ReflectionHelper.getPrivateValue(PositionedSound.class, record, "pitch");
    synchronized (HEARD) {
      HEARD.add(new Played(name, volume, pitch));
    }
  }

  static void clear() {
    synchronized (HEARD) {
      HEARD.clear();
    }
  }

  static List<Played> heard() {
    synchronized (HEARD) {
      return new ArrayList<>(HEARD);
    }
  }

  /** One started sound: its event name, volume and pitch. */
  static final class Played {
    final String name;
    final float volume;
    final float pitch;

    Played(String name, float volume, float pitch) {
      this.name = name;
      this.volume = volume;
      this.pitch = pitch;
    }
  }
}
