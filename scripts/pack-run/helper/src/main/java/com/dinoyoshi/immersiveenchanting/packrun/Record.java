package com.dinoyoshi.immersiveenchanting.packrun;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The record of a pack run, rewritten whole after every step so a run that is cut short still shows
 * what it did. The mod versions and the done row are written once, when it closes.
 */
final class Record {

  static final String[] MODS = {"immersiveenchanting", "loottweaker", "champions", "infernalmobs"};
  private static final Logger LOGGER = LogManager.getLogger("packrun");

  private final File file;
  private final List<String> lines = new ArrayList<>();
  private boolean modsWritten;
  private boolean closed;
  private volatile long lastActivity = System.nanoTime();

  Record(File gameDir) {
    this.file = new File(gameDir, "packrun/record.tsv");
  }

  /** When a row was last added or the file last saved, which the watchdog reads as progress. */
  long lastActivity() {
    return lastActivity;
  }

  synchronized void add(String row) {
    if (!closed) {
      lines.add(row);
      lastActivity = System.nanoTime();
    }
  }

  synchronized void addAll(List<String> rows) {
    if (!closed) {
      lines.addAll(rows);
      lastActivity = System.nanoTime();
    }
  }

  /** Saves the record as it is. The mod versions are in it from the first save on. */
  synchronized void save() {
    if (!closed) {
      writeModsOnce();
      write();
      lastActivity = System.nanoTime();
    }
  }

  /** Adds the done row when no step failed, then writes the record once more and closes it. */
  synchronized void close() {
    if (closed) {
      return;
    }
    writeModsOnce();
    if (lines.stream().noneMatch(line -> line.startsWith("error\t"))) {
      lines.add("done");
    }
    write();
    closed = true;
  }

  private void writeModsOnce() {
    if (modsWritten) {
      return;
    }
    for (String mod : MODS) {
      lines.add("mod\t" + mod + "\t" + version(mod));
    }
    modsWritten = true;
  }

  private void write() {
    try {
      File parent = file.getParentFile();
      parent.mkdirs();
      File temp = new File(parent, file.getName() + ".tmp");
      Files.write(temp.toPath(), lines, StandardCharsets.UTF_8);
      Files.move(
          temp.toPath(),
          file.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE);
    } catch (IOException e) {
      LOGGER.error("Could not write the record", e);
    }
  }

  private static String version(String modid) {
    ModContainer container = Loader.instance().getIndexedModList().get(modid);
    return container == null ? "not loaded" : container.getVersion();
  }
}
