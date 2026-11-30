package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.structure.LibrarySite;
import com.dinoyoshi.immersiveenchanting.structure.LibraryType;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.Rotation;

/**
 * Scenarios for building libraries on a dedicated server. Each library is placed with the place
 * command from a player standing at its centre, and the server's state is read back through the
 * test command. The server world is flat, so the ground under a library is at y 4 (its floor).
 */
final class LibraryScenarios {

  private static final String PLACED = "immersiveenchanting.command.place_library";
  private static final String UNKNOWN_LIBRARY = "immersiveenchanting.command.unknown_library";
  private static final String BAD_ROTATION = "immersiveenchanting.command.bad_rotation";
  private static final String NO_PERMISSION = "commands.generic.permission";
  private static final String EXISTS = "immersiveenchanting.command.library_exists";
  private static final String BOOK = "minecraft:bookx1";
  private static final int[] DEGREES = {0, 90, 180, 270};
  private static final int FLOOR_Y = 4;
  private static final int HEIGHT = 26;
  private static final int FOOTPRINT_X = 19;
  private static final int FOOTPRINT_Z = 21;
  private static final int BUILD_ATTEMPTS = 60;
  private static final int CHUNK_WAIT = 300;
  private static final int BUILD_TICKS = 20;

  /** Site of the pending record that survives the restart, a far chunk nothing else touches. */
  private static final int RESTART_X = 16 * 1600;

  private static final int RESTART_Z = 16 * 1600;
  private static final int RESTART_DEGREES = 90;

  /** Site of the desert library the list scenario builds before the restart (rotation 0). */
  private static final int LISTED_X = 35999;

  private static final int LISTED_Z = 35998;

  private LibraryScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario(
            "dedicated-library-each-type-and-rotation", LibraryScenarios::eachTypeAndRotation),
        new Scenario(
            "dedicated-library-pending-until-ring-loaded",
            LibraryScenarios::pendingUntilRingLoaded),
        new Scenario(
            "dedicated-library-build-generates-no-chunks",
            LibraryScenarios::buildGeneratesNoChunks),
        new Scenario(
            "dedicated-library-keeps-existing-shelf", LibraryScenarios::keepsExistingShelf),
        new Scenario("dedicated-library-beard-and-skirt", LibraryScenarios::beardAndSkirt),
        new Scenario("dedicated-library-command-refusals", LibraryScenarios::commandRefusals),
        new Scenario("dedicated-library-list", LibraryScenarios::listShowsRecords),
        new Scenario("dedicated-library-no-duplicate", LibraryScenarios::noDuplicate),
        new Scenario("dedicated-library-survives-restart", LibraryScenarios::survivesRestart),
        new Scenario("dedicated-library-list-needs-op", LibraryScenarios::listNeedsOp));
  }

  /** The scenarios that run after the server restarts, in the second phase only. */
  static List<Scenario> afterRestart() {
    return Arrays.asList(
        new Scenario("dedicated-library-after-restart", LibraryScenarios::afterRestart),
        new Scenario(
            "dedicated-config-loot-mode-after-restart",
            LibraryScenarios::configLootModeAfterRestart));
  }

  /**
   * The restarted server loads its config from before KEEP existed, which holds the loot mode
   * REMOVE. The server runs in REMOVE, so the rigged vanilla book of the Simple Dungeon table is
   * removed. The build checks the config file after the server stops.
   */
  private static String configLootModeAfterRestart(Harness h) throws Exception {
    List<String> mode = DedicatedScenarios.reply(h, "ietestloot mode", LootCommand.MODE_REPLY);
    h.check(
        mode.equals(Arrays.asList("REMOVE")),
        "the restarted server runs in " + mode + ", not REMOVE");
    DedicatedScenarios.expectBooks(
        h,
        "the Simple Dungeon table after the restart",
        DedicatedScenarios.roll(h, LootRig.DUNGEON),
        1,
        0,
        0);
    return "the restarted server loads loot mode REMOVE from its config and removes the rigged book";
  }

  /**
   * The list command prints a built and a pending record with their type, origin, rotation and
   * state, and each line once. Records from other scenarios may be listed too.
   */
  private static String listShowsRecords(Harness h) throws Exception {
    int pendingX = 16 * 1700;
    int pendingZ = 16 * 1700;
    Record desert = null;
    Record jungle = null;
    try {
      desert = placeAndAwaitBuilt(h, LibraryType.DESERT, 0, 36008, 36008);
      jungle = placeAndAwaitBuilt(h, LibraryType.JUNGLE, 90, 38008, 38008);
      query(h, "pending " + pendingX + " " + FLOOR_Y + " " + pendingZ + " end 270");
      List<String> expected =
          Arrays.asList(
              String.format(
                  "desert at x %d, y %d, z %d, rotation 0 degrees, built",
                  desert.x, desert.y, desert.z),
              String.format(
                  "jungle at x %d, y %d, z %d, rotation 90 degrees, built",
                  jungle.x, jungle.y, jungle.z),
              String.format(
                  "end at x %d, y %d, z %d, rotation 270 degrees, pending (y is not final until"
                      + " it builds)",
                  pendingX, FLOOR_Y, pendingZ));

      clearChat(h);
      h.runServerCommand("immersiveenchanting list");
      h.awaitUntil(
          "the server to list the libraries",
          false,
          () -> ChatRecorder.texts().containsAll(expected),
          200);
      List<String> texts = h.onClient(ChatRecorder::texts);
      for (String line : expected) {
        h.check(
            Collections.frequency(texts, line) == 1,
            "the list does not show \"" + line + "\" exactly once: " + texts);
      }
    } finally {
      if (desert != null) {
        clearSite(h, desert);
      }
      if (jungle != null) {
        clearSite(h, jungle);
      }
    }
    return "desert and jungle listed built, the far end pending, each line once";
  }

  /** Placing at a site that has a record returns that record and adds no other. */
  private static String noDuplicate(Harness h) throws Exception {
    int playerX = 44008;
    int playerZ = 44008;
    Record first = placeAndAwaitBuilt(h, LibraryType.DESERT, 0, playerX, playerZ);
    try {
      String where = where(LibraryType.DESERT, 0, first.x, first.z, FOOTPRINT_X, FOOTPRINT_Z);
      clearChat(h);
      h.runServerCommand("immersiveenchanting place desert 0");
      h.awaitUntil(
          "the server to say the library exists",
          false,
          () -> ChatRecorder.count(EXISTS) >= 1,
          200);
      h.check(
          countRecords(query(h, "records"), LibraryType.DESERT, first.x, first.z) == 1,
          where + ": a second place added a record");

      query(h, "pending " + first.x + " " + FLOOR_Y + " " + first.z + " desert 0");
      h.check(
          countRecords(query(h, "records"), LibraryType.DESERT, first.x, first.z) == 1,
          where + ": a pending request added a record");
    } finally {
      clear(h, first.x, FLOOR_Y, first.z, FOOTPRINT_X, HEIGHT + 3, FOOTPRINT_Z);
    }
    return "second place and a pending request at the same site keep one record";
  }

  /**
   * Phase one of the restart check. A pending record in never-loaded chunks is saved to the
   * overworld's data file and reads back from it as pending. The server then restarts, and {@link
   * #afterRestart()} checks that the record survives and builds.
   */
  private static String survivesRestart(Harness h) throws Exception {
    Rotation rotation = LibrarySite.rotationOf(RESTART_DEGREES);
    try {
      h.teleport(0.5, FLOOR_Y, 0.5, 0F, 0F);
      query(
          h,
          "pending " + RESTART_X + " " + FLOOR_Y + " " + RESTART_Z + " desert " + RESTART_DEGREES);
      Record saved = find(query(h, "disk"), LibraryType.DESERT, RESTART_X, RESTART_Z);
      h.check(
          saved != null && !saved.built && saved.degrees == RESTART_DEGREES && saved.y == FLOOR_Y,
          "the pending record was not saved as pending at rotation "
              + RESTART_DEGREES
              + ": "
              + saved);
      h.awaitTicks(100);
      Record stillPending = find(query(h, "records"), LibraryType.DESERT, RESTART_X, RESTART_Z);
      h.check(
          stillPending != null && !stillPending.built,
          "the pending record built while the player was away: " + stillPending);
    } finally {
      h.teleport(0.5, FLOOR_Y, 0.5, 0F, 0F);
    }
    return "pending record saved to the data file, still pending before the restart";
  }

  /**
   * Phase two, after the server restarted on the same world. The pending record is still there with
   * the same type, origin, rotation and state, and it builds once the player comes near. A library
   * built before the restart stays built and is not pasted again.
   */
  private static String afterRestart(Harness h) throws Exception {
    Rotation rotation = LibrarySite.rotationOf(RESTART_DEGREES);
    int sizeX = LibrarySite.sizeX(rotation);
    int sizeZ = LibrarySite.sizeZ(rotation);
    String where = where(LibraryType.DESERT, RESTART_DEGREES, RESTART_X, RESTART_Z, sizeX, sizeZ);
    try {
      Record pending = find(query(h, "records"), LibraryType.DESERT, RESTART_X, RESTART_Z);
      h.check(
          pending != null
              && !pending.built
              && pending.degrees == RESTART_DEGREES
              && pending.y == FLOOR_Y,
          where + ": after the restart the record is not the pending one: " + pending);

      Record listed = find(query(h, "records"), LibraryType.DESERT, LISTED_X, LISTED_Z);
      h.check(
          listed != null && listed.built,
          "the library built before the restart is not listed as built: " + listed);
      // Stand at the cleared site long enough for the build check to run several times, so a
      // record that came back pending would be pasted again here.
      h.teleport(
          LISTED_X + FOOTPRINT_X / 2 + 0.5, FLOOR_Y, LISTED_Z + FOOTPRINT_Z / 2 + 0.5, 0F, 0F);
      h.awaitTicks(100);
      String listedCensus =
          query(h, census(LISTED_X, FLOOR_Y, LISTED_Z, FOOTPRINT_X, HEIGHT, FOOTPRINT_Z));
      h.check(
          field(listedCensus, "shelves") == 0,
          "the built library was pasted again after the restart: " + listedCensus);

      h.teleport(RESTART_X + sizeX / 2 + 0.5, FLOOR_Y, RESTART_Z + sizeZ / 2 + 0.5, 0F, 0F);
      Record built = awaitBuilt(h, LibraryType.DESERT, RESTART_X, RESTART_Z);
      h.check(
          built.degrees == RESTART_DEGREES && built.y == FLOOR_Y, where + ": built as " + built);
      String census = query(h, census(RESTART_X, FLOOR_Y, RESTART_Z, sizeX, HEIGHT, sizeZ));
      h.check(
          field(census, "shelves") == 85 && field(census, "spawners") == 3, where + ": " + census);
    } finally {
      clear(h, RESTART_X, FLOOR_Y, RESTART_Z, sizeX, HEIGHT + 3, sizeZ);
    }
    return "pending record survived the restart and built; the earlier library was not pasted again";
  }

  /** The list command is op-only: a sender without op is refused and gets no list. */
  private static String listNeedsOp(Harness h) throws Exception {
    String reply = query(h, "refuse list");
    h.check(reply.equals(NO_PERMISSION), "a sender without op was not refused list: " + reply);
    return "a sender without op was refused the list command";
  }

  /** Each type in each rotation: complete, one floor level, and no gap under the floor. */
  private static String eachTypeAndRotation(Harness h) throws Exception {
    int index = 0;
    for (LibraryType type : LibraryType.values()) {
      for (int degrees : DEGREES) {
        Rotation rotation = LibrarySite.rotationOf(degrees);
        int sizeX = LibrarySite.sizeX(rotation);
        int sizeZ = LibrarySite.sizeZ(rotation);
        int playerX = 6000 + 80 * index;
        int playerZ = 6010;
        index++;
        int originX = playerX - sizeX / 2;
        int originZ = playerZ - sizeZ / 2;
        try {
          h.teleport(playerX + 0.5, FLOOR_Y, playerZ + 0.5, 0F, 0F);
          clear(h, originX, FLOOR_Y, originZ, sizeX, HEIGHT + 3, sizeZ);
          place(h, type, degrees);
          String where = where(type, degrees, originX, originZ, sizeX, sizeZ);
          Record record = awaitBuilt(h, type, originX, originZ);
          h.check(record.degrees == degrees, where + ": the record has rotation " + record.degrees);
          h.check(record.y == FLOOR_Y, where + ": the floor is at y " + record.y);

          String census = query(h, census(originX, FLOOR_Y, originZ, sizeX, HEIGHT, sizeZ));
          h.check(
              field(census, "shelves") == 85 && field(census, "spawners") == 3,
              where + ": " + census);
          h.check(field(census, "items") == 0, where + ": dropped items " + census);
          String floor = query(h, floorGaps(originX, FLOOR_Y, originZ, sizeX, sizeZ));
          h.check(field(floor, "gaps") == 0, where + ": air under the floor " + floor);
        } finally {
          clear(h, originX, FLOOR_Y, originZ, sizeX, HEIGHT + 3, sizeZ);
        }
      }
    }
    return "12 libraries, each 85 shelves, 3 spawners, no gap under the floor";
  }

  /**
   * A record far outside the player's loaded chunks stays pending while the ring chunk to its east
   * is unloaded, and the ring chunk is not generated by the wait. It is built once the player comes
   * near, and the shelves are complete.
   */
  private static String pendingUntilRingLoaded(Harness h) throws Exception {
    int originX = 16 * 509;
    int originZ = 16 * 500;
    int sizeX = FOOTPRINT_X;
    int sizeZ = FOOTPRINT_Z;
    try {
      h.teleport(8008.5, FLOOR_Y, 8008.5, 0F, 0F);
      awaitChunk(h, 509, 500, "loaded=true");
      h.check(
          query(h, "chunk 511 500").contains("loaded=false"),
          "the ring chunk east of the record is loaded, so the scenario cannot test a missing ring");

      clear(h, originX, FLOOR_Y, originZ, sizeX, HEIGHT + 3, sizeZ);
      query(h, "pending " + originX + " " + FLOOR_Y + " " + originZ + " desert 0");
      h.awaitTicks(100);
      Record pending = find(query(h, "records"), LibraryType.DESERT, originX, originZ);
      h.check(pending != null && !pending.built, "the record is not pending: " + pending);
      h.check(
          query(h, "chunk 511 500").contains("loaded=false")
              && query(h, "chunk 511 500").contains("generated=false"),
          "the ring chunk was loaded or generated while the record waited");

      h.teleport(originX + 9.5, FLOOR_Y, originZ + 10.5, 0F, 0F);
      Record built = awaitBuilt(h, LibraryType.DESERT, originX, originZ);
      String where = where(LibraryType.DESERT, 0, originX, originZ, sizeX, sizeZ);
      h.check(built.y == FLOOR_Y, where + ": the floor is at y " + built.y);
      String census = query(h, census(originX, FLOOR_Y, originZ, sizeX, HEIGHT, sizeZ));
      h.check(field(census, "shelves") == 85, where + ": " + census);
    } finally {
      clear(h, originX, FLOOR_Y, originZ, sizeX, HEIGHT + 3, sizeZ);
    }
    return "pending while the ring was unloaded, built once the player came near";
  }

  /** The build loads and generates no chunk beyond the player's view and the footprint's ring. */
  private static String buildGeneratesNoChunks(Harness h) throws Exception {
    int playerX = 12008;
    int playerZ = 12008;
    int originX = playerX - FOOTPRINT_X / 2;
    int originZ = playerZ - FOOTPRINT_Z / 2;
    String[] far = {"764 750", "736 750", "750 764", "750 736"};
    try {
      h.teleport(playerX + 0.5, FLOOR_Y, playerZ + 0.5, 0F, 0F);
      awaitChunk(h, 750, 750, "loaded=true");
      for (String chunk : far) {
        h.check(
            query(h, "chunk " + chunk).contains("generated=false"),
            "chunk " + chunk + " was generated before the build");
      }
      clear(h, originX, FLOOR_Y, originZ, FOOTPRINT_X, HEIGHT + 3, FOOTPRINT_Z);
      place(h, LibraryType.DESERT, 0);
      awaitBuilt(h, LibraryType.DESERT, originX, originZ);
      for (String chunk : far) {
        h.check(
            query(h, "chunk " + chunk).contains("generated=false"),
            "the build generated chunk " + chunk);
      }
    } finally {
      clear(h, originX, FLOOR_Y, originZ, FOOTPRINT_X, HEIGHT + 3, FOOTPRINT_Z);
    }
    return "no chunk 14 chunks from the player was generated by the build";
  }

  /**
   * A chiseled bookshelf with a book already in the footprint keeps its book, and nothing drops.
   */
  private static String keepsExistingShelf(Harness h) throws Exception {
    int playerX = 16008;
    int playerZ = 16008;
    int originX = playerX - FOOTPRINT_X / 2;
    int originZ = playerZ - FOOTPRINT_Z / 2;
    try {
      h.teleport(playerX + 0.5, FLOOR_Y, playerZ + 0.5, 0F, 0F);
      awaitChunk(h, 1000, 1000, "loaded=true");
      clear(h, originX, FLOOR_Y, originZ, FOOTPRINT_X, HEIGHT + 3, FOOTPRINT_Z);
      String where = where(LibraryType.DESERT, 0, originX, originZ, FOOTPRINT_X, FOOTPRINT_Z);
      String[] shelf = query(h, "templateshelf " + LibraryType.DESERT.id()).split(" ");
      int shelfX = originX + Integer.parseInt(shelf[0]);
      int shelfY = FLOOR_Y + Integer.parseInt(shelf[1]);
      int shelfZ = originZ + Integer.parseInt(shelf[2]);
      query(h, "shelf " + shelfX + " " + shelfY + " " + shelfZ);
      h.check(
          query(h, "contents " + shelfX + " " + shelfY + " " + shelfZ).equals("slot0=" + BOOK),
          "the book was not put in the shelf");

      place(h, LibraryType.DESERT, 0);
      awaitBuilt(h, LibraryType.DESERT, originX, originZ);

      h.check(
          query(h, "contents " + shelfX + " " + shelfY + " " + shelfZ).equals("slot0=" + BOOK),
          "the library build changed the existing shelf at "
              + shelfX
              + " "
              + shelfY
              + " "
              + shelfZ);
      String census = query(h, census(originX, FLOOR_Y, originZ, FOOTPRINT_X, HEIGHT, FOOTPRINT_Z));
      h.check(field(census, "shelves") == 85, where + ": " + census);
      h.check(field(census, "items") == 0, where + ": a book dropped " + census);
    } finally {
      clear(h, originX, FLOOR_Y, originZ, FOOTPRINT_X, HEIGHT + 3, FOOTPRINT_Z);
    }
    return "the existing shelf kept its book and no item dropped";
  }

  /**
   * On a lowered edge, the beard fills the footprint's ground and the skirt fills the ground
   * outside it for up to 4 blocks, and not beyond the skirt.
   */
  private static String beardAndSkirt(Harness h) throws Exception {
    int playerX = 20008;
    int playerZ = 20008;
    int originX = playerX - FOOTPRINT_X / 2;
    int originZ = playerZ - FOOTPRINT_Z / 2;
    try {
      h.teleport(playerX + 0.5, FLOOR_Y, playerZ + 0.5, 0F, 0F);
      awaitChunk(h, 1250, 1250, "loaded=true");
      // The dig reaches into the chunks west of the footprint; fill fails where they are not
      // loaded.
      for (int cz = 1249; cz <= 1251; cz++) {
        awaitChunk(h, 1249, cz, "loaded=true");
      }
      clear(h, originX - 5, FLOOR_Y, originZ - 5, FOOTPRINT_X + 10, HEIGHT + 3, FOOTPRINT_Z + 10);
      // Remove the grass and dirt on the west edge and its skirt, so the ground drops there.
      h.runServerCommand(
          String.format(
              "fill %d 2 %d %d 3 %d minecraft:air",
              originX - 5, originZ - 5, originX, originZ + FOOTPRINT_Z + 4));
      String where = where(LibraryType.DESERT, 0, originX, originZ, FOOTPRINT_X, FOOTPRINT_Z);
      int z = originZ + 5;
      expectBlock(h, originX, 3, z, "minecraft:air", where + ": the dig did not clear the edge");
      place(h, LibraryType.DESERT, 0);
      awaitBuilt(h, LibraryType.DESERT, originX, originZ);

      expectBlock(h, originX, 3, z, "minecraft:sandstone", where + ": no beard under the edge");
      expectBlock(h, originX, 2, z, "minecraft:sandstone", where + ": no beard two blocks down");
      expectBlock(h, originX - 4, 3, z, "minecraft:sandstone", where + ": no skirt at its edge");
      expectBlock(h, originX - 5, 3, z, "minecraft:air", where + ": filled beyond the skirt");
    } finally {
      clear(h, originX - 5, FLOOR_Y, originZ - 5, FOOTPRINT_X + 10, HEIGHT + 3, FOOTPRINT_Z + 10);
    }
    return "beard under the footprint edge and a tapering skirt, none beyond it";
  }

  /**
   * The place command refuses an unknown type, a bad rotation and a non-op, and records nothing.
   */
  private static String commandRefusals(Harness h) throws Exception {
    h.teleport(24008.5, FLOOR_Y, 24008.5, 0F, 0F);
    String before = query(h, "records");

    clearChat(h);
    h.runServerCommand("immersiveenchanting place castle");
    h.awaitUntil(
        "the server to refuse an unknown type",
        false,
        () -> ChatRecorder.count(UNKNOWN_LIBRARY) >= 1,
        200);

    clearChat(h);
    h.runServerCommand("immersiveenchanting place desert 45");
    h.awaitUntil(
        "the server to refuse a bad rotation",
        false,
        () -> ChatRecorder.count(BAD_ROTATION) >= 1,
        200);

    h.check(
        query(h, "refuse").equals(NO_PERMISSION),
        "a sender without op was not refused: " + query(h, "refuse"));
    h.check(query(h, "records").equals(before), "a refused command recorded a library");
    return "unknown type and bad rotation named, non-op refused, no record added";
  }

  // Helpers.

  /** A record as the test command reports it. */
  static final class Record {
    final String type;
    final int x;
    final int y;
    final int z;
    final int degrees;
    final boolean built;

    Record(String token) {
      String[] parts = token.split(":");
      String[] at = parts[1].split(",");
      type = parts[0];
      x = Integer.parseInt(at[0]);
      y = Integer.parseInt(at[1]);
      z = Integer.parseInt(at[2]);
      degrees = Integer.parseInt(parts[2]);
      built = "BUILT".equals(parts[3]);
    }

    @Override
    public String toString() {
      return type + " at " + x + "," + y + "," + z + " " + degrees + " built=" + built;
    }
  }

  static Record find(String records, LibraryType type, int x, int z) {
    if ("none".equals(records)) {
      return null;
    }
    for (String token : records.split(" ")) {
      Record record = new Record(token);
      if (record.type.equals(type.id()) && record.x == x && record.z == z) {
        return record;
      }
    }
    return null;
  }

  /** Waits until the record at the origin is built, asking the server each few ticks. */
  static Record awaitBuilt(Harness h, LibraryType type, int x, int z) throws Exception {
    Record last = null;
    for (int attempt = 0; attempt < BUILD_ATTEMPTS; attempt++) {
      last = find(query(h, "records"), type, x, z);
      if (last != null && last.built) {
        return last;
      }
      h.awaitTicks(BUILD_TICKS);
    }
    throw new ScenarioFailed(
        "the " + type.id() + " library at " + x + ", " + z + " was not built: " + last);
  }

  private static void place(Harness h, LibraryType type, int degrees) throws Exception {
    clearChat(h);
    h.runServerCommand("immersiveenchanting place " + type.id() + " " + degrees);
    h.awaitUntil(
        "the server to accept the place command",
        false,
        () -> ChatRecorder.count(PLACED) + ChatRecorder.count(EXISTS) >= 1,
        200);
  }

  /** Teleports the player to a spot, places a library at their feet and waits until it is built. */
  private static Record placeAndAwaitBuilt(
      Harness h, LibraryType type, int degrees, int playerX, int playerZ) throws Exception {
    Rotation rotation = LibrarySite.rotationOf(degrees);
    int sizeX = LibrarySite.sizeX(rotation);
    int sizeZ = LibrarySite.sizeZ(rotation);
    h.teleport(playerX + 0.5, FLOOR_Y, playerZ + 0.5, 0F, 0F);
    clear(h, playerX - sizeX / 2, FLOOR_Y, playerZ - sizeZ / 2, sizeX, HEIGHT + 3, sizeZ);
    place(h, type, degrees);
    return awaitBuilt(h, type, playerX - sizeX / 2, playerZ - sizeZ / 2);
  }

  /** Clears the footprint of a built record, in its rotation. */
  private static void clearSite(Harness h, Record record) throws Exception {
    Rotation rotation = LibrarySite.rotationOf(record.degrees);
    // fill fails in unloaded chunks, so stand at the site first.
    h.teleport(
        record.x + LibrarySite.sizeX(rotation) / 2 + 0.5,
        FLOOR_Y,
        record.z + LibrarySite.sizeZ(rotation) / 2 + 0.5,
        0F,
        0F);
    h.awaitTicks(40);
    clear(
        h,
        record.x,
        FLOOR_Y,
        record.z,
        LibrarySite.sizeX(rotation),
        HEIGHT + 3,
        LibrarySite.sizeZ(rotation));
  }

  /** How many records of the type sit at the origin's x and z, in a records reply. */
  static int countRecords(String records, LibraryType type, int x, int z) {
    if ("none".equals(records)) {
      return 0;
    }
    int count = 0;
    for (String token : records.split(" ")) {
      Record record = new Record(token);
      if (record.type.equals(type.id()) && record.x == x && record.z == z) {
        count++;
      }
    }
    return count;
  }

  static void awaitChunk(Harness h, int cx, int cz, String expected) throws Exception {
    String chunk = "chunk " + cx + " " + cz;
    for (int attempt = 0; attempt < CHUNK_WAIT; attempt++) {
      if (query(h, chunk).contains(expected)) {
        return;
      }
      h.awaitTicks(BUILD_TICKS);
    }
    throw new ScenarioFailed("chunk " + cx + "," + cz + " never showed " + expected);
  }

  private static void expectBlock(Harness h, int x, int y, int z, String name, String what)
      throws Exception {
    String actual = query(h, "block " + x + " " + y + " " + z);
    h.check(
        actual.equals(name),
        what + " is " + actual + ", not " + name + " at " + x + " " + y + " " + z);
  }

  /** Names a library's floor origin and footprint box, for failure messages. */
  private static String where(
      LibraryType type, int degrees, int originX, int originZ, int dx, int dz) {
    return type.id()
        + " rotation "
        + degrees
        + " floor origin "
        + originX
        + ","
        + FLOOR_Y
        + ","
        + originZ
        + " footprint "
        + dx
        + "x"
        + dz;
  }

  static String census(int x, int y, int z, int dx, int dy, int dz) {
    return "census " + x + " " + y + " " + z + " " + dx + " " + dy + " " + dz;
  }

  private static String floorGaps(int x, int y, int z, int dx, int dz) {
    return "floor " + x + " " + y + " " + z + " " + dx + " " + dz;
  }

  /** The value of a key=value field in a reply. */
  static int field(String reply, String key) {
    for (String token : reply.split(" ")) {
      if (token.startsWith(key + "=")) {
        return Integer.parseInt(token.substring(key.length() + 1));
      }
    }
    throw new ScenarioFailed("no " + key + " in " + reply);
  }

  /** Sends a test-command query and returns the text of its reply. */
  static String query(Harness h, String args) throws Exception {
    String prefix = LibraryTestCommand.REPLY + args.split(" ")[0] + ": ";
    clearChat(h);
    h.runServerCommand("ietestlibrary " + args);
    h.awaitUntil("the server to answer " + args, false, () -> replyText(prefix) != null, 200);
    return h.onClient(() -> replyText(prefix));
  }

  private static String replyText(String prefix) {
    for (String text : ChatRecorder.texts()) {
      if (text.startsWith(prefix)) {
        return text.substring(prefix.length());
      }
    }
    return null;
  }

  static void clearChat(Harness h) throws Exception {
    h.onClient(
        () -> {
          ChatRecorder.clear();
          return null;
        });
  }

  /**
   * Clears the box to air and kills the items in it, so later scenarios start from clean ground.
   */
  static void clear(Harness h, int x, int y, int z, int dx, int dy, int dz) throws Exception {
    h.runServerCommand(
        String.format(
            "fill %d %d %d %d %d %d minecraft:air", x, y, z, x + dx - 1, y + dy - 1, z + dz - 1));
    h.runServerCommand(
        String.format("kill @e[type=item,x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d]", x, y, z, dx, dy, dz));
  }
}
