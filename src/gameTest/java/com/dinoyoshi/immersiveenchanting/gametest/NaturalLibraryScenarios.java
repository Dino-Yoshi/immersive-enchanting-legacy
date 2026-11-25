package com.dinoyoshi.immersiveenchanting.gametest;

import static com.dinoyoshi.immersiveenchanting.gametest.LibraryScenarios.awaitBuilt;
import static com.dinoyoshi.immersiveenchanting.gametest.LibraryScenarios.census;
import static com.dinoyoshi.immersiveenchanting.gametest.LibraryScenarios.field;
import static com.dinoyoshi.immersiveenchanting.gametest.LibraryScenarios.find;
import static com.dinoyoshi.immersiveenchanting.gametest.LibraryScenarios.query;

import com.dinoyoshi.immersiveenchanting.gametest.LibraryScenarios.Record;
import com.dinoyoshi.immersiveenchanting.structure.LibrarySite;
import com.dinoyoshi.immersiveenchanting.structure.LibraryType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Rotation;

/**
 * Scenarios for natural generation on the worldgen server: a default world with a fixed seed, where
 * the player walks to candidate chunks and the test command reports their verdicts. The cells are
 * found by the biome provider, so the scenarios only read what the world generated.
 */
final class NaturalLibraryScenarios {

  private static final int SCAN_RADIUS = 3;
  private static final int CELL_LIMIT = 4;
  private static final int CANDIDATES = 8;

  /** Chunk offsets of the neighbours population needs: +x, +z and +x+z. */
  private static final int[][] NEIGHBOURS = {{1, 0}, {0, 1}, {1, 1}};

  private static final int VISIT_ATTEMPTS = 90;
  private static final int VERDICT_ATTEMPTS = 60;
  private static final int BUILD_TICKS = 20;
  private static final int HEIGHT = 26;
  private static final int SHELVES = 85;
  private static final int END_MIN_DISTANCE = 1024;
  private static final int FAR_CHUNKS = 12;
  private static final int FAR_STEP_CHUNKS = 24;
  private static final double FAR_BLOCKS = 320;
  private static final int OVERWORLD = 0;
  private static final int END = 1;
  private static final int NETHER = -1;

  private static final Set<String> LIBRARY_BIOMES =
      new HashSet<>(
          Arrays.asList(
              "minecraft:desert",
              "minecraft:desert_hills",
              "minecraft:jungle",
              "minecraft:jungle_hills",
              "minecraft:jungle_edge"));

  private NaturalLibraryScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "worldgen-library-desert-generates-and-builds",
            NaturalLibraryScenarios::desertGeneratesAndBuilds),
        new Scenario(
            "worldgen-library-plains-cell-stays-empty", NaturalLibraryScenarios::plainCellEmpty),
        new Scenario(
            "worldgen-library-water-candidate-skipped",
            NaturalLibraryScenarios::waterCandidateSkipped),
        new Scenario(
            "worldgen-library-village-overlap-skipped", NaturalLibraryScenarios::villageOverlap),
        new Scenario(
            "worldgen-library-end-beyond-1024-over-end-stone",
            NaturalLibraryScenarios::endBeyond1024),
        new Scenario("worldgen-library-nether-gets-none", NaturalLibraryScenarios::netherGetsNone),
        new Scenario(
            "worldgen-library-unknown-earlier-verdict-waits",
            NaturalLibraryScenarios::unknownEarlierVerdictWaits));
  }

  /** A desert cell that resolves to a candidate is built, with its 85 shelves. */
  private static String desertGeneratesAndBuilds(Harness h) throws Exception {
    prepare(h);
    Entry entry = scanned(h, LibraryType.DESERT).get(0);
    Cell cell = resolveCell(h, LibraryType.DESERT, OVERWORLD, entry);
    h.check(cell.resolved >= 0, "the desert cell " + entry + " never resolved: " + cell.reply);
    h.check(
        "PENDING".equals(cell.record) || "BUILT".equals(cell.record),
        "no record at the resolved candidate: " + cell.reply);
    Site winner = cell.sites.get(cell.resolved);
    h.check(LIBRARY_BIOMES.contains(winner.biome), "the winner is in " + winner.biome);

    Record built = awaitBuilt(h, LibraryType.DESERT, winner.chunkX * 16, winner.chunkZ * 16);
    int sizeX = LibrarySite.sizeX(rotation(built.degrees));
    int sizeZ = LibrarySite.sizeZ(rotation(built.degrees));
    int shelves =
        field(query(h, census(built.x, built.y, built.z, sizeX, HEIGHT, sizeZ)), "shelves");
    h.check(shelves == SHELVES, "the library has " + shelves + " shelves, not " + SHELVES);
    return "desert cell "
        + entry.cellX
        + ","
        + entry.cellZ
        + " resolved at candidate "
        + cell.resolved
        + ", built with "
        + SHELVES
        + " shelves";
  }

  /** A cell whose candidates are all in plains gets no record, once every candidate is judged. */
  private static String plainCellEmpty(Harness h) throws Exception {
    prepare(h);
    Entry plain = null;
    List<Site> sites = null;
    for (int cellX = -SCAN_RADIUS; cellX <= SCAN_RADIUS && plain == null; cellX++) {
      for (int cellZ = -SCAN_RADIUS; cellZ <= SCAN_RADIUS && plain == null; cellZ++) {
        List<Site> candidates = naturalSites(h, LibraryType.DESERT, cellX, cellZ);
        if (candidates.stream().noneMatch(s -> LIBRARY_BIOMES.contains(s.biome))) {
          plain = new Entry(cellX, cellZ, 0, 0, 0);
          sites = candidates;
        }
      }
    }
    h.check(plain != null, "no plains-only cell within " + SCAN_RADIUS + " cells of the origin");
    Cell cell = resolveCell(h, LibraryType.DESERT, OVERWORLD, plain, sites);
    h.check(cell.resolved < 0, "a plains cell resolved: " + cell.reply);
    for (Site site : sites) {
      h.check(
          find(query(h, "records"), LibraryType.DESERT, site.chunkX * 16, site.chunkZ * 16) == null,
          "a plains candidate has a record: " + cell.reply);
    }
    return "cell " + plain.cellX + "," + plain.cellZ + " judged in full, no record";
  }

  /**
   * A candidate on water or lava is refused and a later one is tried. Walks the desert cells until
   * one shows a water verdict before its resolved candidate. If none does, the fallback is a cell
   * whose earlier candidate is in the wrong biome, which the scenario reports as the fallback.
   */
  private static String waterCandidateSkipped(Harness h) throws Exception {
    prepare(h);
    String fallback = null;
    int tried = 0;
    for (Entry entry : scanned(h, LibraryType.DESERT)) {
      if (tried++ >= CELL_LIMIT) {
        break;
      }
      Cell cell = resolveCell(h, LibraryType.DESERT, OVERWORLD, entry);
      for (int k = 0; k < cell.resolved; k++) {
        if ("WATER_OR_LAVA".equals(cell.verdicts[k])) {
          return "cell "
              + entry.cellX
              + ","
              + entry.cellZ
              + " candidate "
              + k
              + " is on water, the record is at candidate "
              + cell.resolved;
        }
      }
      if (fallback == null && cell.resolved > 0 && "WRONG_BIOME".equals(cell.verdicts[0])) {
        fallback =
            "cell "
                + entry.cellX
                + ","
                + entry.cellZ
                + " skipped candidate 0 by biome, the record is at candidate "
                + cell.resolved;
      }
    }
    h.check(fallback != null, "no cell in " + CELL_LIMIT + " showed a skipped candidate");
    return "no water candidate in " + CELL_LIMIT + " cells; fallback: " + fallback;
  }

  /**
   * A footprint on a village reads as a structure overlap, and a footprint far from every village
   * does not. This reads the world's facts directly, so it does not depend on the verdict order.
   */
  private static String villageOverlap(Harness h) throws Exception {
    prepare(h);
    String village = query(h, "village 0 0");
    h.check(!"none".equals(village), "no village found from the origin");
    int[] onVillage = chunkOf(village);
    visit(h, onVillage[0], onVillage[1]);
    String overlapping = query(h, "facts desert " + onVillage[0] + " " + onVillage[1] + " 0");
    h.check(
        overlapping.contains(" structure=true"),
        "the footprint on the village chunk "
            + onVillage[0]
            + ","
            + onVillage[1]
            + " reads "
            + overlapping);

    int[] far = farFromVillages(h, onVillage);
    visit(h, far[0], far[1]);
    String clear = query(h, "facts desert " + far[0] + " " + far[1] + " 0");
    h.check(
        clear.contains(" structure=false"),
        "the footprint far from villages at chunk " + far[0] + "," + far[1] + " reads " + clear);
    return "footprint on the village reads structure=true, a footprint "
        + (int) FAR_BLOCKS
        + "+ blocks from any village reads structure=false";
  }

  /** The first chunk, stepping away from a village, with no village within FAR_BLOCKS. */
  private static int[] farFromVillages(Harness h, int[] village) throws Exception {
    for (int step = 1; step <= 8; step++) {
      int chunkX = village[0] + FAR_STEP_CHUNKS * step;
      int chunkZ = village[1];
      int blockX = chunkX * 16 + 8;
      int blockZ = chunkZ * 16 + 8;
      String nearest = query(h, "village " + blockX + " " + blockZ);
      if ("none".equals(nearest)) {
        return new int[] {chunkX, chunkZ};
      }
      String[] at = nearest.split(" ");
      double distance =
          Math.hypot(Integer.parseInt(at[0]) - blockX, Integer.parseInt(at[1]) - blockZ);
      if (distance >= FAR_BLOCKS) {
        return new int[] {chunkX, chunkZ};
      }
    }
    throw new ScenarioFailed("no chunk stepping away from the village is free of villages");
  }

  private static int[] chunkOf(String blockXz) {
    String[] at = blockXz.split(" ");
    return new int[] {
      Math.floorDiv(Integer.parseInt(at[0]), 16), Math.floorDiv(Integer.parseInt(at[1]), 16)
    };
  }

  /**
   * In the End no record lies within 1024 blocks. Candidates beyond 1024 are judged, and the
   * scenario passes only on a real verdict: a candidate beyond 1024 refused as not over end stone,
   * or a resolved candidate beyond 1024 with a pending or built record. A timeout fails it.
   */
  private static String endBeyond1024(Harness h) throws Exception {
    prepare(h);
    enter(h, END);
    try {
      // In short waits: one wait must fit in the harness limit even while a dimension loads.
      for (int i = 0; i < 5; i++) {
        h.awaitTicks(40);
      }
      for (String token : tokens(query(h, "records 1"))) {
        Record record = new Record(token);
        h.check(
            Math.hypot(record.x, record.z) >= END_MIN_DISTANCE,
            "an End record lies within 1024 blocks: " + record);
      }
      boolean sawRefusal = false;
      String resolved = null;
      int tried = 0;
      for (Entry entry : scanned(h, LibraryType.END)) {
        if (tried++ >= CELL_LIMIT || resolved != null) {
          break;
        }
        Cell cell = resolveCell(h, LibraryType.END, END, entry);
        sawRefusal |= refusedBeyondEnd(cell);
        if (cell.resolved >= 0) {
          Site winner = cell.sites.get(cell.resolved);
          h.check(
              centreDistance(winner) >= END_MIN_DISTANCE,
              "an End library resolved within 1024 blocks: " + cell.reply);
          h.check(
              "PENDING".equals(cell.record) || "BUILT".equals(cell.record),
              "the resolved End candidate has no record: " + cell.reply);
          resolved = "cell " + entry.cellX + "," + entry.cellZ + " resolved at " + cell.resolved;
        }
      }
      h.check(sawRefusal || resolved != null, "no End candidate beyond 1024 got a real verdict");
      return "no End record within 1024; "
          + (resolved != null ? resolved : "no End cell resolved in " + CELL_LIMIT + " cells")
          + "; a candidate beyond 1024 refused as not over end stone: "
          + sawRefusal;
    } finally {
      enter(h, OVERWORLD);
    }
  }

  private static boolean refusedBeyondEnd(Cell cell) {
    for (int k = 0; k < cell.verdicts.length; k++) {
      if ("NOT_END_STONE".equals(cell.verdicts[k])
          && centreDistance(cell.sites.get(k)) >= END_MIN_DISTANCE) {
        return true;
      }
    }
    return false;
  }

  /** The distance from the origin to a candidate's library centre. */
  private static double centreDistance(Site site) {
    LibrarySite library = new LibrarySite(site.chunkX, site.chunkZ, rotation(site.degrees));
    return Math.hypot(library.centreX(), library.centreZ());
  }

  /** Chunks generate in the Nether, and the Nether gets no library record. */
  private static String netherGetsNone(Harness h) throws Exception {
    prepare(h);
    enter(h, NETHER);
    try {
      // In short waits: one wait must fit in the harness limit even while a dimension loads.
      for (int i = 0; i < 5; i++) {
        h.awaitTicks(40);
      }
      String records = query(h, "records " + NETHER);
      h.check("none".equals(records), "the Nether holds libraries: " + records);
    } finally {
      enter(h, OVERWORLD);
    }
    return "no library record in the Nether after its chunks generated";
  }

  /**
   * A candidate judged far from an unjudged earlier one does not resolve the cell, because the
   * earlier verdict is unknown. This is what keeps chunks generated before the mod from being used.
   */
  private static String unknownEarlierVerdictWaits(Harness h) throws Exception {
    prepare(h);
    List<Site> sites = naturalSites(h, LibraryType.DESERT, 0, 0);
    Site first = sites.get(0);
    int far = -1;
    int farthest = 0;
    for (int k = 1; k < sites.size(); k++) {
      Site s = sites.get(k);
      int distance = Math.max(Math.abs(s.chunkX - first.chunkX), Math.abs(s.chunkZ - first.chunkZ));
      if (distance > farthest) {
        farthest = distance;
        far = k;
      }
    }
    h.check(farthest > FAR_CHUNKS, "no candidate of cell 0,0 lies far from candidate 0");
    visit(h, sites.get(far).chunkX, sites.get(far).chunkZ);
    Cell cell = awaitVerdict(h, LibraryType.DESERT, OVERWORLD, 0, 0, far, sites);
    h.check(cell.verdicts[0] == null, "candidate 0 was already judged: " + cell.reply);
    h.check(cell.resolved < 0, "the cell resolved while candidate 0 was unknown: " + cell.reply);
    return "candidate " + far + " judged, the cell waits for candidate 0";
  }

  // Walking and reading the server.

  /** Creative and back in the overworld, so the scenario starts from the same place. */
  private static void prepare(Harness h) throws Exception {
    h.check(
        Minecraft.getMinecraft().player.isEntityAlive(),
        "the player is dead before the scenario starts");
    h.runServerCommand("gamemode creative");
    enter(h, OVERWORLD);
  }

  /**
   * Teleports the player above a candidate chunk and waits until that chunk is populated.
   * Population needs the chunks at +x, +z and +x+z generated too, so those are waited for. A
   * timeout names the player's position.
   */
  private static void visit(Harness h, int chunkX, int chunkZ) throws Exception {
    h.runServerCommand(
        String.format("tp %s %d 200 %d", h.clientPlayerName(), chunkX * 16 + 8, chunkZ * 16 + 8));
    String missing = "";
    for (int attempt = 0; attempt < VISIT_ATTEMPTS; attempt++) {
      missing = unready(h, chunkX, chunkZ);
      if (missing == null) {
        return;
      }
      h.awaitTicks(BUILD_TICKS);
    }
    throw new ScenarioFailed(
        missing
            + "; the player is at "
            + query(h, "where")
            + " after visiting "
            + chunkX
            + ","
            + chunkZ);
  }

  /** What still stops the chunk and its neighbours from being ready, or null when they are. */
  private static String unready(Harness h, int chunkX, int chunkZ) throws Exception {
    String chunk = query(h, "chunk " + chunkX + " " + chunkZ);
    if (!chunk.contains("populated=true")) {
      return "chunk " + chunkX + "," + chunkZ + " never populated (" + chunk + ")";
    }
    for (int[] offset : NEIGHBOURS) {
      int x = chunkX + offset[0];
      int z = chunkZ + offset[1];
      if (!query(h, "chunk " + x + " " + z).contains("generated=true")) {
        return "neighbour chunk " + x + "," + z + " never generated";
      }
    }
    return null;
  }

  private static void visit(Harness h, Site site) throws Exception {
    visit(h, site.chunkX, site.chunkZ);
  }

  /** Walks a cell's candidates in order until one resolves it, and returns its verdicts. */
  private static Cell resolveCell(Harness h, LibraryType type, int dimension, Entry entry)
      throws Exception {
    return resolveCell(h, type, dimension, entry, naturalSites(h, type, entry.cellX, entry.cellZ));
  }

  private static Cell resolveCell(
      Harness h, LibraryType type, int dimension, Entry entry, List<Site> sites) throws Exception {
    Cell cell = null;
    for (int k = 0; k < sites.size(); k++) {
      visit(h, sites.get(k));
      cell = awaitVerdict(h, type, dimension, entry.cellX, entry.cellZ, k, sites);
      if (cell.resolved >= 0) {
        return cell;
      }
    }
    return cell;
  }

  /**
   * Polls the cell until candidate k has a verdict, and returns the cell as the server reports it.
   */
  private static Cell awaitVerdict(
      Harness h, LibraryType type, int dimension, int cellX, int cellZ, int k, List<Site> sites)
      throws Exception {
    String reply = "";
    for (int attempt = 0; attempt < VERDICT_ATTEMPTS; attempt++) {
      reply = query(h, "verdicts " + type.id() + " " + cellX + " " + cellZ + " " + dimension);
      Cell cell = Cell.parse(reply, sites);
      if (cell.verdicts[k] != null) {
        return cell;
      }
      h.awaitTicks(BUILD_TICKS);
    }
    throw new ScenarioFailed(
        "candidate "
            + k
            + " of "
            + type.id()
            + " cell "
            + cellX
            + ","
            + cellZ
            + " got no verdict: "
            + reply);
  }

  private static List<Entry> scanned(Harness h, LibraryType type) throws Exception {
    List<Entry> entries = new ArrayList<>();
    for (String token : tokens(query(h, "scan " + type.id() + " " + SCAN_RADIUS))) {
      entries.add(new Entry(token));
    }
    h.check(!entries.isEmpty(), "no " + type.id() + " cell within " + SCAN_RADIUS + " cells");
    return entries;
  }

  private static List<Site> naturalSites(Harness h, LibraryType type, int cellX, int cellZ)
      throws Exception {
    List<Site> sites = new ArrayList<>();
    for (String token : tokens(query(h, "natural " + type.id() + " " + cellX + " " + cellZ))) {
      sites.add(new Site(token));
    }
    h.check(sites.size() == CANDIDATES, "a cell has " + sites.size() + " candidates");
    return sites;
  }

  /** Moves the player into a dimension and waits until the client is there. */
  private static void enter(Harness h, int dimension) throws Exception {
    h.runServerCommand(String.format("ietestlibrary dimension %d 0 0", dimension));
    h.awaitUntil(
        "the player to enter dimension " + dimension,
        false,
        () -> Minecraft.getMinecraft().player.dimension == dimension,
        400);
  }

  private static List<String> tokens(String reply) {
    if ("none".equals(reply)) {
      return Collections.emptyList();
    }
    return Arrays.asList(reply.split(" "));
  }

  private static Rotation rotation(int degrees) {
    switch (degrees) {
      case 90:
        return Rotation.CLOCKWISE_90;
      case 180:
        return Rotation.CLOCKWISE_180;
      case 270:
        return Rotation.COUNTERCLOCKWISE_90;
      default:
        return Rotation.NONE;
    }
  }

  /** A candidate reported by the natural command: chunk, rotation and biome. */
  private static final class Site {
    final int chunkX;
    final int chunkZ;
    final int degrees;
    final String biome;

    Site(String token) {
      String[] parts = token.split(":", 3);
      String[] at = parts[0].split(",");
      chunkX = Integer.parseInt(at[0]);
      chunkZ = Integer.parseInt(at[1]);
      degrees = Integer.parseInt(parts[1]);
      biome = parts[2];
    }
  }

  /** A cell from the scan, with the index of its first candidate the biome allows. */
  private static final class Entry {
    final int cellX;
    final int cellZ;
    final int index;
    final int chunkX;
    final int chunkZ;

    Entry(String token) {
      String[] parts = token.split(":");
      String[] cell = parts[0].split(",");
      String[] chunk = parts[2].split(",");
      cellX = Integer.parseInt(cell[0]);
      cellZ = Integer.parseInt(cell[1]);
      index = Integer.parseInt(parts[1]);
      chunkX = Integer.parseInt(chunk[0]);
      chunkZ = Integer.parseInt(chunk[1]);
    }

    Entry(int cellX, int cellZ, int index, int chunkX, int chunkZ) {
      this.cellX = cellX;
      this.cellZ = cellZ;
      this.index = index;
      this.chunkX = chunkX;
      this.chunkZ = chunkZ;
    }

    @Override
    public String toString() {
      return "cell " + cellX + "," + cellZ + " candidate " + index;
    }
  }

  /** The verdicts of a cell read from the test command, null where unknown. */
  private static final class Cell {
    final List<Site> sites;
    final String[] verdicts;
    final int resolved;
    final String record;
    final String reply;

    private Cell(List<Site> sites, String[] verdicts, int resolved, String record, String reply) {
      this.sites = sites;
      this.verdicts = verdicts;
      this.resolved = resolved;
      this.record = record;
      this.reply = reply;
    }

    static Cell parse(String reply, List<Site> sites) {
      String[] verdicts = new String[sites.size()];
      int resolved = -1;
      String record = "none";
      for (String token : tokens(reply)) {
        if (token.startsWith("resolved=")) {
          String value = token.substring("resolved=".length());
          resolved = "none".equals(value) ? -1 : Integer.parseInt(value);
        } else if (token.startsWith("record=")) {
          record = token.substring("record=".length());
        } else {
          int equals = token.indexOf('=');
          String name = token.substring(equals + 1);
          verdicts[Integer.parseInt(token.substring(0, equals))] =
              "unknown".equals(name) ? null : name;
        }
      }
      return new Cell(sites, verdicts, resolved, record, reply);
    }
  }
}
