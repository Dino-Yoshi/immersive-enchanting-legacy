package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.MinecraftServer;

/**
 * Runs the pack run's work as short calls on the server thread. Each call is timed and followed by
 * a pause, so the server keeps its connections alive between calls. A call that does not return in
 * time fails its step rather than hanging the run, and every step is saved to the record as it
 * ends.
 */
final class Steps {

  private static final long CALL_TIMEOUT_SECONDS = 60L;
  private static final long PAUSE_MS = 100L;

  /** The calls and rows of one step. */
  interface Body {
    void run() throws Exception;
  }

  private final MinecraftServer server;
  private final Record record;
  private volatile String lastStep = "none";

  Steps(MinecraftServer server, Record record) {
    this.server = server;
    this.record = record;
  }

  String lastStep() {
    return lastStep;
  }

  /** Runs one call on the server thread, records how long it took, and returns its value. */
  <T> T call(String name, Callable<T> work) throws Exception {
    return call(name, CALL_TIMEOUT_SECONDS, work);
  }

  /** Runs one call on the server thread, waiting at most the given seconds for it to return. */
  <T> T call(String name, long timeoutSeconds, Callable<T> work) throws Exception {
    lastStep = name;
    long start = System.nanoTime();
    T value = server.callFromMainThread(work).get(timeoutSeconds, TimeUnit.SECONDS);
    record.add("time\t" + name + "\t" + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
    Thread.sleep(PAUSE_MS);
    return value;
  }

  /** Runs one call that gives record rows, and adds them to the record. */
  void rows(String name, Callable<List<String>> work) throws Exception {
    record.addAll(call(name, work));
    record.save();
  }

  void add(String row) {
    record.add(row);
  }

  void addAll(List<String> rows) {
    record.addAll(rows);
  }

  void flush() {
    record.save();
  }

  /** Runs a step. A failure becomes its error row, and the record is saved when it ends. */
  void step(String name, Body body) {
    lastStep = name;
    try {
      body.run();
    } catch (Exception e) {
      record.add("error\t" + name + ": " + e);
    }
    record.save();
  }
}
