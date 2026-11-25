package com.dinoyoshi.immersiveenchanting.item;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.sound.ModSounds;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class ModItems {

  public static final Item ANCIENT_BOOK = new AncientBook();
  public static final Item CHISELED_BOOKSHELF =
      new ItemBlock(ModBlocks.CHISELED_BOOKSHELF)
          .setRegistryName(ModBlocks.CHISELED_BOOKSHELF.getRegistryName());
  public static final Item CREATIVE_BOOKSHELF =
      new ItemBlock(ModBlocks.CREATIVE_BOOKSHELF)
          .setRegistryName(ModBlocks.CREATIVE_BOOKSHELF.getRegistryName());
  public static final Item MUSIC_DISC_ARCANE_MEMORIES =
      new MusicDisc("arcane_memories", ModSounds.ARCANE_MEMORIES);
  public static final Item MUSIC_DISC_BIBLIOCLASM =
      new MusicDisc("biblioclasm", ModSounds.BIBLIOCLASM);

  private ModItems() {}

  @SubscribeEvent
  public static void registerItems(RegistryEvent.Register<Item> event) {
    event.getRegistry().register(ANCIENT_BOOK);
    event.getRegistry().register(CHISELED_BOOKSHELF);
    event.getRegistry().register(CREATIVE_BOOKSHELF);
    event.getRegistry().register(MUSIC_DISC_ARCANE_MEMORIES);
    event.getRegistry().register(MUSIC_DISC_BIBLIOCLASM);
  }
}
