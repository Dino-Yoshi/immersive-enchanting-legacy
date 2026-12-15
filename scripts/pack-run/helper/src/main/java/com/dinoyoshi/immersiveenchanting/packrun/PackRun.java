package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Opens a fresh flat world from the main menu for the pack's loot tables, Champion and Infernal
 * Mobs checks, fishing catches, pickups and a death. It then creates three fresh OTG worlds for
 * generated-area checks under REPLACE, REMOVE and option-off settings. It writes the record to
 * {@code packrun/record.tsv} in the game folder as it goes, then quits for the verifier.
 *
 * <p>Every stage has a time limit, and a stage that loses its server, its player or its connection
 * fails with an error row that names the stage and the last step.
 */
@Mod(
    modid = "packrun",
    name = "Pack Run",
    version = "1.0.0",
    clientSideOnly = true,
    acceptedMinecraftVersions = "[1.12.2]")
public final class PackRun {

  static final String WORLD = "packrun";
  private static final String SPEED = System.getenv("PACKRUN_SPEED");
  private static final boolean SPEED_ONLY = "1".equals(SPEED) || "OFF".equals(SPEED);

  /** The timing run's book mode: REPLACE with the follow option on, or OFF with it off. */
  private static final String SPEED_MODE = "OFF".equals(SPEED) ? "OFF" : "REPLACE";

  private static final Logger LOGGER = LogManager.getLogger("packrun");
  private static final int TICKS_IN_WORLD = 400;
  private static final long START_SECONDS = 300L;
  private static final long FLAT_WORK_SECONDS = 600L;
  private static final long OTG_GRACE_SECONDS = 300L;
  private static final long WATCHDOG_GRACE_SECONDS = 60L;
  private static final long WATCHDOG_EVERY_MS = 5000L;

  /** A step of the run that works off the client thread and may fail. */
  private interface Work {
    void run(Minecraft mc) throws Exception;
  }

  private enum Stage {
    FLAT_MENU,
    FLAT_WORLD,
    FLAT_WORK,
    OTG_MENU,
    OTG_WORLD,
    OTG_WORK,
    DONE;

    /** Stages that need the client in a world. */
    boolean inWorld() {
      return this == FLAT_WORLD || this == FLAT_WORK || this == OTG_WORLD || this == OTG_WORK;
    }

    /** Stages whose work runs on the worker thread. */
    boolean working() {
      return this == FLAT_WORK || this == OTG_WORK;
    }
  }

  private final AtomicBoolean finished = new AtomicBoolean();

  /** Work that must run in the client tick: it blocks on the server or changes the world. */
  private final Queue<Runnable> clientWork = new ConcurrentLinkedQueue<>();

  private volatile Stage stage = Stage.FLAT_MENU;
  private volatile Steps steps;
  private volatile Record record;
  private volatile long stageStart = System.nanoTime();
  private long otgStart;
  private int otgWorldIndex = SeedSearch.enabled() ? SeedSearch.start() : 0;
  private int ticks;

  @Mod.EventHandler
  public void init(FMLInitializationEvent event) {
    record = new Record(Minecraft.getMinecraft().gameDir);
    ChunkDriver.register();
    MinecraftForge.EVENT_BUS.register(this);
    startWatchdog();
  }

  @SubscribeEvent
  public void onTick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END) {
      return;
    }
    Minecraft mc = Minecraft.getMinecraft();
    Runnable next;
    while ((next = clientWork.poll()) != null) {
      next.run();
    }
    if (stage == Stage.DONE) {
      return;
    }
    try {
      watch(mc);
      if (stage != Stage.DONE) {
        step(mc);
      }
    } catch (RuntimeException e) {
      fail(mc, where() + ": " + e);
    }
  }

  /** Moves the run on when its world is ready. */
  private void step(Minecraft mc) {
    switch (stage) {
      case FLAT_MENU:
        if (mc.world == null && mc.currentScreen instanceof GuiMainMenu) {
          if (SeedSearch.enabled()) {
            SeedSearch.begin();
            launchSearchWorld(mc);
            break;
          }
          if (SPEED_ONLY) {
            launchSpeedWorld(mc);
            break;
          }
          LOGGER.info("Opening the test world");
          WorldSettings settings =
              new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT);
          settings.enableCommands();
          mc.launchIntegratedServer(WORLD, WORLD, settings);
          setStage(Stage.FLAT_WORLD);
        }
        break;
      case FLAT_WORLD:
        if (joined(mc) && ++ticks == TICKS_IN_WORLD) {
          setStage(Stage.FLAT_WORK);
          startWork(mc, this::runFlat);
        }
        break;
      case OTG_MENU:
        if (mc.world == null && mc.currentScreen instanceof GuiMainMenu) {
          if (SeedSearch.enabled()) {
            launchSearchWorld(mc);
            break;
          }
          String mode = OtgWorld.mode(otgWorldIndex);
          boolean followMode = OtgWorld.followsMode(otgWorldIndex);
          LOGGER.info("Opening generated-area world {}", mode);
          BookMode.setWorldGeneration(mode.equals("OFF") ? "REPLACE" : mode, followMode);
          WorldSettings settings =
              new WorldSettings(OtgWorld.seed(), GameType.CREATIVE, true, false, otgType());
          settings.setGeneratorOptions(OtgWorld.GENERATOR_OPTIONS);
          settings.enableCommands();
          OtgWorld.forgetFlatWorld();
          otgStart = System.nanoTime();
          String worldName = OtgWorld.worldName(otgWorldIndex);
          mc.launchIntegratedServer(worldName, worldName, settings);
          setStage(Stage.OTG_WORLD);
        }
        break;
      case OTG_WORLD:
        if (joined(mc) && ++ticks == TICKS_IN_WORLD) {
          setStage(Stage.OTG_WORK);
          startWork(mc, this::runOtg);
        }
        break;
      default:
        break;
    }
  }

  /** The watchdog, in the client tick: each stage's time limit, and a lost world or server. */
  private void watch(Minecraft mc) {
    Stage current = stage;
    long limit = limitSeconds(current);
    if (seconds(stageStart) > limit) {
      fail(mc, where() + ": the stage ran past its " + limit + " s limit");
      return;
    }
    if (current.inWorld() && mc.currentScreen instanceof GuiDisconnected) {
      fail(mc, where() + ": the client was disconnected");
      return;
    }
    if (!current.working()) {
      return;
    }
    MinecraftServer server = mc.getIntegratedServer();
    if (mc.world == null || mc.player == null) {
      fail(mc, where() + ": the client left the world");
    } else if (server == null || !server.isServerRunning()) {
      fail(mc, where() + ": the server stopped");
    }
  }

  /**
   * Halts the game when no row or stage change has come for a stage's limit plus a minute. The
   * record is closed first, so a hang still ends with a record.
   */
  private void startWatchdog() {
    Thread watchdog =
        new Thread(
            () -> {
              while (stage != Stage.DONE) {
                if (!sleep(WATCHDOG_EVERY_MS)) {
                  return;
                }
                Stage current = stage;
                long quiet = seconds(Math.max(stageStart, record.lastActivity()));
                if (quiet > limitSeconds(current) + WATCHDOG_GRACE_SECONDS) {
                  String message = "watchdog: " + where() + " made no progress for " + quiet + " s";
                  LOGGER.error("The pack run stopped: {}", message);
                  record.add("error\t" + message);
                  record.close();
                  Runtime.getRuntime().halt(3);
                }
              }
            },
            "packrun-watchdog");
    watchdog.setDaemon(true);
    watchdog.start();
  }

  private static boolean sleep(long millis) {
    try {
      Thread.sleep(millis);
      return true;
    } catch (InterruptedException e) {
      return false;
    }
  }

  private static long limitSeconds(Stage stage) {
    switch (stage) {
      case FLAT_MENU:
      case FLAT_WORLD:
        return START_SECONDS;
      case FLAT_WORK:
        return FLAT_WORK_SECONDS;
      default:
        return OtgWorld.CAP_SECONDS + OTG_GRACE_SECONDS;
    }
  }

  private String where() {
    Steps current = steps;
    return stage + " at step " + (current == null ? "none" : current.lastStep());
  }

  private void setStage(Stage next) {
    stage = next;
    stageStart = System.nanoTime();
    ticks = 0;
  }

  private static boolean joined(Minecraft mc) {
    return mc.player != null && mc.world != null;
  }

  private static WorldType otgType() {
    WorldType type = WorldType.byName(OtgWorld.WORLD_TYPE);
    if (type == null) {
      throw new IllegalStateException("no world type " + OtgWorld.WORLD_TYPE);
    }
    return type;
  }

  private void launchSpeedWorld(Minecraft mc) {
    setSpeedBooks();
    WorldSettings settings =
        new WorldSettings(OtgWorld.seed(), GameType.CREATIVE, true, false, otgType());
    settings.setGeneratorOptions(OtgWorld.GENERATOR_OPTIONS);
    settings.enableCommands();
    OtgWorld.forgetFlatWorld();
    otgStart = System.nanoTime();
    String name = OtgWorld.worldName(0);
    LOGGER.info("Opening the generation speed world");
    mc.launchIntegratedServer(name, name, settings);
    setStage(Stage.OTG_WORLD);
  }

  private static long seconds(long startNanos) {
    return TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - startNanos);
  }

  private void startWork(Minecraft mc, Work work) {
    Thread worker =
        new Thread(
            () -> {
              try {
                work.run(mc);
              } catch (Throwable e) {
                fail(mc, where() + ": " + e);
              }
            },
            "packrun");
    worker.setDaemon(true);
    worker.start();
  }

  private void runFlat(Minecraft mc) throws Exception {
    MinecraftServer server = mc.getIntegratedServer();
    steps = new Steps(server, record);
    FlatRolls.run(server, steps);
    clientWork.add(() -> leaveFlat(mc));
  }

  /**
   * Leaves the flat world for the main menu, in the client tick. Not in a scheduled task: the
   * integrated server's stop adds scheduled tasks, so waiting for it there would deadlock.
   */
  private void leaveFlat(Minecraft mc) {
    mc.world.sendQuittingDisconnectingPacket();
    mc.loadWorld((WorldClient) null);
    mc.displayGuiScreen(new GuiMainMenu());
    setStage(Stage.OTG_MENU);
  }

  private void runOtg(Minecraft mc) throws Exception {
    MinecraftServer server = mc.getIntegratedServer();
    steps = new Steps(server, record);
    if (SeedSearch.enabled()) {
      runSearch(mc, server);
      return;
    }
    if (SPEED_ONLY) {
      runSpeed(server);
      finish(mc);
      return;
    }
    int index = otgWorldIndex;
    String mode = OtgWorld.mode(index);
    Villages.Square village =
        OtgWorld.generateAreas(steps, server, otgStart, mode, OtgWorld.followsMode(index));
    if (index == 0) {
      OtgWorld.run(steps, server, otgStart, village);
    }
    if (index + 1 == 3) {
      finish(mc);
    } else {
      clientWork.add(() -> leaveOtg(mc));
    }
  }

  /** Launches the fresh world of the current try, seeded from the try's index. */
  private void launchSearchWorld(Minecraft mc) {
    int index = otgWorldIndex;
    WorldSettings settings =
        new WorldSettings(SeedSearch.seed(index), GameType.CREATIVE, true, false, otgType());
    settings.setGeneratorOptions(OtgWorld.GENERATOR_OPTIONS);
    settings.enableCommands();
    OtgWorld.forgetFlatWorld();
    otgStart = System.nanoTime();
    String name = SeedSearch.worldName(index);
    LOGGER.info("Opening seed search world {}", index);
    mc.launchIntegratedServer(name, name, settings);
    setStage(Stage.OTG_WORLD);
  }

  /** Makes one try, then stops when it found a library or hit the cap, else moves on. */
  private void runSearch(Minecraft mc, MinecraftServer server) throws Exception {
    int index = otgWorldIndex;
    if (SeedSearch.attempt(steps, server, index)) {
      SeedSearch.keep(index, steps);
      finish(mc);
    } else if (index + 1 >= SeedSearch.tries()) {
      steps.add("search\tcapped\t" + SeedSearch.tries());
      finish(mc);
    } else if (index + 1 - SeedSearch.start() >= SeedSearch.batch()) {
      steps.add("search\tbatch\t" + (index + 1));
      finish(mc);
    } else {
      clientWork.add(() -> leaveOtg(mc));
    }
  }

  /** Sets the book options of the timing run: REPLACE with the follow option, or OFF without it. */
  private static void setSpeedBooks() {
    BookMode.setWorldGeneration("REPLACE", SPEED_MODE.equals("REPLACE"));
  }

  private void runSpeed(MinecraftServer server) throws Exception {
    setSpeedBooks();
    steps.call(
        "install generation timing",
        () -> {
          GenerationSpeed.install();
          return null;
        });
    long done = ChunkDriver.run(steps, server, SPEED_MODE);
    for (String row : GenerationSpeed.rows(ChunkDriver.generationNanos(), done)) {
      steps.add(row);
    }
    steps.add("mode\t" + SPEED_MODE);
    steps.flush();
  }

  /** Leaves one fresh OTG world before the next mode starts in the same game process. */
  private void leaveOtg(Minecraft mc) {
    mc.world.sendQuittingDisconnectingPacket();
    mc.loadWorld((WorldClient) null);
    mc.displayGuiScreen(new GuiMainMenu());
    otgWorldIndex++;
    setStage(Stage.OTG_MENU);
  }

  private void fail(Minecraft mc, String message) {
    LOGGER.error("The pack run stopped: {}", message);
    record.add("error\t" + message);
    finish(mc);
  }

  /** Closes the record once and quits the game. */
  private void finish(Minecraft mc) {
    if (!finished.compareAndSet(false, true)) {
      return;
    }
    stage = Stage.DONE;
    record.close();
    clientWork.add(mc::shutdown);
  }
}
