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
  public static final SoundEvent ARCANE_MEMORIES = create("arcane_memories");
  public static final SoundEvent BEACON_POWER_SELECT = create("block.beacon.power_select");
  public static final SoundEvent BIBLIOCLASM = create("biblioclasm");
  public static final SoundEvent AMBIENT_UNDERWATER_ENTER = create("ambient.underwater.enter");
  public static final SoundEvent BLOCK_AMETHYST_BLOCK_RESONATE =
      create("block.amethyst_block.resonate");
  public static final SoundEvent BLOCK_CACTUS_FLOWER_BREAK = create("block.cactus_flower.break");
  public static final SoundEvent BLOCK_IRON_BREAK = create("block.iron.break");
  public static final SoundEvent BLOCK_POWDER_SNOW_STEP = create("block.powder_snow.step");
  public static final SoundEvent ENTITY_ALLAY_ITEM_GIVEN = create("entity.allay.item_given");
  public static final SoundEvent ENTITY_AXOLOTL_ATTACK = create("entity.axolotl.attack");
  public static final SoundEvent ENTITY_DOLPHIN_PLAY = create("entity.dolphin.play");
  public static final SoundEvent ENTITY_FISH_SWIM = create("entity.fish.swim");
  public static final SoundEvent ITEM_BOOK_PAGE_TURN = create("item.book.page_turn");
  public static final SoundEvent ITEM_BRUSH_BRUSHING_SAND_COMPLETE =
      create("item.brush.brushing.sand.complete");
  public static final SoundEvent ITEM_SPEAR_ATTACK = create("item.spear.attack");
  public static final SoundEvent VILLAGER_WORK_CARTOGRAPHER =
      create("entity.villager.work_cartographer");

  private ModSounds() {}

  @SubscribeEvent
  public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
    for (SoundEvent sound : all()) {
      event.getRegistry().register(sound);
    }
  }

  private static SoundEvent[] all() {
    return new SoundEvent[] {
      AMBIENT_UNDERWATER_ENTER,
      ARCANE_MEMORIES,
      BEACON_POWER_SELECT,
      BIBLIOCLASM,
      BLOCK_AMETHYST_BLOCK_RESONATE,
      BLOCK_CACTUS_FLOWER_BREAK,
      BLOCK_IRON_BREAK,
      BLOCK_POWDER_SNOW_STEP,
      CHISELED_BOOKSHELF_BREAK,
      CHISELED_BOOKSHELF_FALL,
      CHISELED_BOOKSHELF_HIT,
      CHISELED_BOOKSHELF_INSERT,
      CHISELED_BOOKSHELF_INSERT_ENCHANTED,
      CHISELED_BOOKSHELF_PICKUP,
      CHISELED_BOOKSHELF_PICKUP_ENCHANTED,
      CHISELED_BOOKSHELF_PLACE,
      CHISELED_BOOKSHELF_STEP,
      ENTITY_ALLAY_ITEM_GIVEN,
      ENTITY_AXOLOTL_ATTACK,
      ENTITY_DOLPHIN_PLAY,
      ENTITY_FISH_SWIM,
      ITEM_BOOK_PAGE_TURN,
      ITEM_BRUSH_BRUSHING_SAND_COMPLETE,
      ITEM_SPEAR_ATTACK,
      VILLAGER_WORK_CARTOGRAPHER
    };
  }

  private static SoundEvent create(String name) {
    ResourceLocation location = new ResourceLocation(ImmersiveEnchanting.MODID, name);
    return new SoundEvent(location).setRegistryName(location);
  }
}
