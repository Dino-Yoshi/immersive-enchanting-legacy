package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

/**
 * Drives the generated-chest scenarios from the op player's chat: plans chunks, requests them,
 * reads what the stand-ins saw and what the chests hold, and sets the option and the mode.
 */
final class GeneratedChestCommand extends CommandBase {

  static final String REPLY = "ietest gen ";

  /**
   * Every reply line, in order. The integrated server runs commands as its console, so a reply does
   * not reach the client's chat there; a scenario reads its replies from here instead.
   */
  static final List<String> REPLIES = new CopyOnWriteArrayList<>();

  @Override
  public String getName() {
    return "ietestgen";
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestgen <option|mode|plan|request|counts|chests> ...";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length < 2) {
      throw new WrongUsageException(getUsage(sender));
    }
    String sub = args[0];
    if ("option".equals(sub)) {
      ServerConfig.loot.worldGenBooksFollowMode = Boolean.parseBoolean(args[1]);
      reply(sender, sub, "option " + ServerConfig.loot.worldGenBooksFollowMode);
      return;
    }
    if ("mode".equals(sub)) {
      ServerConfig.loot.enchantedBookLootMode = EnchantedBookLootMode.valueOf(args[1]);
      reply(sender, sub, "mode " + ServerConfig.loot.enchantedBookLootMode);
      return;
    }
    if (args.length < 4) {
      throw new WrongUsageException(getUsage(sender));
    }
    WorldServer world = server.getWorld(parseInt(args[1]));
    int chunkX = parseInt(args[2]);
    int chunkZ = parseInt(args[3]);
    switch (sub) {
      case "plan":
        if (args.length < 5) {
          throw new WrongUsageException(getUsage(sender));
        }
        GeneratedChestStandIns.plan(
            world,
            chunkX,
            chunkZ,
            GeneratedChestStandIns.Point.valueOf(args[4]),
            args.length > 5 && "mixed".equals(args[5]));
        reply(sender, sub, "planned");
        return;
      case "request":
        reply(sender, sub, request(world, chunkX, chunkZ));
        return;
      case "counts":
        reply(sender, sub, counts(world, chunkX, chunkZ));
        return;
      case "chests":
        reply(sender, sub, chests(world, chunkX, chunkZ));
        return;
      default:
        throw new WrongUsageException(getUsage(sender));
    }
  }

  /** Requests the chunk and its neighbours, and reports the chunk's state in the same command. */
  private static String request(WorldServer world, int chunkX, int chunkZ) {
    String threw;
    try {
      for (int dx = 0; dx <= 1; dx++) {
        for (int dz = 0; dz <= 1; dz++) {
          world.getChunkProvider().provideChunk(chunkX + dx, chunkZ + dz);
        }
      }
      threw = "none";
    } catch (RuntimeException e) {
      threw = e.getClass().getSimpleName();
    }
    return "threw=" + threw + " " + chunkState(world, chunkX, chunkZ);
  }

  private static String chunkState(WorldServer world, int chunkX, int chunkZ) {
    Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
    if (chunk == null) {
      return "loaded=false populated=false";
    }
    return "loaded=true populated=" + chunk.isTerrainPopulated();
  }

  private static String counts(WorldServer world, int chunkX, int chunkZ) {
    GeneratedChestStandIns.Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null) {
      return "counts none";
    }
    StringBuilder text = new StringBuilder("counts");
    for (GeneratedChestStandIns.Point point : GeneratedChestStandIns.Point.values()) {
      text.append(' ')
          .append(point.name().toLowerCase())
          .append('=')
          .append(plan.calls.getOrDefault(point, 0));
    }
    return text.toString();
  }

  /** Lists the filled chests of the chunk, with the stacks each slot holds. */
  private static String chests(WorldServer world, int chunkX, int chunkZ) {
    GeneratedChestStandIns.Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null) {
      return "chests none";
    }
    StringBuilder text = new StringBuilder("chests");
    for (Map.Entry<GeneratedChestStandIns.Point, BlockPos> entry : plan.chests.entrySet()) {
      text.append(' ').append(entry.getKey().name().toLowerCase()).append('=');
      text.append(describe(world.getTileEntity(entry.getValue())));
    }
    for (Map.Entry<GeneratedChestStandIns.Point, BlockPos> entry : plan.fullChests.entrySet()) {
      text.append(" full-").append(entry.getKey().name().toLowerCase()).append('=');
      text.append(describe(world.getTileEntity(entry.getValue())));
    }
    return text.toString();
  }

  private static String describe(TileEntity tile) {
    if (!(tile instanceof IInventory)) {
      return "none";
    }
    IInventory inventory = (IInventory) tile;
    StringBuilder text = new StringBuilder();
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (stack.isEmpty()) {
        continue;
      }
      if (text.length() > 0) {
        text.append(',');
      }
      text.append(slot).append(':').append(stack.getItem().getRegistryName().getPath());
      text.append(enchantments(stack));
    }
    return text.length() == 0 ? "none" : text.toString();
  }

  private static String enchantments(ItemStack stack) {
    StringBuilder text = new StringBuilder();
    if (stack.getItem() == ModItems.ANCIENT_BOOK) {
      Enchantment stored = EnchantmentUtil.getStoredEnchantment(stack);
      if (stored != null) {
        text.append('+').append(stored.getRegistryName());
      }
      return text.toString();
    }
    for (String id : EnchantmentUtil.enchantmentIds(stack).keySet()) {
      text.append('+').append(id);
    }
    return text.toString();
  }

  private static void reply(ICommandSender sender, String sub, String text) {
    String line = REPLY + sub + ": " + text;
    REPLIES.add(line);
    sender.sendMessage(new TextComponentString(line));
  }
}
