package com.dinoyoshi.immersiveenchanting.packrun;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Opens a fresh flat world from the main menu, rolls the pack's loot tables after the join (the
 * dungeon chest, fishing and zombies), kills champions of every tier under each loot setup and book
 * mode, writes the record to {@code packrun/record.tsv} in the game folder, then quits. The pack
 * run's verifier reads the record and the log.
 */
@Mod(
    modid = "packrun",
    name = "Pack Run",
    version = "1.0.0",
    clientSideOnly = true,
    acceptedMinecraftVersions = "[1.12.2]")
public final class PackRun {

  static final String WORLD = "packrun";
  static final String DUNGEON = "minecraft:chests/simple_dungeon";
  static final int DUNGEON_ROLLS = 200;
  static final String FISHING = "fishingmadebetter:fishing_combined";
  static final String ZOMBIE = "minecraft:entities/zombie";
  static final int TABLE_ROLLS = 400;
  private static final String[] MODS = {"immersiveenchanting", "loottweaker", "champions"};
  private static final Logger LOGGER = LogManager.getLogger("packrun");
  private static final int TICKS_IN_WORLD = 400;

  private boolean started;
  private int ticksInWorld;
  private boolean finished;

  @Mod.EventHandler
  public void init(FMLInitializationEvent event) {
    MinecraftForge.EVENT_BUS.register(this);
  }

  @SubscribeEvent
  public void onTick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END || finished) {
      return;
    }
    Minecraft mc = Minecraft.getMinecraft();
    if (!started && mc.world == null && mc.currentScreen instanceof GuiMainMenu) {
      started = true;
      LOGGER.info("Opening the test world");
      WorldSettings settings =
          new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT);
      settings.enableCommands();
      mc.launchIntegratedServer(WORLD, WORLD, settings);
      return;
    }
    if (mc.player != null && mc.world != null && ++ticksInWorld == TICKS_IN_WORLD) {
      finished = true;
      Thread worker = new Thread(() -> work(mc), "packrun");
      worker.setDaemon(true);
      worker.start();
    }
  }

  /** Rolls off the client thread, so the game keeps running. */
  private static void work(Minecraft mc) {
    List<String> lines = new ArrayList<>();
    try {
      MinecraftServer server = mc.getIntegratedServer();
      lines.addAll(server.callFromMainThread(() -> roll(server)).get());
      lines.add("done");
    } catch (Throwable e) {
      LOGGER.error("The pack run stopped", e);
      lines.add("error\t" + e);
    }
    try {
      write(mc.gameDir, lines);
      LOGGER.info("Record written");
    } catch (IOException e) {
      LOGGER.error("Could not write the record", e);
    }
    mc.addScheduledTask(mc::shutdown);
  }

  private static List<String> roll(MinecraftServer server) {
    WorldServer world = server.getWorld(0);
    EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
    List<String> lines = new ArrayList<>(LootRolls.roll(world, player, DUNGEON, DUNGEON_ROLLS));
    lines.addAll(LootRolls.rollTable(world, player, FISHING, TABLE_ROLLS, null));
    lines.addAll(LootRolls.rollTable(world, player, ZOMBIE, TABLE_ROLLS, new EntityZombie(world)));
    lines.addAll(ChampionKills.run(server, world, player));
    for (String mod : MODS) {
      lines.add("mod\t" + mod + "\t" + version(mod));
    }
    return lines;
  }

  private static String version(String modid) {
    ModContainer container = Loader.instance().getIndexedModList().get(modid);
    return container == null ? "not loaded" : container.getVersion();
  }

  private static void write(File gameDir, List<String> lines) throws IOException {
    File out = new File(gameDir, "packrun/record.tsv");
    out.getParentFile().mkdirs();
    try (Writer writer = Files.newBufferedWriter(out.toPath(), StandardCharsets.UTF_8)) {
      for (String line : lines) {
        writer.write(line);
        writer.write('\n');
      }
    }
  }
}
