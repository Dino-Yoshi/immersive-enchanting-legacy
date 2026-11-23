package com.dinoyoshi.immersiveenchanting.sound;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class ModSounds {

  public static final SoundEvent CHISELED_BOOKSHELF_BREAK =
      create("block.chiseled_bookshelf.break");
  public static final SoundEvent CHISELED_BOOKSHELF_FALL = create("block.chiseled_bookshelf.fall");
  public static final SoundEvent CHISELED_BOOKSHELF_HIT = create("block.chiseled_bookshelf.hit");
  public static final SoundEvent CHISELED_BOOKSHELF_INSERT =
      create("block.chiseled_bookshelf.insert");
  public static final SoundEvent CHISELED_BOOKSHELF_INSERT_ENCHANTED =
      create("block.chiseled_bookshelf.insert.enchanted");
  public static final SoundEvent CHISELED_BOOKSHELF_PICKUP =
      create("block.chiseled_bookshelf.pickup");
  public static final SoundEvent CHISELED_BOOKSHELF_PICKUP_ENCHANTED =
      create("block.chiseled_bookshelf.pickup.enchanted");
  public static final SoundEvent CHISELED_BOOKSHELF_PLACE =
      create("block.chiseled_bookshelf.place");
  public static final SoundEvent CHISELED_BOOKSHELF_STEP = create("block.chiseled_bookshelf.step");
  public static final SoundEvent BEACON_POWER_SELECT = create("block.beacon.power_select");

  private ModSounds() {}

  @SubscribeEvent
  public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
    for (SoundEvent sound : all()) {
      event.getRegistry().register(sound);
    }
  }

  private static SoundEvent[] all() {
    return new SoundEvent[] {
      BEACON_POWER_SELECT,
      CHISELED_BOOKSHELF_BREAK,
      CHISELED_BOOKSHELF_FALL,
      CHISELED_BOOKSHELF_HIT,
      CHISELED_BOOKSHELF_INSERT,
      CHISELED_BOOKSHELF_INSERT_ENCHANTED,
      CHISELED_BOOKSHELF_PICKUP,
      CHISELED_BOOKSHELF_PICKUP_ENCHANTED,
      CHISELED_BOOKSHELF_PLACE,
      CHISELED_BOOKSHELF_STEP
    };
  }

  private static SoundEvent create(String name) {
    ResourceLocation location = new ResourceLocation(ImmersiveEnchanting.MODID, name);
    return new SoundEvent(location).setRegistryName(location);
  }
}
