package com.dinoyoshi.immersiveenchanting.item;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class ModItems {

  public static final Item ANCIENT_BOOK = new AncientBook();

  private ModItems() {}

  @SubscribeEvent
  public static void registerItems(RegistryEvent.Register<Item> event) {
    event.getRegistry().register(ANCIENT_BOOK);
  }
}
