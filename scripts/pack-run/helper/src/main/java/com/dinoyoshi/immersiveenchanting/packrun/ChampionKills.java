package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;

/**
 * Spawns zombies that Champions makes champions of a requested tier, kills each one with the
 * player, and records the tier it spawned at and every stack it dropped. Champions' own capability
 * is set through its NBT name, so this does not depend on Champions' code.
 */
final class ChampionKills {

  static final int TIERS = 5;
  static final int KILLS_PER_TIER = 10;
  private static final String CAPABILITY = "champions:championship";

  private ChampionKills() {}

  /** Must run on the server thread. */
  static List<String> run(MinecraftServer server, WorldServer world, EntityPlayer player) {
    server.setDifficultyForAllWorlds(EnumDifficulty.HARD);
    List<String> rows = new ArrayList<>();
    for (int tier = 1; tier <= TIERS; tier++) {
      Map<String, Integer> drops = new TreeMap<>();
      for (int kill = 0; kill < KILLS_PER_TIER; kill++) {
        EntityZombie zombie = spawn(world, player, tier, kill);
        Set<Integer> itemsBefore = itemIds(world);
        zombie.attackEntityFrom(DamageSource.causePlayerDamage(player), Float.MAX_VALUE);
        rows.add("champion\t" + tier + "\t" + actualTier(zombie));
        collectDrops(world, itemsBefore, drops);
      }
      for (Map.Entry<String, Integer> entry : drops.entrySet()) {
        rows.add("drop\t" + tier + "\t" + entry.getKey() + "\t" + entry.getValue());
      }
    }
    return rows;
  }

  private static EntityZombie spawn(WorldServer world, EntityPlayer player, int tier, int kill) {
    BlockPos ground =
        world.getTopSolidOrLiquidBlock(
            new BlockPos(player.posX + kill * 2 - 9, 0, player.posZ + 8));
    EntityZombie zombie = new EntityZombie(world);
    zombie.readFromNBT(championNbt(tier));
    zombie.setLocationAndAngles(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0F, 0F);
    world.spawnEntity(zombie);
    return zombie;
  }

  private static NBTTagCompound championNbt(int tier) {
    NBTTagCompound championship = new NBTTagCompound();
    championship.setInteger("tier", tier);
    NBTTagCompound caps = new NBTTagCompound();
    caps.setTag(CAPABILITY, championship);
    NBTTagCompound nbt = new NBTTagCompound();
    nbt.setTag("ForgeCaps", caps);
    return nbt;
  }

  private static int actualTier(EntityZombie zombie) {
    NBTTagCompound nbt = new NBTTagCompound();
    zombie.writeToNBT(nbt);
    return nbt.getCompoundTag("ForgeCaps").getCompoundTag(CAPABILITY).getInteger("tier");
  }

  private static Set<Integer> itemIds(WorldServer world) {
    Set<Integer> ids = new HashSet<>();
    for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
      ids.add(item.getEntityId());
    }
    return ids;
  }

  /** Counts the stacks of the items a kill dropped, then removes them from the world. */
  private static void collectDrops(
      WorldServer world, Set<Integer> itemsBefore, Map<String, Integer> drops) {
    for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
      if (itemsBefore.contains(item.getEntityId()) || item.isDead) {
        continue;
      }
      ItemStack stack = item.getItem();
      if (!stack.isEmpty()) {
        drops.merge(LootRolls.key(stack), stack.getCount(), Integer::sum);
      }
      world.removeEntity(item);
    }
  }
}
