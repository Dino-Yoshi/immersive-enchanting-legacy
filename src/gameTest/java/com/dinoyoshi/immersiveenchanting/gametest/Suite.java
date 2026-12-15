package com.dinoyoshi.immersiveenchanting.gametest;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraftforge.fml.common.FMLCommonHandler;
import org.lwjgl.opengl.Display;

/** Creates the test world, runs every scenario, writes the report and exits the JVM. */
final class Suite {

  private static final long TIME_LIMIT_MS = 900_000L;
  private static final String ONLY_PROPERTY = "immersiveenchanting.gameTestOnly";
  private static final String SKIP_PROPERTY = "immersiveenchanting.gameTestSkip";
  private static final String REPEAT_PROPERTY = "immersiveenchanting.gameTestRepeat";
  private static final String LAUNCH_PROPERTY = "immersiveenchanting.gameTestLaunch";
  private static final String SHARD_PROPERTY = "immersiveenchanting.gameTestShard";
  private static final String SHARD_START_PROPERTY = "immersiveenchanting.gameTestShardStart";
  private static final String FAIL_FAST_PROPERTY = "immersiveenchanting.gameTestFailFast";

  /** The scenarios that run first under fail-fast, so a broken setup shows at once. */
  private static final Set<String> SMOKE =
      new HashSet<>(Arrays.asList("smoke", "sme-enchantments-registered", "sme-default-smoke"));

  private static final String WORLD_NAME = "immersiveenchanting-gametest";
  private static final String REPORT_PROPERTY = "immersiveenchanting.gameTestReport";
  private static final String PHASE_PROPERTY = "immersiveenchanting.gameTestPhase";
  private static final String AFTER_RESTART = "after-restart";
  private static final String WORLDGEN = "worldgen";
  private static final String SME_SYNC = "sme-sync";
  private static final String LOOTTWEAKER = "loottweaker";
  private static final String DEFAULT_REPORT = "build/game-tests/report.txt";
  private static final boolean PREVIEW = Boolean.getBoolean("immersiveenchanting.gameTestPreview");
  private static final boolean MAXIMIZED =
      Boolean.getBoolean("immersiveenchanting.gameTestMaximized");
  private static final boolean FAIL_FAST = Boolean.getBoolean(FAIL_FAST_PROPERTY);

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
          scenarios.addAll(FishingStructureScenarios.structures());
          scenarios.addAll(GeneratedChestScenarios.all());
          scenarios.addAll(GeneratedChestDeferredScenarios.all());
          scenarios.addAll(GeneratedChestAutomationScenarios.all());
          scenarios.addAll(GeneratedChestFailureScenarios.all());
          scenarios.addAll(GeneratedChestRuleScenarios.all());
          scenarios.addAll(FreshChunkScenarios.all());
          // The safety scenarios leave a generator failure behind, which would flag later chunk
          // loads.
          scenarios.addAll(GeneratedChestSafetyScenarios.all());
        } else if (SME_SYNC.equals(System.getProperty(PHASE_PROPERTY))) {
          scenarios.addAll(DedicatedUpgradeScenarios.all());
        } else if (LOOTTWEAKER.equals(System.getProperty(PHASE_PROPERTY))) {
          scenarios.addAll(LootTweakerScenarios.all());
        } else {
          scenarios.addAll(DedicatedScenarios.all());
          scenarios.addAll(MobDropScenarios.dedicated());
          scenarios.addAll(SpawnedDropScenarios.dedicated());
          scenarios.addAll(LibraryScenarios.all());
          scenarios.addAll(LibraryShelfScenarios.all());
          scenarios.addAll(FishingStructureScenarios.fishing());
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
      List<Scenario> chosen = chosen(scenarios);
      boolean stopped = false;
      for (int round = 0; round < repeat() && !stopped; round++) {
        for (Scenario scenario : chosen) {
          if (MAXIMIZED && requiresFixedFrame(scenario)) {
            continue;
          }
          runScenario(scenario);
          if (FAIL_FAST && report.failed() > 0) {
            Report.note("FAIL FAST stopped after " + scenario.name);
            stopped = true;
            break;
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
   * The scenarios this run plays: those of its launch whose name passes the name filters and that
   * fall in its shard, in order. Under fail-fast the smoke scenarios come first.
   */
  private static List<Scenario> chosen(List<Scenario> scenarios) {
    List<Scenario> result = new ArrayList<>();
    for (Scenario scenario : scenarios) {
      if (inLaunch(scenario) && selected(scenario) && inShard(scenarios, scenario)) {
        result.add(scenario);
      }
    }
    if (FAIL_FAST) {
      result.sort((a, b) -> Boolean.compare(!SMOKE.contains(a.name), !SMOKE.contains(b.name)));
    }
    return result;
  }

  /**
   * Two shards split the scenario list at the shard start, a scenario name: shard 1/2 runs the
   * scenarios before it, 2/2 the rest. The split keeps scenarios that share state in one run.
   */
  private static boolean inShard(List<Scenario> scenarios, Scenario scenario) {
    String shard = System.getProperty(SHARD_PROPERTY, "");
    if (shard.isEmpty()) {
      return true;
    }
    if (!"1/2".equals(shard) && !"2/2".equals(shard)) {
      throw new IllegalArgumentException("the shard is " + shard + ", not 1/2 or 2/2");
    }
    String start = System.getProperty(SHARD_START_PROPERTY, "");
    int startIndex = -1;
    for (int i = 0; i < scenarios.size(); i++) {
      if (scenarios.get(i).name.equals(start)) {
        startIndex = i;
      }
    }
    if (startIndex < 0) {
      throw new IllegalArgumentException("no scenario is named " + start + " to start shard 2");
    }
    boolean first = scenarios.indexOf(scenario) < startIndex;
    return first == "1/2".equals(shard);
  }

  private static boolean inLaunch(Scenario scenario) {
    String launch = System.getProperty(LAUNCH_PROPERTY, "");
    return launch.isEmpty() || Scenario.Launch.valueOf(launch) == scenario.launch;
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
