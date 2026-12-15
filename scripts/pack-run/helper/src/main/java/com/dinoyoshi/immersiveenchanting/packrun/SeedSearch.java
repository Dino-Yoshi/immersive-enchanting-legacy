package com.dinoyoshi.immersiveenchanting.packrun;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;

/**
 * Searches test seeds for one whose nearest village holds a VillageLargeLibrary. Each try is one
 * fresh OTG world, and each try runs on the server thread. The village is the one
 * getNearestStructurePos returns for "Village", the call that /locate village makes. A square of
 * chunks around it is generated. The village holds a library when one of its Recurrent Complex
 * pieces has a structure ID that names VillageLargeLibrary. The seed goes to a private file and is
 * never printed or logged.
 */
final class SeedSearch {

  static final String LIBRARY = "VillageLargeLibrary";
  private static final String VILLAGE = "Village";
  private static final String PIECE =
      "ivorius.reccomplex.world.gen.feature.villages.GenericVillagePiece";

  /** Chunks each side of the village's chunk that are generated. */
  private static final int RADIUS = 4;

  private static final long ROW_TIMEOUT_SECONDS = 180L;
  private static final long SEED_BASE = 0x5EEDL;
  private static final long GOLDEN = 0x9E3779B97F4A7C15L;

  private static long startNanos;

  private SeedSearch() {}

  static boolean enabled() {
    return Boolean.getBoolean("packrun.search");
  }

  /** The most tries the search makes before it stops without a seed. */
  static int tries() {
    return Integer.getInteger("packrun.search.tries", 40);
  }

  /** The index of the first try of this process. A long search runs in several processes. */
  static int start() {
    return Integer.getInteger("packrun.search.start", 0);
  }

  /** The most tries one process makes, since each fresh world leaves memory behind. */
  static int batch() {
    return Integer.getInteger("packrun.search.batch", 8);
  }

  static void begin() {
    startNanos = System.nanoTime();
  }

  static String worldName(int index) {
    return "PackRunSearch-" + index;
  }

  /** The seed of one try: a SplitMix64 step over the try's index, so each try differs. */
  static long seed(int index) {
    long z = SEED_BASE + (index + 1) * GOLDEN;
    z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
    z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
    return z ^ (z >>> 31);
  }

  /** Runs one try, and returns whether the nearest village holds a library. */
  static boolean attempt(Steps steps, MinecraftServer server, int index) throws Exception {
    BlockPos spawn = steps.call("search spawn", () -> server.getWorld(0).getSpawnPoint());
    BlockPos village = steps.call("search village", () -> nearestVillage(server, spawn));
    String verdict = "novillage";
    boolean found = false;
    if (village != null) {
      int centreX = village.getX() >> 4;
      int centreZ = village.getZ() >> 4;
      for (int x = -RADIUS; x <= RADIUS; x++) {
        int chunkX = centreX + x;
        steps.call(
            "search chunks " + x,
            ROW_TIMEOUT_SECONDS,
            () -> {
              generateRow(server, chunkX, centreZ);
              return null;
            });
      }
      Set<String> ids = steps.call("search library", () -> pieceIds(server, village));
      found = ids.stream().anyMatch(id -> id.contains(LIBRARY));
      verdict = found ? "library" : "nolibrary";
      steps.add("search\tpieces\t" + index + "\t" + String.join(",", ids));
    }
    steps.add("search\ttry\t" + index + "\t" + verdict);
    return found;
  }

  /** Writes the seed file and the result file for the try that found a library. */
  static void keep(int index, Steps steps) throws IOException {
    long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - startNanos);
    Path seedFile = Paths.get(System.getProperty("packrun.search.seedFile"));
    Files.deleteIfExists(seedFile);
    Files.createFile(
        seedFile,
        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
    Files.write(seedFile, (seed(index) + "\n").getBytes(StandardCharsets.US_ASCII));
    Path result = Paths.get(System.getProperty("packrun.search.result"));
    Files.write(
        result,
        Arrays.asList("seconds\t" + seconds, "tries\t" + (index + 1)),
        StandardCharsets.UTF_8);
    steps.add("search\tfound\t" + (index + 1) + "\t" + seconds);
  }

  private static BlockPos nearestVillage(MinecraftServer server, BlockPos from) {
    WorldServer world = server.getWorld(0);
    return provider(server).getNearestStructurePos(world, VILLAGE, from, false);
  }

  private static void generateRow(MinecraftServer server, int chunkX, int centreZ) {
    ChunkProviderServer provider = provider(server);
    for (int z = -RADIUS; z <= RADIUS; z++) {
      ChunkDriver.loadAround(provider, chunkX, centreZ + z);
    }
  }

  /**
   * The piece names of every village start whose bounds touch the generated square. A Recurrent
   * Complex piece gives its structure ID, any other piece its class name.
   */
  private static Set<String> pieceIds(MinecraftServer server, BlockPos village) throws Exception {
    Set<String> ids = new TreeSet<>();
    Collection<Object> starts = new ArrayList<>();
    Field map = Reflect.field(MapGenStructure.class, "structureMap", "field_75053_d");
    for (MapGenStructure generator : withWrapped(villageGenerator(server))) {
      starts.addAll(((Map<?, ?>) map.get(generator)).values());
    }
    Field components = Reflect.field(StructureStart.class, "components", "field_75075_a");
    Class<?> piece = Reflect.type(PIECE);
    Field id = Reflect.field(piece, "structureID");
    int minX = (village.getX() >> 4) - RADIUS;
    int maxX = (village.getX() >> 4) + RADIUS;
    int minZ = (village.getZ() >> 4) - RADIUS;
    int maxZ = (village.getZ() >> 4) + RADIUS;
    for (Object value : starts) {
      StructureStart start = (StructureStart) value;
      StructureBoundingBox box = start.getBoundingBox();
      if (box.maxX >> 4 < minX
          || box.minX >> 4 > maxX
          || box.maxZ >> 4 < minZ
          || box.minZ >> 4 > maxZ) {
        continue;
      }
      for (Object component : (List<?>) components.get(start)) {
        ids.add(
            piece.isInstance(component)
                ? String.valueOf(id.get(component))
                : "c:" + component.getClass().getSimpleName());
      }
    }
    return ids;
  }

  /**
   * The generator and the generators it wraps, found through its fields. Recurrent Complex wraps a
   * village generator in a hook that holds the real one, and the real one keeps the starts.
   */
  private static List<MapGenStructure> withWrapped(MapGenStructure generator) throws Exception {
    List<MapGenStructure> all = new ArrayList<>();
    all.add(generator);
    for (int i = 0; i < all.size() && all.size() < 8; i++) {
      Object holder = all.get(i);
      for (Class<?> type = holder.getClass(); type != null; type = type.getSuperclass()) {
        for (Field field : type.getDeclaredFields()) {
          field.setAccessible(true);
          Object inner = field.get(holder);
          if (inner instanceof MapGenStructure && !all.contains(inner)) {
            all.add((MapGenStructure) inner);
          }
        }
      }
    }
    return all;
  }

  /**
   * The village structure generator, found among the fields of the chunk generator, or among the
   * fields of an OTG object it holds, such as the world.
   */
  private static MapGenStructure villageGenerator(MinecraftServer server) throws Exception {
    Object generator =
        Reflect.field(ChunkProviderServer.class, "chunkGenerator", "field_186029_c")
            .get(provider(server));
    MapGenStructure found = villageIn(generator);
    for (Class<?> type = generator.getClass();
        found == null && type != null;
        type = type.getSuperclass()) {
      for (Field field : type.getDeclaredFields()) {
        field.setAccessible(true);
        Object value = field.get(generator);
        if (value != null && value.getClass().getName().startsWith("com.pg85.")) {
          found = villageIn(value);
          if (found != null) {
            break;
          }
        }
      }
    }
    if (found == null) {
      throw new IllegalStateException("no village generator in " + generator.getClass());
    }
    return found;
  }

  private static MapGenStructure villageIn(Object holder) throws Exception {
    for (Class<?> type = holder.getClass(); type != null; type = type.getSuperclass()) {
      for (Field field : type.getDeclaredFields()) {
        field.setAccessible(true);
        Object value = field.get(holder);
        if (value instanceof MapGenStructure
            && ((MapGenStructure) value).getStructureName().contains(VILLAGE)) {
          return (MapGenStructure) value;
        }
      }
    }
    return null;
  }

  private static ChunkProviderServer provider(MinecraftServer server) {
    return (ChunkProviderServer) server.getWorld(0).getChunkProvider();
  }
}
