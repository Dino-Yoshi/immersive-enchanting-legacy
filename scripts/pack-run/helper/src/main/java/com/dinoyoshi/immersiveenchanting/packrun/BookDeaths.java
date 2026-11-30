package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;

/**
 * Gives a player an enchanted book, lets a zombie pick up a second one, and records the NBT of each
 * book that comes out again. A player's death drop is checked by killing the player with the book
 * in the inventory and respawning it. Each mode runs the whole check.
 */
final class BookDeaths {

  private static final String PICKUP = "updateEquipmentIfNeeded";
  private static final String PICKUP_SRG = "func_175445_a";

  private BookDeaths() {}

  /** Sets the flat world's rules for the pickups, then gives each mode its own pickup step. */
  static void pickups(Steps steps, MinecraftServer server) throws Exception {
    steps.call(
        "book setup",
        () -> {
          server.getWorld(0).getGameRules().setOrCreateGameRule("keepInventory", "false");
          return null;
        });
    for (String mode : BookMode.MODES) {
      steps.step(
          "book pickup " + mode,
          () ->
              steps.rows(
                  "book pickup " + mode, () -> Collections.singletonList(pickup(server, mode))));
    }
  }

  /**
   * Kills the player in each mode, last among the flat steps. Each death respawns the player, which
   * the connection must take on too, so the next death is on the live entity.
   */
  static void deaths(Steps steps, MinecraftServer server) throws Exception {
    for (String mode : BookMode.MODES) {
      steps.step(
          "book death " + mode,
          () ->
              steps.rows(
                  "book death " + mode, () -> Collections.singletonList(death(server, mode))));
    }
  }

  private static String pickup(MinecraftServer server, String mode) {
    BookMode.set(mode);
    WorldServer world = FlatRolls.world(server);
    EntityPlayerMP player = FlatRolls.player(server);
    Method pickUp = Reflect.method(EntityLiving.class, EntityItem.class, PICKUP, PICKUP_SRG);
    ItemStack book = enchantedBook();
    String before = nbt(book);
    EntityZombie zombie = new EntityZombie(world);
    zombie.setLocationAndAngles(player.posX + 2, player.posY, player.posZ, 0F, 0F);
    world.spawnEntity(zombie);
    EntityItem ground = new EntityItem(world, zombie.posX, zombie.posY, zombie.posZ, book.copy());
    world.spawnEntity(ground);
    zombie.setCanPickUpLoot(true);
    Reflect.invoke(pickUp, zombie, ground);
    Set<Integer> itemsBefore = Drops.itemIds(world);
    zombie.attackEntityFrom(DamageSource.causePlayerDamage(player), Float.MAX_VALUE);
    return "pickup\t" + mode + "\t" + before + "\t" + joined(Drops.since(world, itemsBefore));
  }

  private static String death(MinecraftServer server, String mode) {
    BookMode.set(mode);
    WorldServer world = FlatRolls.world(server);
    EntityPlayerMP player = FlatRolls.player(server);
    player.inventory.clear();
    ItemStack book = enchantedBook();
    String before = nbt(book);
    player.inventory.addItemStackToInventory(book);
    Set<Integer> itemsBefore = Drops.itemIds(world);
    player.onDeath(DamageSource.OUT_OF_WORLD);
    String row = "death\t" + mode + "\t" + before + "\t" + joined(Drops.since(world, itemsBefore));
    EntityPlayerMP respawned = server.getPlayerList().recreatePlayerEntity(player, 0, false);
    respawned.connection.player = respawned;
    return row;
  }

  /** The book the checks use: one stored sharpness, as the stored-book check in the OTG world. */
  static ItemStack enchantedBook() {
    return ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(Enchantments.SHARPNESS, 1));
  }

  /** The NBT of a stack, which the record compares: any change to a book shows in it. */
  static String nbt(ItemStack stack) {
    return stack.writeToNBT(new NBTTagCompound()).toString();
  }

  private static String joined(List<ItemStack> stacks) {
    List<String> keys = new ArrayList<>();
    for (ItemStack stack : stacks) {
      keys.add(nbt(stack));
    }
    return String.join("+", keys);
  }
}
