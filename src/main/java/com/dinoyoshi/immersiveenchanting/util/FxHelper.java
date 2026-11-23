package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.sound.ModSounds;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Sounds and particles that the mod plays for player actions. */
public final class FxHelper {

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
}
