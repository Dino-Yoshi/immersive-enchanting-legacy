package com.dinoyoshi.immersiveenchanting.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client only: plays a sound for the local player. Kept out of FxHelper so the server can load it.
 */
@SideOnly(Side.CLIENT)
final class ClientSounds {

  private ClientSounds() {}

  static void play(SoundEvent sound, float volume, float pitch) {
    Minecraft.getMinecraft()
        .getSoundHandler()
        .playSound(PositionedSoundRecord.getRecord(sound, pitch, volume));
  }
}
