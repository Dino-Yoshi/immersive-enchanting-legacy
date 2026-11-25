package com.dinoyoshi.immersiveenchanting.structure;

import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

/**
 * Judges the candidates whose centre lies in each newly populated chunk, and records the first
 * valid candidate of its cell as a pending library. Only the Overworld and the End take libraries.
 * Chunks that generated before the mod are never judged, so their cells stay empty.
 */
public final class LibraryGenerator implements IWorldGenerator {

  private static final int OVERWORLD = 0;
  private static final int END = 1;

  @Override
  public void generate(
      Random random,
      int chunkX,
      int chunkZ,
      World world,
      IChunkGenerator chunkGenerator,
      IChunkProvider chunkProvider) {
    if (!(world instanceof WorldServer)) {
      return;
    }
    for (LibraryType type : typesIn(world.provider.getDimension())) {
      judgeChunk((WorldServer) world, type, chunkX, chunkZ);
    }
  }

  static LibraryType[] typesIn(int dimension) {
    switch (dimension) {
      case OVERWORLD:
        return new LibraryType[] {LibraryType.DESERT, LibraryType.JUNGLE};
      case END:
        return new LibraryType[] {LibraryType.END};
      default:
        return new LibraryType[0];
    }
  }

  private static void judgeChunk(WorldServer world, LibraryType type, int chunkX, int chunkZ) {
    int cellX = LibraryGrid.cellOf(chunkX, type.spacing());
    int cellZ = LibraryGrid.cellOf(chunkZ, type.spacing());
    List<LibrarySite> candidates = LibraryGrid.candidates(world.getSeed(), type, cellX, cellZ);
    LibraryCells cells = LibraryCells.of(world);
    boolean judged = false;
    for (int k = 0; k < candidates.size(); k++) {
      LibrarySite site = candidates.get(k);
      if (centreChunk(site.centreX()) != chunkX || centreChunk(site.centreZ()) != chunkZ) {
        continue;
      }
      cells.record(
          type, cellX, cellZ, k, SiteRules.verdict(type, SiteFactsReader.read(world, site, type)));
      judged = true;
    }
    if (!judged) {
      return;
    }
    OptionalInt winner = LibraryCells.firstPassing(cells.verdicts(type, cellX, cellZ));
    if (winner.isPresent()) {
      LibrarySite site = candidates.get(winner.getAsInt());
      LibraryRecords.of(world)
          .add(
              new LibraryRecord(
                  type, new BlockPos(site.chunkX() * 16, 0, site.chunkZ() * 16), site.rotation()));
    }
  }

  private static int centreChunk(int blockCoordinate) {
    return Math.floorDiv(blockCoordinate, 16);
  }
}
