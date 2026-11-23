package com.dinoyoshi.immersiveenchanting.gametest;

import java.io.File;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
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

  private static final WorldSettings SETTINGS =
      new WorldSettings(1L, GameType.SURVIVAL, false, false, WorldType.FLAT);

  private final AtomicInteger ticks = new AtomicInteger();
  private volatile UUID playerId;
  private volatile String worldName;
  private volatile int[] pointer;

  /** Called from the client END tick. */
  void onClientTick() {
    ticks.incrementAndGet();
  }

  /** Holds the pointer at a screen position for every frame, as a player's held mouse does. */
  void pointAt(int x, int y) {
    pointer = new int[] {x, y};
  }

  void releasePointer() {
    pointer = null;
  }

  /** The held pointer position, or null when the real mouse is used. */
  int[] pointer() {
    return pointer;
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
    worldName = name;
    onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          deleteRecursively(new File(mc.gameDir, "saves/" + name));
          mc.launchIntegratedServer(name, name, SETTINGS);
          return null;
        });
  }

  /** Quits to the main menu and opens the same save again. The save is kept. */
  void reloadWorld() throws Exception {
    onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          mc.world.sendQuittingDisconnectingPacket();
          mc.loadWorld(null);
          mc.displayGuiScreen(new GuiMainMenu());
          return null;
        });
    awaitUntil(
        "the world to unload", false, () -> Minecraft.getMinecraft().world == null, LOAD_TICKS);
    onClient(
        () -> {
          Minecraft.getMinecraft().launchIntegratedServer(worldName, worldName, SETTINGS);
          return null;
        });
    awaitWorld();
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

  // Player and blocks, placed and used the way a survival player does.

  /** Moves the player with the console's tp command and waits until the client has the spot. */
  void teleport(double x, double y, double z, float yaw, float pitch) throws Exception {
    String name = clientPlayerName();
    runServerCommand(
        String.format(Locale.ROOT, "tp %s %.2f %.2f %.2f %.1f %.1f", name, x, y, z, yaw, pitch));
    awaitUntil(
        "the player to arrive",
        false,
        () -> Minecraft.getMinecraft().player.getDistanceSq(x, y, z) < 0.25,
        200);
  }

  /** Sets a block on the server and waits until the client shows the same state. */
  void placeBlock(BlockPos pos, IBlockState state) throws Exception {
    onServer(
        () -> {
          world().setBlockState(pos, state);
          return null;
        });
    awaitUntil(
        "the block to reach the client",
        false,
        () -> state.equals(Minecraft.getMinecraft().world.getBlockState(pos)),
        200);
  }

  /** Puts the stack in the server player's main hand and waits until the client has it. */
  void holdOnServer(ItemStack stack) throws Exception {
    onServer(
        () -> {
          serverPlayer().setHeldItem(EnumHand.MAIN_HAND, stack.copy());
          return null;
        });
    awaitUntil(
        "the held item to reach the client",
        false,
        () ->
            ItemStack.areItemStacksEqual(
                Minecraft.getMinecraft().player.getHeldItemMainhand(), stack),
        200);
  }

  /** Right-clicks a block face with the main hand, at a point relative to the block. */
  EnumActionResult rightClick(BlockPos pos, EnumFacing face, double hitX, double hitY, double hitZ)
      throws Exception {
    return onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          Vec3d hit = new Vec3d(pos.getX() + hitX, pos.getY() + hitY, pos.getZ() + hitZ);
          return mc.playerController.processRightClickBlock(
              mc.player, mc.world, pos, face, hit, EnumHand.MAIN_HAND);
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

  static WorldServer world() {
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
