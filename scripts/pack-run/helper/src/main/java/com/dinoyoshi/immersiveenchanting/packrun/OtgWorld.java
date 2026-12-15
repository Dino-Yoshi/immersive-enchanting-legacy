package com.dinoyoshi.immersiveenchanting.packrun;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/**
 * Walks the OTG world away from its spawn until it has loaded the generated containers, then opens
 * each one the way a player does, under every book mode. A chest with a stored book is placed by
 * the run and must keep it. Stops at a time cap, which the record reports as a timeout.
 */
final class OtgWorld {

  static final String WORLD_TYPE = "OTG";
  private static final String[] AREA_MODES = {"REPLACE", "REMOVE", "OFF"};

  /** OTG refuses to load a world whose generator options do not hold this mark. */
  static final String GENERATOR_OPTIONS = "OpenTerrainGenerator";

  private static final int VILLAGE_PROBES = 16;
  private static final int PROBE_STEP = 1500;

  /** The library village of the first world, which the later worlds of this process try first. */
  private static BlockPos libraryVillage;

  static final long CAP_SECONDS = Long.getLong("packrun.otgSeconds", 480L);
  private static final int CONTAINERS = 3;
  private static final int SPOTS = 12;
  private static final int SPOT_SPACING = 64;
  private static final long SETTLE_MS = 3000L;
  private static final long SEED_STEP = 0x9E3779B97F4A7C15L;

  private OtgWorld() {}

  static String mode(int index) {
    if (index < 0 || index >= AREA_MODES.length) {
      throw new IllegalArgumentException("no generated-area mode " + index);
    }
    return AREA_MODES[index];
  }

  static String worldName(int index) {
    return "PackRun-" + mode(index);
  }

  static boolean followsMode(int index) {
    return index < 2;
  }

  /**
   * Forgets the dimension settings that the flat world left in OTG, as its own screen does. Without
   * it the new world would reuse them and find no preset. Runs before the world is launched.
   */
  static void forgetFlatWorld() {
    Reflect.call(Reflect.type("com.pg85.otg.OTG"), null, "setDimensionsConfig", (Object) null);
  }

  /** The library seed, read from the file the run script checks. Never logged. */
  static long seed() {
    String path = System.getProperty("packrun.librarySeedFile");
    if (path == null) {
      throw new IllegalStateException("no packrun.librarySeedFile property");
    }
    try {
      String text = new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
      return Long.parseLong(text.trim());
    } catch (IOException e) {
      throw new IllegalStateException("no library seed file", e);
    }
  }

  /** Checks the existing spawn-side containers in the REPLACE world. */
  static void run(Steps steps, MinecraftServer server, long startNanos, Villages.Square village)
      throws Exception {
    BlockPos spawn = steps.call("otg spawn", () -> server.getWorld(0).getSpawnPoint());
    steps.add("spawn\t" + spawn.getX() + "\t" + spawn.getZ());
    Map<BlockPos, String> found = new LinkedHashMap<>();
    for (int spot = 0; spot < SPOTS && found.size() < CONTAINERS && !expired(startNanos); spot++) {
      int at = spot;
      BlockPos stood = steps.call("otg teleport " + spot, () -> teleport(server, at));
      steps.add("spot\t" + spot + "\t" + stood.getX() + "\t" + stood.getZ());
      Thread.sleep(SETTLE_MS);
      found.putAll(steps.call("otg scan " + spot, () -> loots(server, village)));
    }
    List<BlockPos> positions = new ArrayList<>(found.keySet());
    List<String> tables = new ArrayList<>(found.values());
    if (expired(startNanos)) {
      steps.add("otgtimeout\t" + seconds(startNanos) + "\t" + CAP_SECONDS);
    } else {
      steps.add("otgsecs\t" + seconds(startNanos));
    }
    steps.addAll(UnrolledItems.unreadableRows());
    Object saved = steps.call("otg modes", BookMode::save);
    try {
      for (int mode = 0; mode < BookMode.MODES.length; mode++) {
        List<BlockPos> own = ownShare(positions, mode);
        String name = BookMode.MODES[mode];
        steps.step("OTG " + name, () -> openMode(steps, server, name, own, tables));
      }
    } finally {
      steps.call(
          "otg restore modes",
          () -> {
            BookMode.restore(saved);
            return null;
          });
    }
  }

  /**
   * Generates and scans the pack's areas before opening witnessed tables, in the selected mode.
   * Returns the square of the village, or null when no village is near the spawn.
   */
  static Villages.Square generateAreas(
      Steps steps, MinecraftServer server, long startNanos, String mode, boolean followMode)
      throws Exception {
    steps.add("otgopen\t" + seconds(startNanos));
    steps.call(
        "generated set",
        () -> {
          BookMode.setWorldGeneration(mode.equals("OFF") ? "REPLACE" : mode, followMode);
          return null;
        });
    // The village goes first, as in the seed search: a village is not the same after other areas.
    Villages.Square village = generateVillage(steps, server, mode);
    ChunkDriver.run(steps, server, mode);
    steps.rows(
        "generated chests " + mode, () -> GeneratedChests.scan(server, mode, followMode, village));
    if (followMode) {
      steps.rows("generated opened " + mode, () -> GeneratedChests.openWitnesses(server, mode));
    }
    steps.add("areasecs\t" + mode + "\t" + seconds(startNanos) + "\t" + CAP_SECONDS);
    steps.flush();
    return village;
  }

  /**
   * Generates villages near the spawn until one holds a library, and returns the square of the last
   * one it generated, which is the library's when one was found. A seed does not fix which villages
   * hold a library, so the run looks for one instead. It records how many villages it tried,
   * whether the last one holds a library, and how long the generation took.
   */
  private static Villages.Square generateVillage(Steps steps, MinecraftServer server, String mode)
      throws Exception {
    long start = System.nanoTime();
    BlockPos spawn = steps.call("village spawn", () -> server.getWorld(0).getSpawnPoint());
    List<BlockPos> tried = new ArrayList<>();
    BlockPos village = null;
    boolean library = false;
    Set<String> pieces = new TreeSet<>();
    for (int probe = 0; probe < VILLAGE_PROBES && !library; probe++) {
      BlockPos found = probe == 0 && libraryVillage != null ? libraryVillage : null;
      if (found == null) {
        BlockPos from = probeOrigin(spawn, probe);
        found = steps.call("village nearest " + probe, () -> Villages.nearest(server, from));
      }
      if (found == null || seen(tried, found)) {
        continue;
      }
      tried.add(found);
      village = found;
      Villages.generate(steps, server, found, "village");
      BlockPos generated = found;
      pieces = steps.call("village library", () -> Villages.pieceNames(server, generated));
      library = Villages.holdsLibrary(pieces);
    }
    String status = "none";
    Villages.Square square = null;
    if (village != null) {
      libraryVillage = library ? village : null;
      steps.add("villagepieces\t" + mode + "\t" + String.join(",", pieces));
      status = library ? "library" : "nolibrary";
      square = new Villages.Square(village);
    }
    steps.add("village\t" + mode + "\t" + status);
    steps.add("villageprobes\t" + mode + "\t" + tried.size());
    steps.add("villagesecs\t" + mode + "\t" + seconds(start));
    return square;
  }

  /** The first probe starts at the spawn, the others on a widening ring around it. */
  private static BlockPos probeOrigin(BlockPos spawn, int probe) {
    if (probe == 0) {
      return spawn;
    }
    double angle = Math.toRadians(45.0 * (probe - 1));
    int distance = PROBE_STEP * (1 + (probe - 1) / 8);
    return spawn.add(
        (int) Math.round(Math.cos(angle) * distance),
        0,
        (int) Math.round(Math.sin(angle) * distance));
  }

  /** A village already generated this world, told by its square of chunks. */
  private static boolean seen(List<BlockPos> tried, BlockPos village) {
    for (BlockPos other : tried) {
      if (new Villages.Square(other).contains(village)) {
        return true;
      }
    }
    return false;
  }

  /** Each mode opens its own containers: every container goes to one mode, in turn. */
  private static List<BlockPos> ownShare(List<BlockPos> positions, int mode) {
    List<BlockPos> own = new ArrayList<>();
    for (int i = mode; i < positions.size(); i += BookMode.MODES.length) {
      own.add(positions.get(i));
    }
    return own;
  }

  private static BlockPos teleport(MinecraftServer server, int spot) {
    WorldServer world = server.getWorld(0);
    EntityPlayerMP player = (EntityPlayerMP) server.getPlayerList().getPlayers().get(0);
    BlockPos spawn = world.getSpawnPoint();
    int x = spawn.getX() + spot * SPOT_SPACING;
    int z = spawn.getZ();
    BlockPos ground = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
    player.setPositionAndUpdate(x + 0.5, ground.getY(), z + 0.5);
    return new BlockPos(x, ground.getY(), z);
  }

  /**
   * The loot table of each loaded container that still holds one, by position. The generated areas
   * and the village are left out: opening their containers would roll their tables before the scan
   * reads them.
   */
  private static Map<BlockPos, String> loots(MinecraftServer server, Villages.Square village) {
    Map<BlockPos, String> loots = new LinkedHashMap<>();
    for (TileEntity tile : server.getWorld(0).loadedTileEntityList) {
      if (tile instanceof TileEntityLockableLoot) {
        ResourceLocation table = ((TileEntityLockableLoot) tile).getLootTable();
        BlockPos pos = tile.getPos();
        if (table != null && Areas.typeAt(pos, village) == null) {
          loots.put(pos, table.toString());
        }
      }
    }
    return loots;
  }

  /**
   * One mode's containers, each opened in its own call, then its books tables and a stored book.
   */
  private static void openMode(
      Steps steps, MinecraftServer server, String mode, List<BlockPos> own, List<String> tables)
      throws Exception {
    steps.call(
        "otg " + mode + " set",
        () -> {
          BookMode.set(mode);
          return null;
        });
    int opened = 0;
    for (BlockPos pos : own) {
      Opening opening = steps.call("otg " + mode + " open", () -> open(server, mode, pos));
      if (opening.opened) {
        opened++;
      }
      steps.addAll(opening.rows);
    }
    steps.add("containers\t" + mode + "\t" + opened);
    steps.rows("otg " + mode + " stored", () -> Collections.singletonList(stored(server, mode)));
    Set<String> books = new LinkedHashSet<>();
    books.add(TableBooks.STRONGHOLD);
    books.addAll(tables);
    for (String table : books) {
      steps.rows(
          "otg " + mode + " books",
          () ->
              TableBooks.roll(
                  FlatRolls.world(server),
                  FlatRolls.player(server),
                  mode,
                  Collections.singletonList(table)));
    }
  }

  /** Opens the container at the position as a player does, if it still holds a loot table. */
  private static Opening open(MinecraftServer server, String mode, BlockPos pos) {
    TileEntity tile = FlatRolls.world(server).getTileEntity(pos);
    if (!(tile instanceof TileEntityLockableLoot)) {
      return new Opening(false, Collections.emptyList());
    }
    TileEntityLockableLoot container = (TileEntityLockableLoot) tile;
    ResourceLocation table = container.getLootTable();
    if (table == null) {
      return new Opening(false, Collections.emptyList());
    }
    UnrolledItems.Counts before = UnrolledItems.count(container);
    container.fillWithLoot(FlatRolls.player(server));
    List<String> rows = new ArrayList<>();
    rows.add(
        "preroll\t"
            + mode
            + "\t"
            + container.getClass().getName()
            + "\t"
            + table
            + "\t"
            + areaOf(pos)
            + "\t"
            + UnrolledItems.cells(before));
    rows.addAll(contents(container, mode, table.toString()));
    return new Opening(true, rows);
  }

  /** The area a position is in, or "spawn" for a container the spot loop found outside them. */
  private static String areaOf(BlockPos pos) {
    String type = Areas.typeAt(pos.getX(), pos.getZ());
    return type == null ? "spawn" : type;
  }

  /** What one container gave: whether it was opened, and its record rows. */
  private static final class Opening {
    private final boolean opened;
    private final List<String> rows;

    Opening(boolean opened, List<String> rows) {
      this.opened = opened;
      this.rows = rows;
    }
  }

  private static List<String> contents(IInventory inventory, String mode, String table) {
    Map<String, Integer> counts = new TreeMap<>();
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (!stack.isEmpty()) {
        counts.merge(LootRolls.key(stack), stack.getCount(), Integer::sum);
      }
    }
    List<String> rows = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : counts.entrySet()) {
      rows.add(
          "container\t" + mode + "\t" + table + "\t" + entry.getKey() + "\t" + entry.getValue());
    }
    return rows;
  }

  /** Puts a book in a chest with no loot table, opens it, and returns the book before and after. */
  private static String stored(MinecraftServer server, String mode) {
    WorldServer world = FlatRolls.world(server);
    EntityPlayerMP player = FlatRolls.player(server);
    BlockPos pos = world.getTopSolidOrLiquidBlock(player.getPosition().add(4, 0, 4));
    world.setBlockState(pos, Blocks.CHEST.getDefaultState());
    TileEntity tile = world.getTileEntity(pos);
    if (!(tile instanceof TileEntityChest)) {
      throw new IllegalStateException("no chest at " + pos);
    }
    TileEntityChest chest = (TileEntityChest) tile;
    ItemStack book = BookDeaths.enchantedBook();
    String before = BookDeaths.nbt(book);
    chest.setInventorySlotContents(0, book);
    chest.fillWithLoot(player);
    String after = BookDeaths.nbt(chest.getStackInSlot(0));
    world.setBlockToAir(pos);
    return "stored\t" + mode + "\t" + before + "\t" + after;
  }

  private static boolean expired(long startNanos) {
    return seconds(startNanos) > CAP_SECONDS;
  }

  private static long seconds(long startNanos) {
    return (System.nanoTime() - startNanos) / 1_000_000_000L;
  }
}
