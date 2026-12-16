package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.loot.DeferredGeneratedBooks;
import com.dinoyoshi.immersiveenchanting.loot.EnchantedBookLoot;
import com.dinoyoshi.immersiveenchanting.loot.FreshChunks;
import com.dinoyoshi.immersiveenchanting.loot.GeneratedContainer;
import com.dinoyoshi.immersiveenchanting.loot.GenerationScopes;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Converts the vanilla enchanted books that world generation places into a container, whichever mod
 * places it. A scope opens when a chunk starts populating, and the closer, the last world
 * generator, converts the containers the scope found. A chunk that was generated, rather than read
 * from disk, is converted as it loads, and swept at the end of each tick for a few seconds, for
 * structures that are built outside populate. Nothing is opened or converted off the server thread.
 */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class GeneratedChestHandler {

  private static final GenerationScopes<World, TileEntity> SCOPES = new GenerationScopes<>();
  private static final FreshChunks<World, TileEntity> CHUNKS = new FreshChunks<>();

  private GeneratedChestHandler() {}

  @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
  public static void openScope(PopulateChunkEvent.Pre event) {
    if (!onServerThread() || !followsMode()) {
      return;
    }
    World world = event.getWorld();
    SCOPES.open(world, event.getChunkX(), event.getChunkZ(), world.loadedTileEntityList);
  }

  @SubscribeEvent
  public static void noteChunkFromDisk(ChunkDataEvent.Load event) {
    Chunk chunk = event.getChunk();
    CHUNKS.noteDiskRead(chunk.getWorld(), chunk.x, chunk.z);
    if (onServerThread()) {
      SCOPES.readFromDisk(chunk.getWorld(), chunk.x, chunk.z);
    }
  }

  @SubscribeEvent
  public static void convertFreshChunk(ChunkEvent.Load event) {
    Chunk chunk = event.getChunk();
    if (!CHUNKS.takeFresh(onServerThread(), chunk.getWorld(), chunk.x, chunk.z) || !followsMode()) {
      return;
    }
    for (TileEntity tile : chunk.getTileEntityMap().values()) {
      convertGenerated(tile);
    }
  }

  /**
   * Leaves the containers that a fresh chunk already holds when a populate starts next to it, since
   * they are older than the generation, and may be a player's. The chunk is recent from then on, so
   * a populate nested inside this one does not shield what this one adds.
   */
  @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
  public static void protectExisting(PopulateChunkEvent.Pre event) {
    if (!onServerThread() || !followsMode()) {
      return;
    }
    World world = event.getWorld();
    for (int dx = -1; dx <= 1; dx++) {
      for (int dz = -1; dz <= 1; dz++) {
        int x = event.getChunkX() + dx;
        int z = event.getChunkZ() + dz;
        Chunk chunk = world.getChunkProvider().getLoadedChunk(x, z);
        if (chunk != null
            && CHUNKS.isFresh(true, world, x, z)
            && !CHUNKS.isRecent(true, world, x, z)) {
          chunk.getTileEntityMap().values().forEach(tile -> CHUNKS.shield(true, tile));
        }
        CHUNKS.refresh(true, world, x, z);
      }
    }
  }

  /** Makes the fresh chunks around a populated chunk recent again, for what it added to them. */
  @SubscribeEvent(receiveCanceled = true)
  public static void sweepAfterPopulate(PopulateChunkEvent.Post event) {
    if (!onServerThread()) {
      return;
    }
    for (int dx = -1; dx <= 1; dx++) {
      for (int dz = -1; dz <= 1; dz++) {
        CHUNKS.refresh(true, event.getWorld(), event.getChunkX() + dx, event.getChunkZ() + dz);
      }
    }
  }

  @SubscribeEvent
  public static void forgetChunk(ChunkEvent.Unload event) {
    Chunk chunk = event.getChunk();
    CHUNKS.forget(onServerThread(), chunk.getWorld(), chunk.x, chunk.z);
  }

  /**
   * Converts the containers a structure adds to a fresh chunk after the chunk's load event, as one
   * built while its chunk generates does. Only chunks that were fresh, or next to a populate, in
   * the last few ticks are swept.
   */
  @SubscribeEvent
  public static void sweepFreshChunks(TickEvent.ServerTickEvent event) {
    if (event.phase != TickEvent.Phase.END || !onServerThread()) {
      return;
    }
    if (followsMode() && CHUNKS.hasRecent()) {
      for (WorldServer world : FMLCommonHandler.instance().getMinecraftServerInstance().worlds) {
        for (TileEntity tile : new ArrayList<>(world.loadedTileEntityList)) {
          BlockPos pos = tile.getPos();
          if (CHUNKS.isRecent(true, world, pos.getX() >> 4, pos.getZ() >> 4)
              && CHUNKS.claimForSweep(true, tile)
              && !DeferredGeneratedBooks.mark(tile)) {
            convert(tile);
          }
        }
      }
    }
    CHUNKS.advance(true);
  }

  /** Drops any scope a failed generator left open, so it cannot match a later chunk. */
  @SubscribeEvent
  public static void dropScopes(TickEvent.ServerTickEvent event) {
    if (event.phase == TickEvent.Phase.END) {
      SCOPES.dropAll();
    }
  }

  private static boolean followsMode() {
    return ServerConfig.loot.worldGenBooksFollowMode
        && EnchantedBookLoot.changesBooks(ServerConfig.loot.enchantedBookLootMode);
  }

  private static boolean onServerThread() {
    MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
    return server != null && server.isCallingFromMinecraftThread();
  }

  /** Hands a generated container to the conversion, unless either path has handled it already. */
  private static void convertGenerated(TileEntity tile) {
    if (CHUNKS.claim(onServerThread(), tile) && !DeferredGeneratedBooks.mark(tile)) {
      convert(tile);
    }
  }

  private static void convert(TileEntity tile) {
    try {
      GeneratedContainer.convertBooks(tile, ServerConfig.loot.enchantedBookLootMode);
    } catch (RuntimeException e) {
      ImmersiveEnchanting.LOGGER.warn(
          "Could not convert the books in a generated container at {}", tile.getPos(), e);
    }
  }

  /**
   * The last world generator, which closes the chunk's scope. It is registered with the highest
   * weight, so it runs after every other generator.
   */
  public static final class Closer implements IWorldGenerator {

    @Override
    public void generate(
        Random random,
        int chunkX,
        int chunkZ,
        World world,
        IChunkGenerator chunkGenerator,
        IChunkProvider chunkProvider) {
      if (!onServerThread()) {
        return;
      }
      List<TileEntity> added =
          SCOPES.close(
              world,
              chunkX,
              chunkZ,
              world.loadedTileEntityList,
              tile ->
                  GenerationScopes.chunkKey(tile.getPos().getX() >> 4, tile.getPos().getZ() >> 4));
      if (!followsMode()) {
        return;
      }
      for (TileEntity tile : added) {
        convertGenerated(tile);
      }
    }
  }
}
