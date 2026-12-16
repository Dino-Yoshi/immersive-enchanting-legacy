package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.fml.common.registry.GameRegistry;

/**
 * Asks the server for the pack run's chunk targets through its chunk provider, a few per tick, each
 * with the neighbours its population needs. A world generator with the highest weight marks every
 * chunk it sees, so a target counts as generated only when its generators ran. The populated flag
 * does not prove it, since it is set before generation starts.
 */
final class ChunkDriver {

  private static final int PER_CALL = 6;

  /** A batch's first area generates many neighbours, which takes far longer on a loaded machine. */
  private static final long BATCH_TIMEOUT_SECONDS = 180L;

  /** The 3x3 block around a target, the target last. */
  private static final int[][] LOAD_ORDER = {
    {-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}, {0, 0}
  };

  private static final Set<ChunkPos> finished = new HashSet<>();
  private static long generationNanos;

  private ChunkDriver() {}

  /** Registers the marking generator. Called once, when the mod loads. */
  static void register() {
    GameRegistry.registerWorldGenerator(
        (random, chunkX, chunkZ, world, chunkGenerator, chunkProvider) -> {
          if (world.provider.getDimension() == 0) {
            finished.add(new ChunkPos(chunkX, chunkZ));
          }
        },
        Integer.MAX_VALUE);
  }

  /** The time the last run spent asking for chunks, without the waits between its batches. */
  static long generationNanos() {
    return generationNanos;
  }

  /** Generates every target, then records and returns how many finished. */
  static long run(Steps steps, MinecraftServer server, String mode) throws Exception {
    List<Areas.Target> targets = Areas.targets();
    finished.clear();
    generationNanos = 0;
    for (int from = 0; from < targets.size(); from += PER_CALL) {
      List<Areas.Target> batch = targets.subList(from, Math.min(from + PER_CALL, targets.size()));
      steps.call(
          "chunks " + from,
          BATCH_TIMEOUT_SECONDS,
          () -> {
            long start = System.nanoTime();
            generate(server, batch);
            generationNanos += System.nanoTime() - start;
            return null;
          });
    }
    long done = targets.stream().filter(ChunkDriver::isFinished).count();
    steps.add("areachunks\t" + mode + "\t" + done + "\t" + targets.size());
    if (mode.equals("REPLACE")) {
      steps.add("chunks\t" + done + "\t" + targets.size());
    }
    return done;
  }

  private static boolean isFinished(Areas.Target target) {
    return finished.contains(new ChunkPos(target.chunkX, target.chunkZ));
  }

  /** Loads the 3x3 block around a chunk, the chunk last, so that its population runs. */
  static void loadAround(ChunkProviderServer provider, int chunkX, int chunkZ) {
    for (int[] offset : LOAD_ORDER) {
      provider.provideChunk(chunkX + offset[0], chunkZ + offset[1]);
    }
  }

  private static void generate(MinecraftServer server, List<Areas.Target> batch) {
    ChunkProviderServer provider = (ChunkProviderServer) server.getWorld(0).getChunkProvider();
    for (Areas.Target target : batch) {
      loadAround(provider, target.chunkX, target.chunkZ);
      if (!isFinished(target)) {
        throw new IllegalStateException(
            "a chunk target in the " + target.type + " areas did not finish generating");
      }
    }
  }
}
