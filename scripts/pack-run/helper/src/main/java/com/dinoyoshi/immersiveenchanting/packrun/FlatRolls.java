package com.dinoyoshi.immersiveenchanting.packrun;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

/**
 * The flat world's steps, each made of short calls on the server thread. A step that fails leaves
 * its error row and the others still run. The death check runs last, as it respawns the player.
 */
final class FlatRolls {

  static final String DUNGEON = "minecraft:chests/simple_dungeon";
  static final int DUNGEON_ROLLS = 200;
  static final String FISHING = "fishingmadebetter:fishing_combined";
  static final String ZOMBIE = "minecraft:entities/zombie";
  static final int TABLE_ROLLS = 400;
  private static final long AFTER_DEATH_MS = 1000L;

  private FlatRolls() {}

  static void run(MinecraftServer server, Steps steps) throws InterruptedException {
    steps.step(
        "dungeon",
        () ->
            steps.rows(
                "dungeon",
                () -> LootRolls.roll(world(server), player(server), DUNGEON, DUNGEON_ROLLS)));
    steps.step(
        "fishing table",
        () ->
            steps.rows(
                "fishing table",
                () ->
                    LootRolls.rollTable(
                        world(server), player(server), FISHING, TABLE_ROLLS, null)));
    steps.step(
        "zombie table",
        () ->
            steps.rows(
                "zombie table",
                () ->
                    LootRolls.rollTable(
                        world(server),
                        player(server),
                        ZOMBIE,
                        TABLE_ROLLS,
                        new EntityZombie(world(server)))));
    steps.step("champions", () -> ChampionKills.run(steps, server));
    for (InfernalKills.Unit unit : InfernalKills.units()) {
      String name = "infernal " + unit;
      steps.step(
          name,
          () -> steps.rows(name, () -> InfernalKills.run(unit, world(server), player(server))));
    }
    steps.step("fishing catches", () -> Catches.run(steps, server));
    steps.step("book pickups", () -> BookDeaths.pickups(steps, server));
    steps.step("book deaths", () -> BookDeaths.deaths(steps, server));
    Thread.sleep(AFTER_DEATH_MS);
  }

  static WorldServer world(MinecraftServer server) {
    return server.getWorld(0);
  }

  /** The player as it is now: a death replaces the entity. */
  static EntityPlayerMP player(MinecraftServer server) {
    return server.getPlayerList().getPlayers().get(0);
  }
}
