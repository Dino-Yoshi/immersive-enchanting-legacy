package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.api.node.internal.ModFilterNodeData;
import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
import com.dinoyoshi.immersiveenchanting.datapack.node_sounds.NodeSound;
import com.dinoyoshi.immersiveenchanting.datapack.node_sounds.NodeSoundMap;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeTier;
import com.dinoyoshi.immersiveenchanting.sound.ModSounds;
import java.util.Random;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Sounds and particles that the mod plays for player actions. */
public final class FxHelper {

  private static NodeSoundMap nodeSounds;
  private static final Random HOVER_RANDOM = new Random();
  private static float lastRemoveSoundStep;

  private FxHelper() {}

  /**
   * The highest level plays the beacon's power select sound, which 1.12.2 lacks, so the mod ships
   * the vanilla one.
   */
  public static void playEnchantSuccess(World world, BlockPos tablePos, boolean isHighestTier) {
    world.playSound(
        null,
        tablePos,
        isHighestTier ? ModSounds.BEACON_POWER_SELECT : SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
        SoundCategory.BLOCKS,
        1.0F,
        1.0F);
  }

  /**
   * A mod filter's dispenser click at a random pitch. Otherwise the node's own sound, or the
   * generic one for locked or alerting nodes. An elite node adds the resonance either way.
   */
  public static void playNodeHover(Node node) {
    if (!ClientConfig.playNodeHoverSounds) {
      return;
    }
    if (node.data().type().equals(ModFilterNodeData.TYPE)) {
      playUi(SoundEvents.BLOCK_DISPENSER_DISPENSE, 0.5F, HOVER_RANDOM.nextFloat() * 2F);
    } else {
      playEnchantmentNodeHover(node);
    }

    if (node.getTier() == NodeTier.ELITE) {
      playUi(ModSounds.BLOCK_AMETHYST_BLOCK_RESONATE, 1F, 2F);
    }
  }

  private static void playEnchantmentNodeHover(Node node) {
    if (node.isState(NodeState.LOCKED) || node.isState(NodeState.ALERT)) {
      playGenericNodeHover();
      return;
    }

    NodeSound sound = nodeSounds().get(node.branchId());
    SoundEvent event = sound == null ? null : soundEvent(sound.sound());
    if (event != null) {
      playUi(event, sound.volume(), sound.hoverPitch(node.getPosition()));
    } else {
      playGenericNodeHover();
    }
  }

  private static void playGenericNodeHover() {
    playUi(ModSounds.CHISELED_BOOKSHELF_PICKUP_ENCHANTED, 0.5F, 1F);
  }

  public static void playToolSlotChanged() {
    playUi(SoundEvents.ITEM_ARMOR_EQUIP_GENERIC, 0.5F, 1F);
    playUi(ModSounds.ITEM_BOOK_PAGE_TURN, 0.3F, 1.2F);
  }

  public static void playTooltipLock() {
    playUi(SoundEvents.BLOCK_DISPENSER_FAIL, 0.5F, 2F);
  }

  public static void playGenericUISound() {
    playUi(SoundEvents.UI_BUTTON_CLICK, 0.3F, 1F);
  }

  public static void playTabDown() {
    playUi(SoundEvents.BLOCK_DISPENSER_DISPENSE, 0.5F, 0.8F);
  }

  public static void playTabUp() {
    playUi(SoundEvents.BLOCK_DISPENSER_DISPENSE, 0.5F, 1.2F);
  }

  /** Plays a tick each tenth of the hold to remove, with the pitch falling as the hold fills. */
  public static void playRemoveProgress(float progress) {
    float step = (float) Math.floor(progress * 10f);
    if (step == lastRemoveSoundStep) {
      return;
    }
    lastRemoveSoundStep = step;
    playUi(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.8f - progress);
  }

  public static void playEnchantmentRemove(World world, BlockPos tablePos) {
    world.playSound(
        null,
        tablePos,
        SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED,
        SoundCategory.MASTER,
        0.5F,
        1.2F);
  }

  /** Plays a sound for the local player only, through the client's sound handler. */
  private static void playUi(SoundEvent sound, float volume, float pitch) {
    ClientSounds.play(sound, volume, pitch);
  }

  private static NodeSoundMap nodeSounds() {
    if (nodeSounds == null) {
      nodeSounds = NodeSoundMap.bundled();
    }
    return nodeSounds;
  }

  /** Reads the node sounds again from the resource manager, on load and on every reload. */
  public static void reloadNodeSounds(IResourceManager resources) {
    nodeSounds = NodeSoundMap.load(resources);
  }

  /** The registered sound with this name, or null when the game has no such sound. */
  private static SoundEvent soundEvent(String name) {
    return SoundEvent.REGISTRY.getObject(new ResourceLocation(name));
  }

  /**
   * The replicate effects at the table: three sounds 1.12.2 lacks, the vanilla illager mirror move,
   * and end rod particles.
   */
  public static void playReplicate(WorldServer world, BlockPos tablePos) {
    world.playSound(
        null, tablePos, ModSounds.ENTITY_ALLAY_ITEM_GIVEN, SoundCategory.MASTER, 0.7F, 1.2F);
    world.playSound(
        null, tablePos, ModSounds.VILLAGER_WORK_CARTOGRAPHER, SoundCategory.MASTER, 0.8F, 1.5F);
    world.playSound(
        null, tablePos, ModSounds.ITEM_BOOK_PAGE_TURN, SoundCategory.MASTER, 0.5F, 1.5F);
    world.playSound(
        null, tablePos, SoundEvents.ENTITY_ILLAGER_MIRROR_MOVE, SoundCategory.MASTER, 0.4F, 1.2F);

    world.spawnParticle(
        EnumParticleTypes.END_ROD,
        tablePos.getX() + 0.5,
        tablePos.getY() + 1,
        tablePos.getZ() + 0.5,
        30,
        0.1,
        0.1,
        0.1,
        0.1);
  }

  /**
   * The transmute effects at the table: four sounds, and enchanting table particles. Upstream also
   * spawns a burst of glow particles, which 1.12.2 does not have, so that burst is left out.
   */
  public static void playTransmute(WorldServer world, BlockPos tablePos) {
    world.playSound(
        null, tablePos, SoundEvents.BLOCK_ENDERCHEST_OPEN, SoundCategory.MASTER, 0.4F, 1.0F);
    world.playSound(
        null, tablePos, SoundEvents.ENTITY_FIREWORK_LARGE_BLAST, SoundCategory.MASTER, 0.8F, 0.8F);
    world.playSound(
        null, tablePos, SoundEvents.EVOCATION_ILLAGER_CAST_SPELL, SoundCategory.MASTER, 0.8F, 1.0F);
    world.playSound(
        null,
        tablePos,
        SoundEvents.EVOCATION_ILLAGER_PREPARE_SUMMON,
        SoundCategory.MASTER,
        0.1F,
        1.2F);

    world.spawnParticle(
        EnumParticleTypes.ENCHANTMENT_TABLE,
        tablePos.getX() + 0.5,
        tablePos.getY() + 1,
        tablePos.getZ() + 0.5,
        70,
        0.2,
        0.2,
        0.2,
        0.1);
  }
}
