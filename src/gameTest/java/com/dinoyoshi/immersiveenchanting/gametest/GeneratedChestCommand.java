package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig.EnchantedBookLootMode;
import com.dinoyoshi.immersiveenchanting.gametest.GeneratedChestStandIns.Action;
import com.dinoyoshi.immersiveenchanting.gametest.GeneratedChestStandIns.Plan;
import com.dinoyoshi.immersiveenchanting.gametest.GeneratedChestStandIns.Point;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;

/**
 * Drives the generated-chest scenarios from the op player's chat: plans chunks, requests them,
 * places and reads chests and drops, reads what the stand-ins saw and what the chests hold, and
 * sets the option and the mode.
 */
final class GeneratedChestCommand extends CommandBase {

  static final String REPLY = "ietest gen ";

  /** Every reply line, including replies from the integrated server. */
  static final List<String> REPLIES = new CopyOnWriteArrayList<>();

  private static volatile String failureExpected = "none";
  private static volatile TileEntityChest failureDetached;

  private static final int CHEST_Y = GeneratedChestStandIns.CHEST_Y;

  @Override
  public String getName() {
    return "ietestgen";
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestgen <option|mode|failurehook|failureguard|failureexpected|failuredetached|plan|"
        + "provide|unload|request|place|at|exact|items|exactitems|counts|chests|loot|open|openresult|"
        + "openplayer|retable|rolls|rolltrace|thread|baseline|hopper|hopperitems|insertbook|drops>"
        + " ...";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    String sub = args[0];
    if ("rolltrace".equals(sub)) {
      requireArgs(sender, args, 1);
      reply(sender, sub, LootRig.deferredTrace());
      return;
    }
    if ("failureexpected".equals(sub)) {
      requireArgs(sender, args, 1);
      reply(sender, sub, failureExpected);
      return;
    }
    if ("failuredetached".equals(sub)) {
      reply(sender, sub, describeExact(failureDetached));
      return;
    }
    if ("failurehook".equals(sub)) {
      requireArgs(sender, args, 5);
      WorldServer world = server.getWorld(parseInt(args[2]));
      int chunkX = parseInt(args[3]);
      int chunkZ = parseInt(args[4]);
      TileEntity tile =
          world.getTileEntity(
              new BlockPos(chunkX * 16 + Point.LOW.offset, CHEST_Y, chunkZ * 16 + 2));
      if (!(tile instanceof TileEntityChest) || tile.getClass() != TileEntityChest.class) {
        throw new CommandException("the failure fixture is not an ordinary chest");
      }
      TileEntityChest chest = (TileEntityChest) tile;
      String action = args[1];
      failureExpected = "none";
      LootRig.armDeferredHook(
          () -> {
            switch (action) {
              case "throw":
                throw new IllegalStateException("deferred test roll failure");
              case "mutate":
                ItemStack changedBook = LootCommand.vanillaBook();
                chest.setInventorySlotContents(0, changedBook);
                failureExpected = changedBook.serializeNBT().toString();
                break;
              case "replace":
                failureDetached = chest;
                world.removeTileEntity(chest.getPos());
                world.setBlockToAir(chest.getPos());
                world.setBlockState(chest.getPos(), Blocks.CHEST.getDefaultState(), 2);
                break;
              case "reenter":
                LootTable table =
                    world
                        .getLootTableManager()
                        .getLootTableFromLocation(new ResourceLocation(LootRig.DEFERRED));
                LootContext context = new LootContext.Builder(world).build();
                table.fillInventory(chest, new Random(20261130L), context);
                break;
              default:
                throw new IllegalArgumentException("unknown deferred hook " + action);
            }
          });
      reply(sender, sub, "armed=" + action);
      return;
    }
    if ("failureguard".equals(sub)) {
      requireArgs(sender, args, 5);
      WorldServer world = server.getWorld(parseInt(args[2]));
      WorldServer contextWorld = "wrong-world".equals(args[1]) ? server.getWorld(-1) : world;
      int chunkX = parseInt(args[3]);
      int chunkZ = parseInt(args[4]);
      TileEntity tile =
          world.getTileEntity(
              new BlockPos(chunkX * 16 + Point.LOW.offset, CHEST_Y, chunkZ * 16 + 2));
      if (tile == null || tile.getClass() != TileEntityChest.class || contextWorld == null) {
        throw new CommandException("the failure guard fixture is unavailable");
      }
      TileEntityChest chest = (TileEntityChest) tile;
      ResourceLocation id = chest.getLootTable();
      if (id == null) {
        throw new CommandException("the failure guard fixture has no pending table");
      }
      LootTable table = world.getLootTableManager().getLootTableFromLocation(id);
      if ("wrong-world".equals(args[1]) || "off-thread".equals(args[1])) {
        chest.setLootTable(null, 0L);
      } else if (!"unrolled".equals(args[1])) {
        throw new WrongUsageException(getUsage(sender));
      }
      LootContext context = new LootContext.Builder(contextWorld).build();
      AtomicReference<Throwable> thrown = new AtomicReference<>();
      Runnable fill =
          () -> {
            try {
              table.fillInventory(chest, new Random(20261130L), context);
            } catch (Throwable error) {
              thrown.set(error);
            }
          };
      if ("off-thread".equals(args[1])) {
        Thread thread = new Thread(fill, "deferred-fill-off-thread-test");
        thread.setDaemon(true);
        thread.start();
        try {
          thread.join(5000L);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new CommandException("the deferred fill thread was interrupted");
        }
        if (thread.isAlive()) {
          throw new CommandException("the deferred fill thread did not finish");
        }
      } else {
        fill.run();
      }
      chest.setLootTable(null, 0L);
      reply(
          sender,
          sub,
          "guard="
              + args[1]
              + " threw="
              + (thrown.get() == null ? "none" : thrown.get().getClass().getSimpleName()));
      return;
    }
    requireArgs(sender, args, 2);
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
    if ("rolls".equals(sub)) {
      if ("reset".equals(args[1])) {
        LootRig.resetDungeonRolls();
      }
      reply(
          sender,
          sub,
          "dungeon=" + LootRig.dungeonRolls() + " deferred=" + LootRig.deferredRolls());
      return;
    }
    WorldServer world = server.getWorld(parseInt(args[1]));
    if ("place".equals(sub)) {
      requireArgs(sender, args, 5);
      reply(sender, sub, place(sender, world, parseInt(args[2]), parseInt(args[3]), args[4]));
      return;
    }
    if ("at".equals(sub)) {
      requireArgs(sender, args, 4);
      reply(
          sender,
          sub,
          describe(
              world.getTileEntity(new BlockPos(parseInt(args[2]), CHEST_Y, parseInt(args[3])))));
      return;
    }
    if ("exact".equals(sub)) {
      requireArgs(sender, args, 4);
      reply(
          sender,
          sub,
          describeExact(
              world.getTileEntity(new BlockPos(parseInt(args[2]), CHEST_Y, parseInt(args[3])))));
      return;
    }
    requireArgs(sender, args, 4);
    int chunkX = parseInt(args[2]);
    int chunkZ = parseInt(args[3]);
    switch (sub) {
      case "plan":
        requireArgs(sender, args, 5);
        planFrom(world, chunkX, chunkZ, args);
        reply(sender, sub, "planned");
        return;
      case "provide":
        reply(sender, sub, provide(world, chunkX, chunkZ));
        return;
      case "unload":
        reply(sender, sub, unload(world, chunkX, chunkZ));
        return;
      case "request":
        reply(sender, sub, request(world, chunkX, chunkZ, args, true));
        return;
      case "requestkeep":
        reply(sender, sub, request(world, chunkX, chunkZ, args, false));
        return;
      case "comparator":
        reply(sender, sub, comparator(world, chunkX, chunkZ));
        return;
      case "counts":
        reply(sender, sub, counts(world, chunkX, chunkZ));
        return;
      case "chests":
        reply(sender, sub, chests(world, chunkX, chunkZ));
        return;
      case "items":
        reply(sender, sub, items(sender, world, chunkX, chunkZ));
        return;
      case "exactitems":
        reply(sender, sub, exactItems(sender, world, chunkX, chunkZ));
        return;
      case "loot":
        reply(sender, sub, loot(world, chunkX, chunkZ));
        return;
      case "open":
        reply(sender, sub, open(world, chunkX, chunkZ));
        return;
      case "openresult":
        reply(sender, sub, openResult(world, chunkX, chunkZ));
        return;
      case "openplayer":
        reply(sender, sub, openPlayer(sender, world, chunkX, chunkZ));
        return;
      case "retable":
        requireArgs(sender, args, 5);
        reply(sender, sub, retable(world, chunkX, chunkZ, args[4]));
        return;
      case "thread":
        reply(sender, sub, threadSnapshot(world, chunkX, chunkZ));
        return;
      case "baseline":
        reply(sender, sub, baselineSnapshot(world, chunkX, chunkZ));
        return;
      case "hopper":
        reply(sender, sub, hopper(world, chunkX, chunkZ));
        return;
      case "hopperitems":
        reply(sender, sub, hopperItems(world, chunkX, chunkZ));
        return;
      case "drops":
        reply(sender, sub, drops(world, chunkX, chunkZ));
        return;
      case "insertbook":
        reply(sender, sub, insertBook(sender, world, chunkX, chunkZ));
        return;
      default:
        throw new WrongUsageException(getUsage(sender));
    }
  }

  private void requireArgs(ICommandSender sender, String[] args, int count)
      throws WrongUsageException {
    if (args.length < count) {
      throw new WrongUsageException(getUsage(sender));
    }
  }

  /** plan dim chunkX chunkZ POINT [ACTION [targetX targetZ]]: the action defaults to BOOKS. */
  private static void planFrom(WorldServer world, int chunkX, int chunkZ, String[] args)
      throws CommandException {
    boolean mixed = args.length > 5 && "mixed".equals(args[5]);
    Action action = args.length > 5 && !mixed ? Action.valueOf(args[5]) : Action.BOOKS;
    int targetX = args.length > 7 ? parseInt(args[6]) : chunkX;
    int targetZ = args.length > 7 ? parseInt(args[7]) : chunkZ;
    if (mixed) {
      GeneratedChestStandIns.plan(world, chunkX, chunkZ, Point.valueOf(args[4]), true);
    } else {
      GeneratedChestStandIns.plan(
          world, chunkX, chunkZ, Point.valueOf(args[4]), action, targetX, targetZ);
    }
  }

  /** Places one of the player's containers or drops at a block position, in a loaded chunk. */
  private static String place(ICommandSender sender, WorldServer world, int x, int z, String kind)
      throws CommandException {
    loaded(world, x >> 4, z >> 4);
    BlockPos pos = new BlockPos(x, CHEST_Y, z);
    switch (kind) {
      case "CHEST":
        GeneratedChestStandIns.placeBookChest(world, pos);
        return "placed chest";
      case "DROP":
        world.spawnEntity(
            new EntityItem(world, x + 0.5, CHEST_Y + 1, z + 0.5, LootCommand.vanillaBook()));
        return "placed drop";
      case "FRAME":
        world.setBlockState(pos.south(), Blocks.STONE.getDefaultState());
        EntityItemFrame frame = new EntityItemFrame(world, pos, EnumFacing.NORTH);
        frame.setDisplayedItem(LootCommand.vanillaBook());
        world.spawnEntity(frame);
        return "placed frame";
      case "INVENTORY":
        getCommandSenderAsPlayer(sender)
            .inventory
            .addItemStackToInventory(LootCommand.vanillaBook());
        return "placed inventory";
      default:
        throw new CommandException("no kind " + kind);
    }
  }

  /** Requests the chunk and its neighbours, and reports the chunk's state in the same command. */
  private static String request(
      WorldServer world, int chunkX, int chunkZ, String[] args, boolean removeComparator)
      throws CommandException {
    String threw;
    try {
      GeneratedChestStandIns.requestChunks(world, chunkX, chunkZ);
      GeneratedChestStandIns.late(world, chunkX, chunkZ);
      threw = "none";
    } catch (RuntimeException e) {
      threw = e.getClass().getSimpleName();
    }
    String text = "threw=" + threw + " " + chunkState(world, chunkX, chunkZ);
    String deferred =
        GeneratedChestStandIns.observeDeferredReturn(world, chunkX, chunkZ, removeComparator);
    if (!deferred.isEmpty()) {
      text += " " + deferred;
    }
    if (args.length > 5) {
      BlockPos pos = new BlockPos(parseInt(args[4]), CHEST_Y, parseInt(args[5]));
      loaded(world, pos.getX() >> 4, pos.getZ() >> 4);
      GeneratedChestStandIns.placeBookChest(world, pos);
      text += " placed";
    }
    return text;
  }

  private static String comparator(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null) {
      return "no plan";
    }
    BlockPos pos = plan.chests.get(plan.fill).east();
    BlockPos chestPos = pos.west();
    boolean blockedBefore =
        ((BlockChest) Blocks.CHEST).getLockableContainer(world, chestPos) == null;
    world.updateComparatorOutputLevel(chestPos, Blocks.CHEST);
    return "aboveBefore="
        + plan.chestAboveBefore
        + " blockedAtPlacement="
        + plan.chestBlockedBefore
        + " blockedNow="
        + blockedBefore
        + " table="
        + (LootCommand.lootTableName(world.getTileEntity(chestPos)).isEmpty()
            ? "none"
            : LootCommand.lootTableName(world.getTileEntity(chestPos)));
  }

  private static String provide(WorldServer world, int chunkX, int chunkZ) {
    world.getChunkProvider().provideChunk(chunkX, chunkZ);
    return chunkState(world, chunkX, chunkZ);
  }

  private static String retable(WorldServer world, int chunkX, int chunkZ, String table) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null) {
      return "no plan";
    }
    TileEntity tile = world.getTileEntity(plan.chests.get(plan.fill));
    if (!(tile instanceof TileEntityChest)) {
      return "no chest";
    }
    ((TileEntityChest) tile).setLootTable(new ResourceLocation(table), 20261214L);
    return "retabled=" + table;
  }

  /** Saves and unloads a loaded chunk, so the next load reads it from disk. */
  private static String unload(WorldServer world, int chunkX, int chunkZ) throws CommandException {
    world.getChunkProvider().queueUnload(loaded(world, chunkX, chunkZ));
    world.getChunkProvider().tick();
    return chunkState(world, chunkX, chunkZ);
  }

  private static Chunk loaded(WorldServer world, int chunkX, int chunkZ) throws CommandException {
    Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
    if (chunk == null) {
      throw new CommandException("the chunk is not loaded");
    }
    return chunk;
  }

  private static String chunkState(WorldServer world, int chunkX, int chunkZ) {
    Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
    if (chunk == null) {
      return "loaded=false populated=false";
    }
    return "loaded=true populated=" + chunk.isTerrainPopulated();
  }

  private static String counts(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null) {
      return "counts none";
    }
    StringBuilder text = new StringBuilder("counts");
    for (Point point : Point.values()) {
      text.append(' ')
          .append(point.name().toLowerCase())
          .append('=')
          .append(plan.calls.getOrDefault(point, 0));
    }
    text.append(" nested=").append(plan.nestedFailure);
    if (plan.nestedLateBookSlot >= 0) {
      text.append(" nestedLoadedInOuterScope=").append(plan.nestedLoadedInOuterScope);
      text.append(" lateBookSlot=").append(plan.nestedLateBookSlot);
    }
    return text.toString();
  }

  private static String threadSnapshot(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    return plan == null ? "none" : plan.offThreadSnapshot;
  }

  private static String baselineSnapshot(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    return plan == null ? "none" : plan.baselineSnapshot;
  }

  /** Lists the filled chests of the chunk, with the stacks each slot holds. */
  private static String chests(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null) {
      return "chests none";
    }
    StringBuilder text = new StringBuilder("chests");
    for (Map.Entry<Point, BlockPos> entry : plan.chests.entrySet()) {
      text.append(' ').append(entry.getKey().name().toLowerCase()).append('=');
      text.append(describe(world.getTileEntity(entry.getValue())));
    }
    for (Map.Entry<GeneratedChestStandIns.Point, BlockPos> entry : plan.fullChests.entrySet()) {
      text.append(" full-").append(entry.getKey().name().toLowerCase()).append('=');
      text.append(describe(world.getTileEntity(entry.getValue())));
    }
    return text.toString();
  }

  /** The drops, frames and the op player's inventory that are in the chunk, or held by the op. */
  private static String items(ICommandSender sender, WorldServer world, int chunkX, int chunkZ)
      throws CommandException {
    AxisAlignedBB box =
        new AxisAlignedBB(chunkX * 16, 0, chunkZ * 16, chunkX * 16 + 16, 256, chunkZ * 16 + 16);
    List<String> drops = new ArrayList<>();
    for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, box)) {
      drops.add(describeStack(drop.getItem()));
    }
    List<String> frames = new ArrayList<>();
    for (EntityItemFrame frame : world.getEntitiesWithinAABB(EntityItemFrame.class, box)) {
      frames.add(describeStack(frame.getDisplayedItem()));
    }
    List<String> inventory = new ArrayList<>();
    for (ItemStack stack : getCommandSenderAsPlayer(sender).inventory.mainInventory) {
      if (!stack.isEmpty()) {
        inventory.add(describeStack(stack));
      }
    }
    return "drop=" + joined(drops) + " frame=" + joined(frames) + " inv=" + joined(inventory);
  }

  /** Complete serialized stacks for protected items, including item id, count, damage and NBT. */
  private static String exactItems(ICommandSender sender, WorldServer world, int chunkX, int chunkZ)
      throws CommandException {
    AxisAlignedBB box =
        new AxisAlignedBB(chunkX * 16, 0, chunkZ * 16, chunkX * 16 + 16, 256, chunkZ * 16 + 16);
    List<String> drops = new ArrayList<>();
    for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, box)) {
      drops.add(drop.getItem().serializeNBT().toString());
    }
    List<String> frames = new ArrayList<>();
    for (EntityItemFrame frame : world.getEntitiesWithinAABB(EntityItemFrame.class, box)) {
      frames.add(frame.getDisplayedItem().serializeNBT().toString());
    }
    List<String> inventory = new ArrayList<>();
    for (ItemStack stack : getCommandSenderAsPlayer(sender).inventory.mainInventory) {
      if (!stack.isEmpty()) {
        inventory.add(stack.serializeNBT().toString());
      }
    }
    return "drop=" + joined(drops) + " frame=" + joined(frames) + " inv=" + joined(inventory);
  }

  /** The table the chest at the LOW point was given, or none. Reads no slot. */
  private static String loot(WorldServer world, int chunkX, int chunkZ) {
    TileEntity tile = lowChest(world, chunkX, chunkZ);
    if (tile == null) {
      return "none";
    }
    String table = LootCommand.lootTableName(tile);
    return table.isEmpty() ? "none" : table;
  }

  /** Opens the chest at the LOW point as a player would, then lists its contents. */
  private static String open(WorldServer world, int chunkX, int chunkZ) {
    TileEntity tile = lowChest(world, chunkX, chunkZ);
    if (!(tile instanceof TileEntityChest)) {
      return "none";
    }
    ((TileEntityChest) tile).fillWithLoot(null);
    return describe(tile);
  }

  private static String openResult(WorldServer world, int chunkX, int chunkZ) {
    TileEntity tile = lowChest(world, chunkX, chunkZ);
    if (!(tile instanceof TileEntityChest)) {
      return "none";
    }
    try {
      ((TileEntityChest) tile).fillWithLoot(null);
      return "threw=none " + describe(tile);
    } catch (RuntimeException e) {
      return "threw=" + e.getClass().getSimpleName() + " " + describe(tile);
    }
  }

  private static String openPlayer(ICommandSender sender, WorldServer world, int chunkX, int chunkZ)
      throws CommandException {
    TileEntity tile = lowChest(world, chunkX, chunkZ);
    if (!(tile instanceof TileEntityChest)) {
      return "none";
    }
    EntityPlayer player = getCommandSenderAsPlayer(sender);
    IAttributeInstance luck = player.getEntityAttribute(SharedMonsterAttributes.LUCK);
    double baseLuck = luck.getBaseValue();
    float before = player.getLuck();
    luck.setBaseValue(4.0D);
    try {
      ((TileEntityChest) tile).createContainer(player.inventory, player);
    } finally {
      luck.setBaseValue(baseLuck);
    }
    return describe(tile) + " luck=" + before + "/" + player.getLuck();
  }

  /** Places an empty real hopper below the generated chest. */
  private static String hopper(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null || !plan.chests.containsKey(Point.LOW)) {
      return "none";
    }
    BlockPos chest = plan.chests.get(Point.LOW);
    BlockPos hopper = chest.down();
    world.setBlockToAir(hopper);
    IBlockState state =
        Blocks.HOPPER.getDefaultState().withProperty(BlockHopper.FACING, EnumFacing.DOWN);
    world.setBlockState(hopper, state, 3);
    TileEntity tile = world.getTileEntity(hopper);
    return tile instanceof TileEntityHopper ? "placed" : "missing";
  }

  private static String hopperItems(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null || !plan.chests.containsKey(Point.LOW)) {
      return "none";
    }
    TileEntity tile = world.getTileEntity(plan.chests.get(Point.LOW).down());
    return tile instanceof IInventory ? describeExact(tile) : "none";
  }

  /** Inserts a test book through the player's vanilla chest container. */
  private static String insertBook(ICommandSender sender, WorldServer world, int chunkX, int chunkZ)
      throws CommandException {
    TileEntity tile = lowChest(world, chunkX, chunkZ);
    if (!(tile instanceof TileEntityChest)) {
      return "none";
    }
    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
    double x = player.posX;
    double y = player.posY;
    double z = player.posZ;
    player.closeScreen();
    player.setPosition(
        tile.getPos().getX() + 0.5D, tile.getPos().getY() + 0.5D, tile.getPos().getZ() + 0.5D);
    player.displayGUIChest((TileEntityChest) tile);
    ItemStack inserted = LootCommand.vanillaBook();
    ItemStack moved;
    try {
      int inventorySlot = -1;
      for (int slot = 9; slot < 36; slot++) {
        if (player.inventory.getStackInSlot(slot).isEmpty()) {
          inventorySlot = slot;
          break;
        }
      }
      if (inventorySlot < 0) {
        throw new CommandException("the test player has no empty main-inventory slot");
      }
      player.inventory.setInventorySlotContents(inventorySlot, inserted.copy());
      Container container = player.openContainer;
      if (!(container instanceof ContainerChest)) {
        throw new CommandException("the player did not open a vanilla chest container");
      }
      moved = container.transferStackInSlot(player, 27 + inventorySlot - 9);
    } finally {
      player.closeScreen();
      player.connection.setPlayerLocation(x, y, z, player.rotationYaw, player.rotationPitch);
    }
    if (moved.isEmpty() || !ItemStack.areItemStacksEqual(inserted, moved)) {
      throw new CommandException("the vanilla chest container did not accept the player book");
    }
    return inserted.serializeNBT().toString();
  }

  /** Full serialized drop stacks for the generated chest's chunk. */
  private static String drops(WorldServer world, int chunkX, int chunkZ) {
    AxisAlignedBB bounds =
        new AxisAlignedBB(chunkX * 16, 0, chunkZ * 16, chunkX * 16 + 16, 256, chunkZ * 16 + 16);
    List<String> drops = new ArrayList<>();
    for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, bounds)) {
      if (!drop.getItem().isEmpty()) {
        drops.add(drop.getItem().serializeNBT().toString());
      }
    }
    Collections.sort(drops);
    return joined(drops);
  }

  private static TileEntity lowChest(WorldServer world, int chunkX, int chunkZ) {
    Plan plan = GeneratedChestStandIns.plan(world, chunkX, chunkZ);
    if (plan == null || !plan.chests.containsKey(Point.LOW)) {
      return null;
    }
    return world.getTileEntity(plan.chests.get(Point.LOW));
  }

  private static String joined(List<String> stacks) {
    return stacks.isEmpty() ? "none" : String.join(";", stacks);
  }

  private static String describe(TileEntity tile) {
    if (!(tile instanceof IInventory)) {
      return "none";
    }
    IInventory inventory = (IInventory) tile;
    List<String> slots = new ArrayList<>();
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (!stack.isEmpty()) {
        slots.add(slot + ":" + describeStack(stack));
      }
    }
    return slots.isEmpty() ? "none" : String.join(",", slots);
  }

  private static String describeExact(TileEntity tile) {
    if (!(tile instanceof IInventory)) {
      return "none";
    }
    IInventory inventory = (IInventory) tile;
    List<String> slots = new ArrayList<>();
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (!stack.isEmpty()) {
        slots.add(slot + ":" + stack.serializeNBT());
      }
    }
    return joined(slots);
  }

  /** The item id, then each enchantment with a plus sign before it. */
  private static String describeStack(ItemStack stack) {
    StringBuilder text = new StringBuilder(stack.getItem().getRegistryName().getPath());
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
