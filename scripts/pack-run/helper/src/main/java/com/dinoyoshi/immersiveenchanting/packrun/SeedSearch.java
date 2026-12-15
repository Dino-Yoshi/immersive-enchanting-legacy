package com.dinoyoshi.immersiveenchanting.packrun;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

/**
 * Searches test seeds for one whose nearest village holds a VillageLargeLibrary. Each try is one
 * fresh OTG world, and each try runs on the server thread. The village is the one
 * getNearestStructurePos returns for "Village", the call that /locate village makes. A square of
 * chunks around it is generated. The village holds a library when one of its Recurrent Complex
 * pieces has a structure ID that names VillageLargeLibrary. The seed goes to a private file and is
 * never printed or logged.
 */
final class SeedSearch {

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
    BlockPos village = steps.call("search village", () -> Villages.nearest(server, spawn));
    String verdict = "novillage";
    boolean found = false;
    if (village != null) {
      Villages.generate(steps, server, village, "search");
      Set<String> ids = steps.call("search library", () -> Villages.pieceNames(server, village));
      found = Villages.holdsLibrary(ids);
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
}
