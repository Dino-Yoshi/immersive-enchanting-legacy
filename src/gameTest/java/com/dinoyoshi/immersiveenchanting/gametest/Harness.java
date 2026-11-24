package com.dinoyoshi.immersiveenchanting.gametest;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketHeldItemChange;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

/**
 * Bridges the scenario thread and the game threads. Scenario code runs off the client thread and
 * reads or changes game state through onClient / onServer, so every access happens on the thread
 * that owns that state.
 */
final class Harness {

  private static final long WAIT_MS = 10_000L;
  private static final int LOAD_TICKS = 1200;
  private static final int SCREENSHOT_DELAY_TICKS = 10;

  /** The frame the reference runner also uses, so screenshots compare pixel for pixel. */
  static final int FRAME_WIDTH = 940;

  static final int FRAME_HEIGHT = 498;
  private static final int SETTLE_TICKS = 20;
  private static final String SCREENSHOT_DIR_PROPERTY = "immersiveenchanting.gameTestDir";
  private static final String DEFAULT_SCREENSHOT_DIR = "build/game-tests";
  private static final String MODE_PROPERTY = "immersiveenchanting.gameTestMode";

  private static final WorldSettings SETTINGS =
      new WorldSettings(1L, GameType.SURVIVAL, false, false, WorldType.FLAT);

  private final AtomicInteger ticks = new AtomicInteger();
  private volatile UUID playerId;
  private volatile String worldName;
  private volatile int[] pointer;
  private boolean fixedFrame = true;

  /** True when the run joins a dedicated server instead of launching its own world. */
  static boolean dedicated() {
    return "dedicated".equals(System.getProperty(MODE_PROPERTY));
  }

  /** The suite starts once the main menu is up, or once the dedicated server has been joined. */
  static boolean readyToStart() {
    Minecraft mc = Minecraft.getMinecraft();
    if (dedicated()) {
      return mc.world != null && mc.player != null && !mc.isIntegratedServerRunning();
    }
    return mc.currentScreen instanceof GuiMainMenu;
  }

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
    if (dedicated()) {
      throw new ScenarioFailed("the server runs in its own process, so it cannot be read here");
    }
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
      if (dedicated() && Minecraft.getMinecraft().world == null) {
        throw new ScenarioFailed("the client left the dedicated server while waiting for " + what);
      }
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
    try {
      // Lets the server's pending container updates reach the client before the player is
      // dropped, so they are not handled after it is gone.
      awaitTicks(SETTLE_TICKS);
      // No quitting packet: it makes the server stop itself on its own thread, and the client
      // can then wait for a shutdown task that thread never runs. loadWorld(null) shuts the
      // server down through its task queue while the server thread is still alive.
      onClient(
          () -> {
            Minecraft mc = Minecraft.getMinecraft();
            Report.note("reload: quitting");
            mc.loadWorld(null);
            Report.note("reload: unloaded");
            mc.displayGuiScreen(new GuiMainMenu());
            return null;
          });
      awaitUntil(
          "the world to unload", false, () -> Minecraft.getMinecraft().world == null, LOAD_TICKS);
      onClient(
          () -> {
            Report.note("reload: launching");
            Minecraft.getMinecraft().launchIntegratedServer(worldName, worldName, SETTINGS);
            return null;
          });
      awaitWorld();
      Report.note("reload: loaded");
    } catch (Exception e) {
      dumpThreads();
      throw e;
    }
  }

  /** Writes every thread's stack so a stalled reload explains itself. */
  private static void dumpThreads() {
    File dir = new File(System.getProperty(SCREENSHOT_DIR_PROPERTY, DEFAULT_SCREENSHOT_DIR));
    dir.mkdirs();
    StringBuilder out = new StringBuilder();
    for (Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces().entrySet()) {
      out.append('"')
          .append(entry.getKey().getName())
          .append("\" ")
          .append(entry.getKey().getState())
          .append('\n');
      for (StackTraceElement frame : entry.getValue()) {
        out.append("\tat ").append(frame).append('\n');
      }
      out.append('\n');
    }
    try {
      Files.write(
          new File(dir, "reload-stall-threads.txt").toPath(),
          out.toString().getBytes(StandardCharsets.UTF_8));
    } catch (IOException e) {
      Report.note("could not write the reload thread dump: " + e);
    }
  }

  /** Waits until the client has joined the dedicated server and has its world. */
  void awaitDedicatedWorld() throws Exception {
    awaitUntil("the dedicated server to join", false, Harness::readyToStart, LOAD_TICKS);
    onServerCommands();
  }

  /** Commands the dedicated server needs before the scenarios, sent as the op player. */
  private void onServerCommands() throws Exception {
    runServerCommand("gamerule doMobSpawning false");
    runServerCommand("gamerule doDaylightCycle false");
    runServerCommand("time set 6000");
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
    if (dedicated()) {
      String block = Block.REGISTRY.getNameForObject(state.getBlock()).toString();
      int meta = state.getBlock().getMetaFromState(state);
      runServerCommand(
          String.format(
              Locale.ROOT,
              "setblock %d %d %d %s %d",
              pos.getX(),
              pos.getY(),
              pos.getZ(),
              block,
              meta));
    } else {
      onServer(
          () -> {
            world().setBlockState(pos, state);
            return null;
          });
    }
    awaitUntil(
        "the block to reach the client",
        false,
        () -> state.equals(Minecraft.getMinecraft().world.getBlockState(pos)),
        200);
  }

  /** Puts the stack in the server player's main hand and waits until the client has it. */
  void holdOnServer(ItemStack stack) throws Exception {
    if (dedicated()) {
      holdByCommand(stack);
      return;
    }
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

  /**
   * Holds the window at the frame the reference runner also uses. A tiling compositor can tile the
   * window, and the window manager can resize it mid-run, so the size is checked and set again
   * before each grab. Hyprland's hyprctl floats and sizes the game's own window, by its pid.
   */
  void pinWindow() throws Exception {
    moveWindowToWorkspace();
    for (int attempt = 0; attempt < 3 && !atFrameSize(); attempt++) {
      onClient(
          () -> {
            Display.setDisplayMode(new DisplayMode(FRAME_WIDTH, FRAME_HEIGHT));
            // Recreating the native window need not send Minecraft a resize event.
            Minecraft.getMinecraft().resize(FRAME_WIDTH, FRAME_HEIGHT);
            return null;
          });
      moveWindowToWorkspace();
      floatOwnWindow();
      awaitTicks(20);
    }
  }

  private boolean atFrameSize() throws Exception {
    return onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          return Display.getWidth() == FRAME_WIDTH
              && Display.getHeight() == FRAME_HEIGHT
              && mc.displayWidth == FRAME_WIDTH
              && mc.displayHeight == FRAME_HEIGHT
              && mc.getFramebuffer().framebufferWidth == FRAME_WIDTH
              && mc.getFramebuffer().framebufferHeight == FRAME_HEIGHT;
        });
  }

  private static void floatOwnWindow() {
    String pid = ownWindowSelector();
    // Try Lua dispatchers first, falling back to the legacy syntax.
    if (hyprctl("dispatch", "hl.dsp.window.float({ action = 'enable', window = '" + pid + "' })")) {
      hyprctl(
          "dispatch",
          "hl.dsp.window.resize({ x = "
              + FRAME_WIDTH
              + ", y = "
              + FRAME_HEIGHT
              + ", relative = false, window = '"
              + pid
              + "' })");
      return;
    }
    hyprctl("dispatch", "setfloating", pid);
    hyprctl(
        "dispatch", "resizewindowpixel", "exact " + FRAME_WIDTH + " " + FRAME_HEIGHT + "," + pid);
  }

  private void maximizeWindow() {
    moveWindowToWorkspace();
    hyprctl(
        "dispatch",
        "hl.dsp.window.fullscreen({ mode = 'maximized', action = 'set', window = '"
            + ownWindowSelector()
            + "' })");
  }

  private static void moveWindowToWorkspace() {
    Integer workspace = Integer.getInteger("immersiveenchanting.gameTestWorkspace");
    if (workspace != null && workspace > 0) {
      hyprctl(
          "dispatch",
          "hl.dsp.window.move({ window = '"
              + ownWindowSelector()
              + "', workspace = "
              + workspace
              + ", follow = false })");
    }
  }

  void useMaximizedWindow() throws Exception {
    fixedFrame = false;
    onClient(
        () -> {
          Display.setResizable(true);
          return null;
        });
    hyprctl(
        "dispatch",
        "hl.dsp.window.float({ action = 'disable', window = '" + ownWindowSelector() + "' })");
    maximizeWindow();
    awaitTicks(20);
  }

  private static String ownWindowSelector() {
    String name = ManagementFactory.getRuntimeMXBean().getName();
    return "pid:" + name.substring(0, name.indexOf('@'));
  }

  /** Runs hyprctl when it is installed. Anywhere else the window keeps the size it has. */
  private static boolean hyprctl(String... arguments) {
    String[] command = new String[arguments.length + 1];
    command[0] = "hyprctl";
    System.arraycopy(arguments, 0, command, 1, arguments.length);
    try {
      Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
      if (!process.waitFor(5, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        return false;
      }
      byte[] out = new byte[4096];
      int n = process.getInputStream().read(out);
      return process.exitValue() == 0
          && n > 0
          && "ok".equals(new String(out, 0, n, StandardCharsets.UTF_8).trim());
    } catch (IOException e) {
      // Not a Hyprland session.
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    return false;
  }

  /** Waits a few ticks so the frame is drawn, then saves it as name.png. */
  void screenshot(String name) throws Exception {
    screenshot(name, SCREENSHOT_DELAY_TICKS);
  }

  /** Grabs the frame after delayTicks, so a timed state such as a hold is caught where it is. */
  void screenshot(String name, int delayTicks) throws Exception {
    if (fixedFrame) {
      pinWindow();
    }
    // Recipe and tutorial toasts are world HUD, not the GUI being compared, so they are cleared.
    onClient(
        () -> {
          Minecraft.getMinecraft().getToastGui().clear();
          return null;
        });
    awaitTicks(delayTicks);
    File dir = new File(System.getProperty(SCREENSHOT_DIR_PROPERTY, DEFAULT_SCREENSHOT_DIR));
    File captureDir = fixedFrame ? dir : new File(dir, "maximized");
    Files.createDirectories(captureDir.toPath());
    onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          if (fixedFrame) {
            check(
                mc.displayWidth == FRAME_WIDTH && mc.displayHeight == FRAME_HEIGHT,
                "the window is "
                    + mc.displayWidth
                    + "x"
                    + mc.displayHeight
                    + ", not "
                    + FRAME_WIDTH
                    + "x"
                    + FRAME_HEIGHT);
          }
          check(
              mc.displayWidth == Display.getWidth()
                  && mc.displayHeight == Display.getHeight()
                  && mc.getFramebuffer().framebufferWidth == mc.displayWidth
                  && mc.getFramebuffer().framebufferHeight == mc.displayHeight,
              "the window, renderer and framebuffer sizes disagree");
          ITextComponent saved =
              ScreenShotHelper.saveScreenshot(
                  captureDir,
                  name + ".png",
                  mc.displayWidth,
                  mc.displayHeight,
                  mc.getFramebuffer());
          check(
              saved instanceof TextComponentTranslation
                  && "screenshot.success".equals(((TextComponentTranslation) saved).getKey()),
              "could not save screenshot: " + saved.getUnformattedText());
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

  /**
   * Stops the dedicated server from the op player, then gives the packet a moment to leave. Does
   * nothing for the integrated server, which the client stops with its own exit.
   */
  void stopServer() {
    if (!dedicated()) {
      return;
    }
    try {
      runServerCommand("stop");
      Thread.sleep(1000L);
    } catch (Exception e) {
      // The client may already be gone; the build waits for the server process either way.
    }
  }

  /**
   * Runs a command. The integrated server takes it as its console, which may use any command. A
   * dedicated server takes it as the op player's chat, so the client sends it.
   */
  int runServerCommand(String command) throws Exception {
    if (dedicated()) {
      return onClient(
          () -> {
            Minecraft.getMinecraft().player.sendChatMessage("/" + command);
            return 0;
          });
    }
    return onServer(
        () -> {
          IntegratedServer server = Minecraft.getMinecraft().getIntegratedServer();
          return server.getCommandManager().executeCommand(server, command);
        });
  }

  // Helpers.

  /** Clears the op player, gives the stack, and holds the first hotbar slot where it lands. */
  private void holdByCommand(ItemStack stack) throws Exception {
    String player = clientPlayerName();
    runServerCommand("clear " + player);
    awaitUntil(
        "the inventory to clear",
        false,
        () -> Minecraft.getMinecraft().player.inventory.isEmpty(),
        200);
    onClient(
        () -> {
          Minecraft.getMinecraft().player.inventory.currentItem = 0;
          Minecraft.getMinecraft().getConnection().sendPacket(new CPacketHeldItemChange(0));
          return null;
        });
    if (!stack.isEmpty()) {
      String nbt = stack.getTagCompound() == null ? "" : " " + stack.getTagCompound();
      runServerCommand(
          String.format(
              Locale.ROOT,
              "give %s %s %d %d%s",
              player,
              stack.getItem().getRegistryName(),
              stack.getCount(),
              stack.getMetadata(),
              nbt));
    }
    awaitUntil(
        "the held item to reach the client",
        false,
        () ->
            ItemStack.areItemStacksEqual(
                Minecraft.getMinecraft().player.getHeldItemMainhand(), stack),
        200);
  }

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
