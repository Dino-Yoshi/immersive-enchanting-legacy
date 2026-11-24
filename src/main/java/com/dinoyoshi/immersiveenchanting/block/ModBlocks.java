package com.dinoyoshi.immersiveenchanting.block;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class ModBlocks {

  public static final ChiseledBookshelfBlock CHISELED_BOOKSHELF = new ChiseledBookshelfBlock();
  public static final CreativeBookshelfBlock CREATIVE_BOOKSHELF = new CreativeBookshelfBlock();

  private ModBlocks() {}

  @SubscribeEvent
  public static void registerBlocks(RegistryEvent.Register<Block> event) {
    event.getRegistry().register(CHISELED_BOOKSHELF);
    event.getRegistry().register(CREATIVE_BOOKSHELF);
    // Burns like a plain bookshelf.
    Blocks.FIRE.setFireInfo(CHISELED_BOOKSHELF, 30, 20);
    GameRegistry.registerTileEntity(
        ChiseledBookshelfBlockEntity.class,
        new ResourceLocation(ImmersiveEnchanting.MODID, "chiseled_bookshelf"));
  }
}
