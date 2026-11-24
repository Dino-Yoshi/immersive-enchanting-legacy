package com.dinoyoshi.immersiveenchanting.block;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

/** A debug shelf that, inside a table's Bookshelf ring, unlocks every enchantment. */
public final class CreativeBookshelfBlock extends Block {

  CreativeBookshelfBlock() {
    super(Material.ROCK);
    setRegistryName(ImmersiveEnchanting.MODID, "creative_bookshelf");
    setTranslationKey(ImmersiveEnchanting.MODID + ".creative_bookshelf");
    setHardness(2.0F);
    setResistance(10.0F);
    setSoundType(SoundType.STONE);
    setHarvestLevel("pickaxe", 0);
    setCreativeTab(ModCreativeTab.ENCHANTING);
  }
}
