package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.structure.LibrarySite;
import com.dinoyoshi.immersiveenchanting.structure.LibraryType;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.util.Rotation;

/**
 * Scenarios for the shelves a library build stocks. Each library is placed with the place command
 * from a player standing at its centre, and its shelves are read back through the test command. The
 * server world is flat, so the ground under a library is at y 4 (its floor).
 */
final class LibraryShelfScenarios {

  private static final String PLACED = "immersiveenchanting.command.place_library";
  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String BOOK = "minecraft:book";
  private static final String EMPTY = "-";
  private static final int[] DEGREES = {0, 90, 180, 270};
  private static final int FLOOR_Y = 4;
  private static final int HEIGHT = 26;
  private static final int SHELVES = 85;
  private static final int SLOTS = 6;
  private static final int RATE_LIBRARIES = 12;
  private static final int DISABLED_LIBRARIES = 12;
  private static final int SPACING = 80;
  private static final int RATE_X = 40000;
  private static final int DISABLED_X = 41000;
  private static final int SAME_SEED_X = 42000;
  private static final int Z = 40000;
  private static final int BUILD_ATTEMPTS = 60;
  private static final int BUILD_TICKS = 20;
  private static final double ANCIENT_CHANCE = 0.01;
  private static final double BOOK_CHANCE = 0.10;

  private LibraryShelfScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("dedicated-library-shelf-rates", LibraryShelfScenarios::rates),
        new Scenario(
            "dedicated-library-shelf-disabled-never-drawn",
            LibraryShelfScenarios::disabledNeverDrawn),
        new Scenario(
            "dedicated-library-shelf-same-seed-same-contents",
            LibraryShelfScenarios::sameSeedSameContents));
  }

  /**
   * Twelve libraries, each type and rotation in turn, hold 6120 slots. An Ancient Book is expected
   * in 1% of them and a book in 10%. The tolerance is four binomial standard deviations, so a
   * correct build fails about once in 16000 checks.
   */
  private static String rates(Harness h) throws Exception {
    List<Built> libraries = new ArrayList<>();
    try {
      for (int i = 0; i < RATE_LIBRARIES; i++) {
        libraries.add(build(h, type(i), DEGREES[i % DEGREES.length], RATE_X + SPACING * i, Z));
      }
      int slots = 0;
      int ancient = 0;
      int books = 0;
      for (Built library : libraries) {
        for (String slot : library.slots()) {
          slots++;
          if (slot.startsWith(ANCIENT_BOOK)) {
            ancient++;
          } else if (BOOK.equals(slot)) {
            books++;
          }
        }
      }
      h.check(
          slots == RATE_LIBRARIES * SHELVES * SLOTS,
          "the libraries had " + slots + " slots, not " + RATE_LIBRARIES * SHELVES * SLOTS);
      double ancientRate = (double) ancient / slots;
      double bookRate = (double) books / slots;
      double ancientTolerance = 4 * Math.sqrt(ANCIENT_CHANCE * (1 - ANCIENT_CHANCE) / slots);
      double bookTolerance = 4 * Math.sqrt(BOOK_CHANCE * (1 - BOOK_CHANCE) / slots);
      h.check(
          Math.abs(ancientRate - ANCIENT_CHANCE) <= ancientTolerance,
          "Ancient Books in " + ancient + " of " + slots + " slots, not about 1%");
      h.check(
          Math.abs(bookRate - BOOK_CHANCE) <= bookTolerance,
          "books in " + books + " of " + slots + " slots, not about 10%");
      return String.format(
          Locale.ROOT,
          "%d slots: Ancient Book %.2f%% (+/- %.2f), book %.2f%% (+/- %.2f)",
          slots,
          100 * ancientRate,
          100 * ancientTolerance,
          100 * bookRate,
          100 * bookTolerance);
    } finally {
      for (Built library : libraries) {
        library.clear(h);
      }
    }
  }

  /**
   * No Ancient Book in the libraries holds a disabled enchantment, and each one holds an enabled
   * enchantment. The shipped config disables the curses and mending, and those are never drawn.
   */
  private static String disabledNeverDrawn(Harness h) throws Exception {
    Set<String> disabled =
        new TreeSet<>(
            h.onClient(
                () -> CostRegistry.client().disabledEnchantments(EnchantmentUtil.registeredIds())));
    List<String> enabled = h.onClient(() -> CostRegistry.client().enabledEnchantments());
    h.check(!disabled.isEmpty(), "no enchantment is disabled, so the scenario tests nothing");
    List<Built> libraries = new ArrayList<>();
    try {
      for (int i = 0; i < DISABLED_LIBRARIES; i++) {
        libraries.add(build(h, type(i), DEGREES[i % DEGREES.length], DISABLED_X + SPACING * i, Z));
      }
      Set<String> drawn = new TreeSet<>();
      Set<String> disabledDrawn = new TreeSet<>();
      Set<String> notEnabled = new TreeSet<>();
      for (Built library : libraries) {
        for (String slot : library.slots()) {
          if (!slot.startsWith(ANCIENT_BOOK)) {
            continue;
          }
          String id = slot.substring(slot.indexOf('/') + 1);
          drawn.add(id);
          if (disabled.contains(id)) {
            disabledDrawn.add(id);
          }
          if (!enabled.contains(id)) {
            notEnabled.add(id);
          }
        }
      }
      h.check(!drawn.isEmpty(), "the libraries held no Ancient Books");
      h.check(disabledDrawn.isEmpty(), "Ancient Books held disabled " + disabledDrawn);
      h.check(notEnabled.isEmpty(), "Ancient Books held enchantments not enabled " + notEnabled);
      return "the "
          + drawn.size()
          + " enchantments on the shelves were all enabled, and none of the "
          + disabled.size()
          + " disabled ones appeared";
    } finally {
      for (Built library : libraries) {
        library.clear(h);
      }
    }
  }

  /**
   * Building a library again at the same spot, with the same world, stocks every shelf with the
   * same slots as before.
   */
  private static String sameSeedSameContents(Harness h) throws Exception {
    Built first = null;
    Built second = null;
    try {
      first = build(h, LibraryType.JUNGLE, 90, SAME_SEED_X, Z);
      first.clear(h);
      second = rebuild(h, first);
      h.check(
          first.originY == second.originY,
          "the rebuild took floor y " + second.originY + ", not " + first.originY);
      List<String> a = first.slots();
      List<String> b = second.slots();
      h.check(a.size() == b.size(), "slot counts differ: " + a.size() + " and " + b.size());
      int books = 0;
      for (int i = 0; i < a.size(); i++) {
        h.check(
            a.get(i).equals(b.get(i)),
            "shelf " + i / SLOTS + " slot " + i % SLOTS + " was " + a.get(i) + ", then "
                + b.get(i));
        if (!EMPTY.equals(a.get(i))) {
          books++;
        }
      }
      h.check(books > 0, "the rebuilt shelves held nothing to compare");
      return "a rebuild at the same spot gave the same "
          + a.size()
          + " slots, "
          + books
          + " filled";
    } finally {
      if (first != null) {
        first.clear(h);
      }
      if (second != null) {
        second.clear(h);
      }
    }
  }

  // Helpers.

  /** A library built by the scenario, with the shelves its test-command census reported. */
  private static final class Built {
    final LibraryType type;
    final int degrees;
    final int originX;
    final int originY;
    final int originZ;
    final int sizeX;
    final int sizeZ;
    final String enc;

    Built(
        LibraryType type,
        int degrees,
        int originX,
        int originY,
        int originZ,
        int sizeX,
        int sizeZ,
        String enc) {
      this.type = type;
      this.degrees = degrees;
      this.originX = originX;
      this.originY = originY;
      this.originZ = originZ;
      this.sizeX = sizeX;
      this.sizeZ = sizeZ;
      this.enc = enc;
    }

    /** Each slot of each shelf in x, y, z order: "-", the item's id, or "ancient/enchantment". */
    List<String> slots() {
      List<String> slots = new ArrayList<>();
      for (String shelf : enc.split("\\|")) {
        slots.addAll(Arrays.asList(shelf.split(",")));
      }
      return slots;
    }

    void clear(Harness h) throws Exception {
      LibraryShelfScenarios.clear(h, originX, FLOOR_Y, originZ, sizeX, HEIGHT + 3, sizeZ);
    }
  }

  /**
   * Places a library at a player standing at (playerX, playerZ), waits for it to be built, and
   * reads its shelves. Every shelf must be complete with its occupied states matching its items.
   */
  private static Built build(Harness h, LibraryType type, int degrees, int playerX, int playerZ)
      throws Exception {
    Rotation rotation = rotation(degrees);
    int sizeX = LibrarySite.sizeX(rotation);
    int sizeZ = LibrarySite.sizeZ(rotation);
    int originX = playerX - sizeX / 2;
    int originZ = playerZ - sizeZ / 2;
    String where = type.id() + " rotation " + degrees + " floor origin " + originX + "," + originZ;
    h.teleport(playerX + 0.5, FLOOR_Y, playerZ + 0.5, 0F, 0F);
    clear(h, originX, FLOOR_Y, originZ, sizeX, HEIGHT + 3, sizeZ);
    int existing = matching(records(h), type, originX, originZ).size();
    place(h, type, degrees);
    Record record = awaitNewBuilt(h, type, originX, originZ, existing);
    return read(h, type, degrees, originX, record.y, originZ, sizeX, sizeZ, where);
  }

  /**
   * Builds the library recorded for an earlier build again, in place, after its area was cleared,
   * and reads its shelves.
   */
  private static Built rebuild(Harness h, Built earlier) throws Exception {
    String answer =
        query(h, "rebuild " + earlier.type.id() + " " + earlier.originX + " " + earlier.originZ);
    if (!answer.equals("ok")) {
      throw new ScenarioFailed(
          "no record to rebuild at " + earlier.originX + "," + earlier.originZ);
    }
    Record record = matching(records(h), earlier.type, earlier.originX, earlier.originZ).get(0);
    return read(
        h,
        earlier.type,
        earlier.degrees,
        earlier.originX,
        record.y,
        earlier.originZ,
        earlier.sizeX,
        earlier.sizeZ,
        earlier.type.id() + " rebuild at " + earlier.originX + "," + earlier.originZ);
  }

  /** Reads a built library's shelves. Every shelf must be there with matching occupied states. */
  private static Built read(
      Harness h,
      LibraryType type,
      int degrees,
      int originX,
      int originY,
      int originZ,
      int sizeX,
      int sizeZ,
      String where)
      throws Exception {
    String census =
        query(
            h,
            "shelves "
                + originX
                + " "
                + FLOOR_Y
                + " "
                + originZ
                + " "
                + sizeX
                + " "
                + HEIGHT
                + " "
                + sizeZ);
    int shelves = field(census, "shelves");
    int mismatch = field(census, "mismatch");
    if (shelves != SHELVES) {
      throw new ScenarioFailed(where + " has " + shelves + " shelves, not " + SHELVES);
    }
    if (mismatch != 0) {
      throw new ScenarioFailed(where + " has " + mismatch + " slots whose occupied state is wrong");
    }
    return new Built(
        type,
        degrees,
        originX,
        originY,
        originZ,
        sizeX,
        sizeZ,
        census.substring(census.indexOf("enc=") + "enc=".length()));
  }

  /** The type for the i-th library: the three types in turn, so each library differs. */
  private static LibraryType type(int i) {
    LibraryType[] types = LibraryType.values();
    return types[i % types.length];
  }

  private static void place(Harness h, LibraryType type, int degrees) throws Exception {
    clearChat(h);
    h.runServerCommand("immersiveenchanting place " + type.id() + " " + degrees);
    h.awaitUntil(
        "the server to accept the place command",
        false,
        () -> ChatRecorder.count(PLACED) >= 1,
        200);
  }

  /**
   * Waits until a new record of the type at the origin is built. The records are listed in the
   * order they were added, so the newest one is the last.
   */
  private static Record awaitNewBuilt(Harness h, LibraryType type, int x, int z, int existing)
      throws Exception {
    Record last = null;
    for (int attempt = 0; attempt < BUILD_ATTEMPTS; attempt++) {
      List<Record> matching = matching(records(h), type, x, z);
      if (matching.size() > existing) {
        last = matching.get(matching.size() - 1);
        if (last.built) {
          return last;
        }
      }
      h.awaitTicks(BUILD_TICKS);
    }
    throw new ScenarioFailed(
        "the " + type.id() + " library at " + x + ", " + z + " was not built: " + last);
  }

  private static String records(Harness h) throws Exception {
    return query(h, "records");
  }

  private static List<Record> matching(String records, LibraryType type, int x, int z) {
    List<Record> matching = new ArrayList<>();
    if ("none".equals(records)) {
      return matching;
    }
    for (String token : records.split(" ")) {
      Record record = new Record(token);
      if (record.type.equals(type.id()) && record.x == x && record.z == z) {
        matching.add(record);
      }
    }
    return matching;
  }

  /** A record as the test command reports it. */
  private static final class Record {
    final String type;
    final int x;
    final int y;
    final int z;
    final boolean built;

    Record(String token) {
      String[] parts = token.split(":");
      String[] at = parts[1].split(",");
      type = parts[0];
      x = Integer.parseInt(at[0]);
      y = Integer.parseInt(at[1]);
      z = Integer.parseInt(at[2]);
      built = "BUILT".equals(parts[3]);
    }
  }

  /** The value of a key=value field in a reply. */
  private static int field(String reply, String key) {
    for (String token : reply.split(" ")) {
      if (token.startsWith(key + "=")) {
        return Integer.parseInt(token.substring(key.length() + 1));
      }
    }
    throw new ScenarioFailed("no " + key + " in " + reply);
  }

  /** Sends a test-command query and returns the text of its reply. */
  private static String query(Harness h, String args) throws Exception {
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

  private static void clearChat(Harness h) throws Exception {
    h.onClient(
        () -> {
          ChatRecorder.clear();
          return null;
        });
  }

  /**
   * Clears the box to air and kills the items in it, so later scenarios start from clean ground.
   */
  private static void clear(Harness h, int x, int y, int z, int dx, int dy, int dz)
      throws Exception {
    h.runServerCommand(
        String.format(
            "fill %d %d %d %d %d %d minecraft:air", x, y, z, x + dx - 1, y + dy - 1, z + dz - 1));
    h.runServerCommand(
        String.format("kill @e[type=item,x=%d,y=%d,z=%d,dx=%d,dy=%d,dz=%d]", x, y, z, dx, dy, dz));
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
}
