package com.dinoyoshi.immersiveenchanting.gametest;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.lwjgl.opengl.Display;

/** Creates the test world, runs every scenario, writes the report and exits the JVM. */
final class Suite {

  private static final long TIME_LIMIT_MS = 900_000L;
  private static final String ONLY_PROPERTY = "immersiveenchanting.gameTestOnly";
  private static final String SKIP_PROPERTY = "immersiveenchanting.gameTestSkip";
  private static final String REPEAT_PROPERTY = "immersiveenchanting.gameTestRepeat";
  private static final String WORLD_NAME = "immersiveenchanting-gametest";
  private static final String REPORT_PROPERTY = "immersiveenchanting.gameTestReport";
  private static final String PHASE_PROPERTY = "immersiveenchanting.gameTestPhase";
  private static final String AFTER_RESTART = "after-restart";
  private static final String WORLDGEN = "worldgen";
  private static final String DEFAULT_REPORT = "build/game-tests/report.txt";
  private static final boolean PREVIEW = Boolean.getBoolean("immersiveenchanting.gameTestPreview");
  private static final boolean MAXIMIZED =
      Boolean.getBoolean("immersiveenchanting.gameTestMaximized");

  private final Harness harness;
  private final Report report =
      new Report(new File(System.getProperty(REPORT_PROPERTY, DEFAULT_REPORT)));
  private final AtomicBoolean finished = new AtomicBoolean();

  Suite(Harness harness) {
    this.harness = harness;
  }

  void start() {
    daemon(this::drive, "immersiveenchanting-game-tests").start();
    daemon(this::watch, "immersiveenchanting-game-watchdog").start();
  }

  private void drive() {
    try {
      harness.onClient(
          () -> {
            Display.setResizable(PREVIEW || MAXIMIZED);
            return null;
          });
      if (!PREVIEW && !MAXIMIZED) {
        harness.pinWindow();
      }
      List<Scenario> scenarios;
      if (Harness.dedicated()) {
        harness.awaitDedicatedWorld();
        scenarios = new ArrayList<>();
        // The default phase runs before the server restarts; the after-restart phase runs only its
        // own.
        if (AFTER_RESTART.equals(System.getProperty(PHASE_PROPERTY))) {
          scenarios.addAll(LibraryScenarios.afterRestart());
        } else if (WORLDGEN.equals(System.getProperty(PHASE_PROPERTY))) {
          scenarios.addAll(NaturalLibraryScenarios.all());
        } else {
          scenarios.addAll(DedicatedScenarios.all());
          scenarios.addAll(LibraryScenarios.all());
          scenarios.addAll(LibraryShelfScenarios.all());
        }
      } else {
        harness.launchWorld(WORLD_NAME);
        harness.awaitWorld();
        harness.prepareWorld();
        scenarios = Scenarios.all();
      }
      if (PREVIEW) {
        FidelityScenarios.preview(harness);
        harness.useMaximizedWindow();
        finished.set(true);
        Report.note("PREVIEW ready; close the window to exit");
        return;
      }
      if (MAXIMIZED) {
        harness.useMaximizedWindow();
        Report.note(
            "MAXIMIZED functional run; sizing and fidelity scenarios require a separate fixed-frame run");
      }
      for (int round = 0; round < repeat(); round++) {
        for (Scenario scenario : scenarios) {
          if (selected(scenario) && (!MAXIMIZED || !requiresFixedFrame(scenario))) {
            runScenario(scenario);
          }
        }
      }
      harness.stopServer();
      finish(report.failed() == 0 ? 0 : 1);
    } catch (Exception e) {
      report.fail("setup", e.toString());
      harness.stopServer();
      finish(1);
    }
  }

  private void runScenario(Scenario scenario) {
    Report.note("BEGIN " + scenario.name);
    try {
      report.pass(scenario.name, scenario.body.run(harness));
    } catch (ScenarioFailed e) {
      report.fail(scenario.name, e.getMessage());
    } catch (Exception e) {
      report.fail(scenario.name, "error: " + e);
    }
    Report.note("END " + scenario.name);
  }

  private void watch() {
    try {
      Thread.sleep(TIME_LIMIT_MS * repeat());
    } catch (InterruptedException e) {
      return;
    }
    if (!finished.get()) {
      report.fail("suite", "timed out after " + TIME_LIMIT_MS * repeat() / 1000 + " s");
      finish(2);
    }
  }

  private void finish(int code) {
    if (!finished.compareAndSet(false, true)) {
      return;
    }
    report.write();
    // A hard exit skips the client's shutdown hook, which can wait forever on the stopped server.
    FMLCommonHandler.instance().exitJava(code, true);
  }

  /**
   * Scenarios whose name contains one of the comma-separated filters, or all without a filter,
   * except those whose name contains one of the skip filters.
   */
  private static boolean selected(Scenario scenario) {
    return matches(scenario, System.getProperty(ONLY_PROPERTY, ""), true)
        && !matches(scenario, System.getProperty(SKIP_PROPERTY, ""), false);
  }

  private static boolean matches(Scenario scenario, String filters, boolean whenEmpty) {
    if (filters.isEmpty()) {
      return whenEmpty;
    }
    for (String filter : filters.split(",")) {
      if (scenario.name.contains(filter.trim())) {
        return true;
      }
    }
    return false;
  }

  private static boolean requiresFixedFrame(Scenario scenario) {
    return "window-sizing".equals(scenario.name)
        || FidelityScenarios.all().stream().anyMatch(s -> s.name.equals(scenario.name));
  }

  private static int repeat() {
    return Math.max(1, Integer.getInteger(REPEAT_PROPERTY, 1));
  }

  private static Thread daemon(Runnable task, String name) {
    Thread thread = new Thread(task, name);
    thread.setDaemon(true);
    return thread;
  }
}
