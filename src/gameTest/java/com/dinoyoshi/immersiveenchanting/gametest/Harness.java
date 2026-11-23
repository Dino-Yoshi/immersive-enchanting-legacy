package com.dinoyoshi.immersiveenchanting.gametest;

import java.io.File;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

/**
 * Bridges the scenario thread and the game threads. Scenario code runs off the client thread and
 * reads or changes game state through onClient / onServer, so every access happens on the thread
 * that owns that state.
 */
final class Harness {

  private static final long WAIT_MS = 10_000L;
  private static final int LOAD_TICKS = 1200;
  private static final int SCREENSHOT_DELAY_TICKS = 10;
  private static final String SCREENSHOT_DIR_PROPERTY = "immersiveenchanting.gameTestDir";
  private static final String DEFAULT_SCREENSHOT_DIR = "build/game-tests";

  private final AtomicInteger ticks = new AtomicInteger();
  private volatile UUID playerId;

  /** Called from the client END tick. */
  void onClientTick() {
    ticks.incrementAndGet();
  }

  void check(boolean ok, String message) {
    if (!ok) {
      throw new ScenarioFailed(message);
    }
  }

  // Thread bridge.

  <T> T onClient(Callable<T> task) throws Exception {
    return await(Minecraft.getMinecraft().addScheduledTask(task));
  }

  <T> T onServer(Callable<T> task) throws Exception {
    IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();
    if (server == null) {
      throw new ScenarioFailed("no integrated server running");
    }
    FutureTask<T> future = new FutureTask<>(task);
    server.addScheduledTask(future);
    return await(future);
  }

  private static <T> T await(Future<T> future) throws Exception {
    try {
      return future.get(WAIT_MS, TimeUnit.MILLISECONDS);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof Exception) {
        throw (Exception) e.getCause();
      }
      throw e;
    }
  }

  void awaitTicks(int count) throws InterruptedException {
    int target = ticks.get() + count;
    long deadline = System.currentTimeMillis() + WAIT_MS;
    while (ticks.get() < target) {
      if (System.currentTimeMillis() > deadline) {
        throw new ScenarioFailed("the game stopped ticking");
      }
      Thread.sleep(2L);
    }
  }

  /** Polls the condition once per client tick, on the client or server thread. */
  void awaitUntil(String what, boolean onServerThread, Callable<Boolean> condition, int maxTicks)
      throws Exception {
    for (int i = 0; ; i++) {
      boolean met = Boolean.TRUE.equals(onServerThread ? onServer(condition) : onClient(condition));
      if (met) {
        return;
      }
      if (i >= maxTicks) {
        throw new ScenarioFailed("timed out waiting for " + what);
      }
      awaitTicks(1);
    }
  }

  // World setup.

  void launchWorld(String name) throws Exception {
    onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          deleteRecursively(new File(mc.gameDir, "saves/" + name));
          WorldSettings settings =
              new WorldSettings(1L, GameType.SURVIVAL, false, false, WorldType.FLAT);
          mc.launchIntegratedServer(name, name, settings);
          return null;
        });
  }

  void awaitWorld() throws Exception {
    awaitUntil(
        "the world to load",
        false,
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          return mc.world != null && mc.player != null && mc.getIntegratedServer() != null;
        },
        LOAD_TICKS);
    playerId = onClient(() -> Minecraft.getMinecraft().player.getUniqueID());
    awaitUntil("the server player", true, () -> serverPlayer() != null, 200);
  }

  void prepareWorld() throws Exception {
    onServer(
        () -> {
          WorldServer world = world();
          world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
          world.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
          world.setWorldTime(6000L);
          return null;
        });
    onClient(
        () -> {
          Minecraft.getMinecraft().gameSettings.renderDistanceChunks = 2;
          return null;
        });
  }

  // Observation.

  /** Waits a few ticks so the frame is drawn, then saves it as name.png. */
  void screenshot(String name) throws Exception {
    awaitTicks(SCREENSHOT_DELAY_TICKS);
    File dir = new File(System.getProperty(SCREENSHOT_DIR_PROPERTY, DEFAULT_SCREENSHOT_DIR));
    onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          ScreenShotHelper.saveScreenshot(
              dir, name + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
          return null;
        });
  }

  boolean clientInCreativeMode() throws Exception {
    return onClient(() -> Minecraft.getMinecraft().player.capabilities.isCreativeMode);
  }

  GameType serverGameType() throws Exception {
    return onServer(() -> serverPlayer().interactionManager.getGameType());
  }

  String clientPlayerName() throws Exception {
    return onClient(() -> Minecraft.getMinecraft().player.getName());
  }

  /** Runs a command as the integrated server console, which may use any command. */
  int runServerCommand(String command) throws Exception {
    return onServer(
        () -> {
          IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();
          return server.getCommandManager().executeCommand(server, command);
        });
  }

  // Helpers.

  private static WorldServer world() {
    return Minecraft.getMinecraft().getIntegratedServer().getWorld(0);
  }

  EntityPlayerMP serverPlayer() {
    return Minecraft.getMinecraft().getIntegratedServer().getPlayerList().getPlayerByUUID(playerId);
  }

  private static void deleteRecursively(File file) {
    File[] children = file.listFiles();
    if (children != null) {
      for (File child : children) {
        deleteRecursively(child);
      }
    }
    file.delete();
  }
}
