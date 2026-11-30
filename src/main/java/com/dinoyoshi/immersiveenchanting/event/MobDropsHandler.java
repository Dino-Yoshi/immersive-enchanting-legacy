package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.loot.AddedDrops;
import com.dinoyoshi.immersiveenchanting.loot.EnchantedBookLoot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Applies the loot mode to enchanted books that another mod adds to a mob's drops. The drops are
 * noted when the event starts, and only books added while it runs are converted. Player deaths are
 * left alone, as are the books a mob carried.
 */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class MobDropsHandler {

  private static final ThreadLocal<Deque<Note>> NOTES = ThreadLocal.withInitial(ArrayDeque::new);

  private MobDropsHandler() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
  public static void noteDrops(LivingDropsEvent event) {
    if (event instanceof PlayerDropsEvent || event.getEntity().world.isRemote) {
      return;
    }
    AddedDrops<EntityItem, ItemStack> added =
        new AddedDrops<>(
            event.getDrops(), EntityItem::getItem, ItemStack::copy, ItemStack::areItemStacksEqual);
    NOTES.get().push(new Note(event, added));
  }

  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
  public static void convertAddedBooks(LivingDropsEvent event) {
    Note note = take(event);
    if (note == null || event.isCanceled()) {
      return;
    }
    ServerConfig.EnchantedBookLootMode mode = ServerConfig.loot.enchantedBookLootMode;
    if (!EnchantedBookLoot.changesBooks(mode)) {
      return;
    }
    List<EntityItem> drops = event.getDrops();
    if (drops.stream().noneMatch(drop -> isAddedVanillaBook(note.added, drop))) {
      return;
    }
    List<EntityItem> result = new ArrayList<>(drops.size());
    for (EntityItem drop : drops) {
      if (!isAddedVanillaBook(note.added, drop)) {
        result.add(drop);
        continue;
      }
      for (ItemStack stack : EnchantedBookLoot.convert(drop.getItem(), mode)) {
        result.add(spawnLike(drop, stack));
      }
    }
    drops.clear();
    drops.addAll(result);
  }

  /** Removes and returns this event's note, and any notes left above it by nested events. */
  private static Note take(LivingDropsEvent event) {
    Deque<Note> notes = NOTES.get();
    Note found = null;
    for (Note note : notes) {
      if (note.event == event) {
        found = note;
        break;
      }
    }
    if (found == null) {
      return null;
    }
    Note top;
    do {
      top = notes.pop();
    } while (top != found);
    return found;
  }

  private static boolean isAddedVanillaBook(
      AddedDrops<EntityItem, ItemStack> added, EntityItem drop) {
    return drop.getItem().getItem() == Items.ENCHANTED_BOOK && added.isAdded(drop);
  }

  /**
   * A new drop for the stack, where the original was, moving as it did, with the default pickup.
   */
  private static EntityItem spawnLike(EntityItem original, ItemStack stack) {
    EntityItem drop =
        new EntityItem(original.world, original.posX, original.posY, original.posZ, stack);
    drop.motionX = original.motionX;
    drop.motionY = original.motionY;
    drop.motionZ = original.motionZ;
    drop.setDefaultPickupDelay();
    return drop;
  }

  private static final class Note {
    final LivingDropsEvent event;
    final AddedDrops<EntityItem, ItemStack> added;

    Note(LivingDropsEvent event, AddedDrops<EntityItem, ItemStack> added) {
      this.event = event;
      this.added = added;
    }
  }
}
