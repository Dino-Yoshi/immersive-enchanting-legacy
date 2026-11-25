package com.dinoyoshi.immersiveenchanting.client;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID, value = Side.CLIENT)
public final class ClientModels {

  private ClientModels() {}

  @SubscribeEvent
  public static void registerModels(ModelRegistryEvent event) {
    ModelLoader.setCustomModelResourceLocation(
        ModItems.ANCIENT_BOOK,
        0,
        new ModelResourceLocation(ImmersiveEnchanting.MODID + ":ancient_book", "inventory"));
    ModelLoader.setCustomModelResourceLocation(
        ModItems.CHISELED_BOOKSHELF,
        0,
        new ModelResourceLocation(ImmersiveEnchanting.MODID + ":chiseled_bookshelf", "inventory"));
    ModelLoader.setCustomModelResourceLocation(
        ModItems.CREATIVE_BOOKSHELF,
        0,
        new ModelResourceLocation(ImmersiveEnchanting.MODID + ":creative_bookshelf", "inventory"));
    ModelLoader.setCustomModelResourceLocation(
        ModItems.MUSIC_DISC_ARCANE_MEMORIES,
        0,
        new ModelResourceLocation(
            ImmersiveEnchanting.MODID + ":music_disc_arcane_memories", "inventory"));
    ModelLoader.setCustomModelResourceLocation(
        ModItems.MUSIC_DISC_BIBLIOCLASM,
        0,
        new ModelResourceLocation(
            ImmersiveEnchanting.MODID + ":music_disc_biblioclasm", "inventory"));
  }
}
