package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;

/**
 * The village the pack run checks: the nearest village, the square of chunks generated around it,
 * and whether it holds a VillageLargeLibrary. The seed search and the village area both use it.
 */
final class Villages {

  static final String LIBRARY = "VillageLargeLibrary";
  private static final String VILLAGE = "Village";
  private static final String PIECE =
      "ivorius.reccomplex.world.gen.feature.villages.GenericVillagePiece";

  /** Chunks each side of the village's chunk that are generated. */
  static final int RADIUS = 4;

  private static final long ROW_TIMEOUT_SECONDS = 180L;

  private Villages() {}

  /** The nearest village to a position, the call that /locate village makes. */
  static BlockPos nearest(MinecraftServer server, BlockPos from) {
    WorldServer world = server.getWorld(0);
    return provider(server).getNearestStructurePos(world, VILLAGE, from, false);
  }

  /** Generates the square around a village, one row of chunks per call, on the server thread. */
  static void generate(Steps steps, MinecraftServer server, BlockPos village, String label)
      throws Exception {
    int centreX = village.getX() >> 4;
    int centreZ = village.getZ() >> 4;
    for (int x = -RADIUS; x <= RADIUS; x++) {
      int chunkX = centreX + x;
      steps.call(
          label + " chunks " + x,
          ROW_TIMEOUT_SECONDS,
          () -> {
            generateRow(server, chunkX, centreZ);
            return null;
          });
    }
  }

  /** The village holds a library when one of its Recurrent Complex pieces names one. */
  static boolean holdsLibrary(Set<String> pieceNames) {
    return pieceNames.stream().anyMatch(name -> name.contains(LIBRARY));
  }

  /**
   * The piece names of every village start whose bounds touch the generated square. A Recurrent
   * Complex piece gives its structure ID, any other piece its class name.
   */
  static Set<String> pieceNames(MinecraftServer server, BlockPos village) throws Exception {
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

  private static void generateRow(MinecraftServer server, int chunkX, int centreZ) {
    ChunkProviderServer provider = provider(server);
    for (int z = -RADIUS; z <= RADIUS; z++) {
      ChunkDriver.loadAround(provider, chunkX, centreZ + z);
    }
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

  /** The chunks a village's generation covers: the village's chunk and RADIUS each side of it. */
  static final class Square {
    private final int centreX;
    private final int centreZ;

    Square(BlockPos village) {
      this.centreX = village.getX() >> 4;
      this.centreZ = village.getZ() >> 4;
    }

    boolean contains(BlockPos pos) {
      return Math.abs((pos.getX() >> 4) - centreX) <= RADIUS
          && Math.abs((pos.getZ() >> 4) - centreZ) <= RADIUS;
    }
  }
}
