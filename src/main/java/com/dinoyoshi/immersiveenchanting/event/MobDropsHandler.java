package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.loot.AddedDrops;
import com.dinoyoshi.immersiveenchanting.loot.EnchantedBookLoot;
import com.dinoyoshi.immersiveenchanting.loot.SpawnedBookRule;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Applies the loot mode to enchanted books that another mod adds to a mob's drops, and to books it
 * spawns into the world while the drop event runs at the mob's spot. The drops are noted when the
 * event starts, and only books added while it runs are converted. Player deaths are left alone, as
 * are the books a mob carried, and no book is converted after another mob dies during the event.
 */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class MobDropsHandler {

  private static final ThreadLocal<Deque<Frame>> FRAMES = ThreadLocal.withInitial(ArrayDeque::new);

  private MobDropsHandler() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
  public static void noteDrops(LivingDropsEvent event) {
    if (event instanceof PlayerDropsEvent || event.getEntity().world.isRemote) {
      return;
    }
    AddedDrops<EntityItem, ItemStack> added =
        new AddedDrops<>(
            event.getDrops(), EntityItem::getItem, ItemStack::copy, ItemStack::areItemStacksEqual);
    FRAMES.get().push(new Frame(event, added));
  }

  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
  public static void convertAddedBooks(LivingDropsEvent event) {
    Frame frame = take(event);
    if (frame == null || event.isCanceled()) {
      return;
    }
    ServerConfig.EnchantedBookLootMode mode = ServerConfig.loot.enchantedBookLootMode;
    if (!EnchantedBookLoot.changesBooks(mode)) {
      return;
    }
    List<EntityItem> drops = event.getDrops();
    if (drops.stream().noneMatch(drop -> isAddedVanillaBook(frame.added, drop))) {
      return;
    }
    List<EntityItem> result = new ArrayList<>(drops.size());
    for (EntityItem drop : drops) {
      if (!isAddedVanillaBook(frame.added, drop)) {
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

  @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
  public static void noteOtherDeath(LivingDeathEvent event) {
    for (Frame frame : FRAMES.get()) {
      if (frame.mob != event.getEntityLiving()) {
        frame.anotherDeath = true;
      }
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
  public static void noteToss(ItemTossEvent event) {
    for (Frame frame : FRAMES.get()) {
      frame.tossed.add(event.getEntityItem());
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void convertSpawnedBook(EntityJoinWorldEvent event) {
    Entity entity = event.getEntity();
    if (!(entity instanceof EntityItem) || event.getWorld().isRemote) {
      return;
    }
    EntityItem drop = (EntityItem) entity;
    ServerConfig.EnchantedBookLootMode mode = ServerConfig.loot.enchantedBookLootMode;
    if (drop.getItem().getItem() != Items.ENCHANTED_BOOK || !EnchantedBookLoot.changesBooks(mode)) {
      return;
    }
    Frame top = FRAMES.get().peek();
    SpawnedBookRule.Facts facts =
        top == null ? SpawnedBookRule.Facts.noFrame() : top.describe(drop);
    if (!SpawnedBookRule.followsMode(facts, MobDropsHandler::postingDrops)) {
      return;
    }
    List<ItemStack> stacks = EnchantedBookLoot.convert(drop.getItem(), mode);
    if (stacks.isEmpty()) {
      event.setCanceled(true);
      return;
    }
    drop.setItem(stacks.get(0));
    for (ItemStack stack : stacks.subList(1, stacks.size())) {
      event.getWorld().spawnEntity(spawnLike(drop, stack));
    }
  }

  /**
   * Whether the thread is inside Forge's posting of a drop event. A frame that a throwing handler
   * left behind is not, so a book spawned later in the tick is not converted by it.
   */
  private static boolean postingDrops() {
    for (StackTraceElement element : new Throwable().getStackTrace()) {
      if (ForgeHooks.class.getName().equals(element.getClassName())
          && "onLivingDrops".equals(element.getMethodName())) {
        return true;
      }
    }
    return false;
  }

  /** Clears the frames at each server tick, so a handler that threw cannot leave one behind. */
  @SubscribeEvent
  public static void clearFrames(TickEvent.ServerTickEvent event) {
    FRAMES.get().clear();
  }

  /** Removes and returns this event's frame, and any frames left above it by nested events. */
  private static Frame take(LivingDropsEvent event) {
    Deque<Frame> frames = FRAMES.get();
    Frame found = null;
    for (Frame frame : frames) {
      if (frame.event == event) {
        found = frame;
        break;
      }
    }
    if (found == null) {
      return null;
    }
    Frame top;
    do {
      top = frames.pop();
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

  /** The state of one drop event on the thread, from its start until it pops. */
  private static final class Frame {
    final LivingDropsEvent event;
    final EntityLivingBase mob;
    final AddedDrops<EntityItem, ItemStack> added;
    final World world;
    final double x;
    final double z;
    final Set<EntityItem> tossed = Collections.newSetFromMap(new IdentityHashMap<>());
    boolean anotherDeath;

    Frame(LivingDropsEvent event, AddedDrops<EntityItem, ItemStack> added) {
      this.event = event;
      this.mob = event.getEntityLiving();
      this.added = added;
      this.world = mob.world;
      this.x = mob.posX;
      this.z = mob.posZ;
    }

    SpawnedBookRule.Facts describe(EntityItem drop) {
      return new SpawnedBookRule.Facts(
          true,
          drop.world == world,
          !drop.addedToChunk,
          drop.posX == x && drop.posZ == z,
          added.isAdded(drop),
          tossed.contains(drop),
          anotherDeath);
    }
  }
}
