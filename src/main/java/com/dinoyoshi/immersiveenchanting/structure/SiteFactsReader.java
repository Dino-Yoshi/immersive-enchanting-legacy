package com.dinoyoshi.immersiveenchanting.structure;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/**
 * Reads the facts SiteRules needs from a loaded world. It only reads the chunks under the site's
 * centre and footprint and never generates a chunk: vanilla structure overlap is looked up in the
 * structure starts the world already holds.
 */
public final class SiteFactsReader {

  /** Vanilla structures a library must not overlap, by the names the world asks for. */
  private static final String[] OVERWORLD_STRUCTURES = {
    "Village", "Temple", "Mansion", "Monument", "Stronghold"
  };

  private static final String[] END_STRUCTURES = {"EndCity"};

  /** The height the biome is read at, inside the chunk. */
  private static final int BIOME_Y = 64;

  /** Horizontal spacing of the overlap samples, in blocks. Edges are always sampled. */
  private static final int SAMPLE_STEP = 4;

  /**
   * Heights of the overlap samples. Vanilla boxes sit above the ground, so a taiga village can be
   * far above y 64.
   */
  private static final int SAMPLE_MIN_Y = 40;

  private static final int SAMPLE_MAX_Y = 160;
  private static final int SAMPLE_Y_STEP = 8;

  private SiteFactsReader() {}

  /** The facts of a candidate in a loaded world. The centre's chunk must be loaded. */
  public static SiteFacts read(WorldServer world, LibrarySite site, LibraryType type) {
    int centreX = site.centreX();
    int centreZ = site.centreZ();
    String biome =
        world.getBiome(new BlockPos(centreX, BIOME_Y, centreZ)).getRegistryName().toString();
    IBlockState surface = surface(world, centreX, centreZ);
    Material material = surface.getMaterial();
    boolean waterOrLava = material == Material.WATER || material == Material.LAVA;
    boolean endStone = surface.getBlock() == Blocks.END_STONE;
    double distance = Math.sqrt((double) centreX * centreX + (double) centreZ * centreZ);
    return new SiteFacts(
        biome, waterOrLava, distance, endStone, overlapsStructure(world, site, type));
  }

  /** The top block at a column that is not air, a leaf, a plant or wood. */
  private static IBlockState surface(WorldServer world, int x, int z) {
    for (int y = 255; y >= 0; y--) {
      IBlockState state = world.getBlockState(new BlockPos(x, y, z));
      Material material = state.getMaterial();
      if (material != Material.AIR
          && material != Material.LEAVES
          && material != Material.WOOD
          && material != Material.PLANTS
          && material != Material.VINE) {
        return state;
      }
    }
    return Blocks.AIR.getDefaultState();
  }

  /**
   * Whether any sample point of the footprint lies inside a vanilla structure. The lookup reads the
   * structure starts the world holds and loads no chunk.
   */
  private static boolean overlapsStructure(WorldServer world, LibrarySite site, LibraryType type) {
    String[] names = type == LibraryType.END ? END_STRUCTURES : OVERWORLD_STRUCTURES;
    for (BlockPos point : overlapSamples(site)) {
      for (String name : names) {
        if (world.getChunkProvider().isInsideStructure(world, name, point)) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Points over the footprint, on a grid every SAMPLE_STEP blocks with the edges and the centre
   * included, at each sampled height. Pure, so a test can check the coverage.
   */
  static List<BlockPos> overlapSamples(LibrarySite site) {
    int minX = site.chunkX() * 16;
    int minZ = site.chunkZ() * 16;
    int maxX = minX + LibrarySite.sizeX(site.rotation()) - 1;
    int maxZ = minZ + LibrarySite.sizeZ(site.rotation()) - 1;
    List<Integer> xs = axis(minX, maxX);
    xs.add(site.centreX());
    List<Integer> zs = axis(minZ, maxZ);
    zs.add(site.centreZ());
    List<BlockPos> points = new ArrayList<>();
    for (int x : xs) {
      for (int z : zs) {
        for (int y = SAMPLE_MIN_Y; y <= SAMPLE_MAX_Y; y += SAMPLE_Y_STEP) {
          points.add(new BlockPos(x, y, z));
        }
      }
    }
    return points;
  }

  /** Every SAMPLE_STEP from min to max, with max included. */
  private static List<Integer> axis(int min, int max) {
    List<Integer> values = new ArrayList<>();
    for (int value = min; value < max; value += SAMPLE_STEP) {
      values.add(value);
    }
    values.add(max);
    return values;
  }
}
