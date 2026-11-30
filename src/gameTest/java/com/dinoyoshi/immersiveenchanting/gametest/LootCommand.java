package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.loot.LootInjection;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;

/**
 * Development-only server command. It rolls a loot table with the world's own loot table manager,
 * or opens a chest, and replies with the stacks it produced. Each stack is one token: its item id,
 * then an equals sign and its enchantments joined by plus signs, each with its level after an at
 * sign when the stack is not an Ancient Book. Subcommands:
 *
 * <pre>
 * /ietestloot table &lt;table&gt; &lt;seed&gt;
 * /ietestloot sample &lt;table&gt; &lt;count&gt; &lt;seed&gt; [flat|themed]   the Ancient Book counts of
 *     many rolls, or of one injection layer alone
 * /ietestloot mode [&lt;REPLACE|REMOVE|KEEP&gt;]   replies with the current mode when no mode is given
 * /ietestloot chest &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;table&gt; &lt;seed&gt;   a new chest rolled from a table
 * /ietestloot chest &lt;x&gt; &lt;y&gt; &lt;z&gt; prefilled        a new chest holding books
 * /ietestloot chest &lt;x&gt; &lt;y&gt; &lt;z&gt; reopen           the chest there, opened again
 * /ietestloot structure &lt;name&gt;                  replies with the x and z of the nearest structure
 * /ietestloot natural &lt;prefix&gt; &lt;min&gt;            opens the loaded chests the world generated
 *     with a table starting with the prefix, near the player, once there are at least min; before
 *     that it only counts them
 * </pre>
 */
final class LootCommand extends CommandBase {

  static final String LOOT_REPLY = "ietest loot: ";
  static final String MODE_REPLY = "ietest loot mode: ";
  static final String CHEST_REPLY = "ietest chest: ";
  static final String SAMPLE_REPLY = "ietest sample: ";
  static final String STRUCTURE_REPLY = "ietest structure: ";
  static final String NATURAL_REPLY = "ietest natural: ";

  private static final String NAME = "ietestloot";
  private static final int CHEST_SLOTS = 27;
  private static final int NATURAL_RANGE = 96;

  /** The seed of the i-th roll in a sample. Consecutive seeds correlate, so they are spread out. */
  static long sampleSeed(long base, int index) {
    long z = base + (long) index * 0x9E3779B97F4A7C15L;
    z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
    z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
    return z ^ (z >>> 31);
  }

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestloot table <table> <seed> | sample <table> <count> <seed> [flat|themed]"
        + " | mode [<REPLACE|REMOVE|KEEP>]"
        + " | chest <x> <y> <z> <table> <seed> | chest <x> <y> <z> prefilled|reopen"
        + " | structure <name> | natural <prefix> <min>";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 3 && "table".equals(args[0])) {
      WorldServer world = server.getWorld(0);
      LootTable table =
          world.getLootTableManager().getLootTableFromLocation(new ResourceLocation(args[1]));
      List<ItemStack> loot =
          table.generateLootForPools(
              new Random(parseLong(args[2])), new LootContext.Builder(world).build());
      reply(sender, LOOT_REPLY + describe(loot));
    } else if ((args.length == 4 || args.length == 5) && "sample".equals(args[0])) {
      sample(server, sender, args);
    } else if (args.length == 1 && "mode".equals(args[0])) {
      reply(sender, MODE_REPLY + ServerConfig.loot.enchantedBookLootMode);
    } else if (args.length == 2 && "mode".equals(args[0])) {
      ServerConfig.loot.enchantedBookLootMode = parseMode(args[1]);
      reply(sender, MODE_REPLY + ServerConfig.loot.enchantedBookLootMode);
    } else if (args.length >= 5 && "chest".equals(args[0])) {
      chest(server, sender, args);
    } else if (args.length == 2 && "structure".equals(args[0])) {
      structure(server, sender, args[1]);
    } else if (args.length == 3 && "natural".equals(args[0])) {
      natural(server, sender, args[1], parseInt(args[2]));
    } else {
      throw new WrongUsageException(getUsage(sender));
    }
  }

  /**
   * Rolls the table many times, each with its own spread seed, and replies with how many Ancient
   * Books each roll gave (as a histogram) and which enchantments those books store. The table is
   * rolled with the world's loot table manager, unless one injection layer is named: then only that
   * layer rolls, and the table's own loot is left out.
   */
  private static void sample(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    WorldServer world = server.getWorld(0);
    LootTable table =
        world.getLootTableManager().getLootTableFromLocation(new ResourceLocation(args[1]));
    int count = parseInt(args[2], 1);
    long seed = parseLong(args[3]);
    LootContext context = new LootContext.Builder(world).build();
    Map<Integer, Integer> rollsByBooks = new TreeMap<>();
    Map<String, Integer> enchantments = new TreeMap<>();
    for (int i = 0; i < count; i++) {
      Random rand = new Random(sampleSeed(seed, i));
      List<ItemStack> loot =
          args.length == 5
              ? LootInjection.sample(args[1], layer(args[4]), rand)
              : table.generateLootForPools(rand, context);
      int books = 0;
      for (ItemStack stack : loot) {
        if (stack.getItem() != ModItems.ANCIENT_BOOK) {
          continue;
        }
        books += stack.getCount();
        Enchantment stored = EnchantmentUtil.getStoredEnchantment(stack);
        if (stored != null) {
          enchantments.merge(stored.getRegistryName().toString(), stack.getCount(), Integer::sum);
        }
      }
      rollsByBooks.merge(books, 1, Integer::sum);
    }
    List<String> tokens = new ArrayList<>();
    tokens.add("generations=" + count);
    List<String> histogram = new ArrayList<>();
    for (Map.Entry<Integer, Integer> entry : rollsByBooks.entrySet()) {
      histogram.add(entry.getKey() + ":" + entry.getValue());
    }
    tokens.add("ancient=" + String.join(",", histogram));
    for (Map.Entry<String, Integer> entry : enchantments.entrySet()) {
      tokens.add(entry.getKey() + "=" + entry.getValue());
    }
    reply(sender, SAMPLE_REPLY + String.join(" ", tokens));
  }

  private static LootInjection.Layer layer(String name) throws WrongUsageException {
    if ("flat".equals(name)) {
      return LootInjection.Layer.FLAT;
    } else if ("themed".equals(name)) {
      return LootInjection.Layer.THEMED;
    }
    throw new WrongUsageException("/ietestloot sample <table> <count> <seed> [flat|themed]");
  }

  private static ServerConfig.EnchantedBookLootMode parseMode(String name)
      throws WrongUsageException {
    for (ServerConfig.EnchantedBookLootMode mode : ServerConfig.EnchantedBookLootMode.values()) {
      if (mode.name().equals(name)) {
        return mode;
      }
    }
    throw new WrongUsageException("/ietestloot mode <REPLACE|REMOVE|KEEP>");
  }

  private static void chest(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    BlockPos pos = parseBlockPos(sender, args, 1, false);
    String source = args[4];
    WorldServer world = server.getWorld(0);
    if (!"reopen".equals(source)) {
      world.setBlockToAir(pos);
      world.setBlockState(pos, Blocks.CHEST.getDefaultState());
    }
    TileEntity tile = world.getTileEntity(pos);
    if (!(tile instanceof TileEntityChest)) {
      throw new CommandException("no chest at " + pos);
    }
    TileEntityChest chest = (TileEntityChest) tile;
    if ("prefilled".equals(source)) {
      chest.setInventorySlotContents(0, vanillaBook());
      chest.setInventorySlotContents(1, ancientBook(Enchantments.SHARPNESS));
    } else if (!"reopen".equals(source)) {
      if (args.length != 6) {
        throw new WrongUsageException("/ietestloot chest <x> <y> <z> <table> <seed>");
      }
      chest.setLootTable(new ResourceLocation(source), parseLong(args[5]));
    }

    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
    player.displayGUIChest(chest);
    List<ItemStack> contents = new ArrayList<>();
    for (int slot = 0; slot < CHEST_SLOTS; slot++) {
      contents.add(chest.getStackInSlot(slot));
    }
    player.closeScreen();
    reply(sender, CHEST_REPLY + describe(contents));
  }

  /** Replies with the position of the structure of the name nearest to the player. */
  private static void structure(MinecraftServer server, ICommandSender sender, String name)
      throws CommandException {
    BlockPos found =
        server
            .getWorld(0)
            .findNearestStructure(name, getCommandSenderAsPlayer(sender).getPosition(), true);
    if (found == null) {
      throw new CommandException("no " + name + " structure in the world");
    }
    reply(sender, STRUCTURE_REPLY + found.getX() + " " + found.getZ());
  }

  /**
   * Opens each loaded chest near the player whose table starts with the prefix, as a player opening
   * it does, once there are at least min of them. A chest the world generated keeps its table until
   * it is first opened, so a count below min leaves them all for a later call.
   */
  private static void natural(MinecraftServer server, ICommandSender sender, String prefix, int min)
      throws CommandException {
    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
    List<TileEntityChest> chests = new ArrayList<>();
    for (TileEntity tile : server.getWorld(0).loadedTileEntityList) {
      if (tile instanceof TileEntityChest
          && player.getDistanceSq(tile.getPos()) <= NATURAL_RANGE * NATURAL_RANGE
          && lootTableName(tile).startsWith(prefix)) {
        chests.add((TileEntityChest) tile);
      }
    }
    List<ItemStack> contents = new ArrayList<>();
    if (chests.size() >= min) {
      for (TileEntityChest chest : chests) {
        player.displayGUIChest(chest);
        for (int slot = 0; slot < CHEST_SLOTS; slot++) {
          contents.add(chest.getStackInSlot(slot));
        }
        player.closeScreen();
      }
    }
    String body = describe(contents);
    reply(
        sender,
        NATURAL_REPLY + "chests=" + chests.size() + ("none".equals(body) ? "" : " " + body));
  }

  private static String lootTableName(TileEntity tile) {
    NBTTagCompound nbt = tile.writeToNBT(new NBTTagCompound());
    return nbt.hasKey("LootTable", 8) ? nbt.getString("LootTable") : "";
  }

  private static ItemStack vanillaBook() {
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    enchantments.put(Enchantments.SHARPNESS, 2);
    enchantments.put(Enchantments.LOOTING, 1);
    ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
    EnchantmentUtil.setEnchantments(book, enchantments);
    return book;
  }

  private static ItemStack ancientBook(Enchantment enchantment) {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    return book;
  }

  private static String describe(List<ItemStack> stacks) {
    List<String> tokens = new ArrayList<>();
    for (ItemStack stack : stacks) {
      if (stack.isEmpty()) {
        continue;
      }
      for (int i = 0; i < stack.getCount(); i++) {
        tokens.add(token(stack));
      }
    }
    return tokens.isEmpty() ? "none" : String.join(" ", tokens);
  }

  private static String token(ItemStack stack) {
    String id = stack.getItem().getRegistryName().toString();
    List<String> enchantments = new ArrayList<>();
    if (stack.getItem() == ModItems.ANCIENT_BOOK) {
      Enchantment stored = EnchantmentUtil.getStoredEnchantment(stack);
      if (stored != null) {
        enchantments.add(stored.getRegistryName().toString());
      }
    } else {
      for (Map.Entry<Enchantment, Integer> entry :
          EnchantmentUtil.getEnchantments(stack).entrySet()) {
        enchantments.add(entry.getKey().getRegistryName() + "@" + entry.getValue());
      }
    }
    return enchantments.isEmpty() ? id : id + "=" + String.join("+", enchantments);
  }

  private static void reply(ICommandSender sender, String text) {
    sender.sendMessage(new TextComponentString(text));
  }
}
