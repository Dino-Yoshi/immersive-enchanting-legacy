package com.dinoyoshi.immersiveenchanting.packrun;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/** Places the zombies the kill checks spawn, and kills them the way a player does. */
final class Zombies {

  private Zombies() {}

  /** A zombie on the ground near the player, shifted along the row by its kill index. */
  static EntityZombie at(WorldServer world, EntityPlayer player, int kill) {
    BlockPos ground =
        world.getTopSolidOrLiquidBlock(
            new BlockPos(player.posX + kill * 2 - 9, 0, player.posZ + 8));
    EntityZombie zombie = new EntityZombie(world);
    zombie.setLocationAndAngles(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0F, 0F);
    return zombie;
  }

  /** Player damage, so the mob counts as recently hit and its drops are made. */
  static void kill(EntityZombie zombie, EntityPlayer player) {
    zombie.attackEntityFrom(DamageSource.causePlayerDamage(player), Float.MAX_VALUE);
  }
}
