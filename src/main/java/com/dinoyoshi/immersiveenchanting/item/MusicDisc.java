package com.dinoyoshi.immersiveenchanting.item;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.SoundEvent;

/** A jukebox disc that plays one of the mod's songs. */
final class MusicDisc extends ItemRecord {

  MusicDisc(String name, SoundEvent sound) {
    super(name, sound);
    setRegistryName(ImmersiveEnchanting.MODID, "music_disc_" + name);
    setTranslationKey(ImmersiveEnchanting.MODID + ".music_disc_" + name);
    setCreativeTab(ModCreativeTab.ENCHANTING);
  }
}
