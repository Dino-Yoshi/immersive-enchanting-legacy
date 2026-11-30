package com.dinoyoshi.immersiveenchanting.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

/**
 * Development-only server command for the fishing and structure checks. Subcommands:
 *
 * <pre>
 * /ietestcatch fish &lt;count&gt;              reels in a bitten hook this many times, through the
 *     server's own hook retraction, and replies with the items each catch dropped
 * /ietestcatch frame &lt;x&gt; &lt;y&gt; &lt;z&gt;          an item frame holding a vanilla enchanted book
 * /ietestcatch frame read &lt;x&gt; &lt;y&gt; &lt;z&gt;     replies with the item in the frame there
 * /ietestcatch chest &lt;prefix&gt;             counts the loaded chests near the player whose table
 *     starts with the prefix
 * /ietestcatch chest &lt;prefix&gt; open          opens the first one in position order, which then
 *     no longer has a table and is not counted again
 * </pre>
 */
final class CatchCommand extends CommandBase {

  static final String CATCH_REPLY = "ietest catch: ";
  static final String FRAME_REPLY = "ietest frame: ";

  private static final String NAME = "ietestcatch";
  private static final int TICKS_CATCHABLE = 20;
  private static final String TICKS_CATCHABLE_NAME = "ticksCatchable";
  private static final String TICKS_CATCHABLE_SRG = "field_146045_ax";
  private static final int NATURAL_RANGE = 96;

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestcatch fish <count> | frame [read] <x> <y> <z> | chest <prefix> [open]";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 2 && "fish".equals(args[0])) {
      fish(server, sender, parseInt(args[1], 1));
    } else if (args.length == 4 && "frame".equals(args[0])) {
      placeFrame(server, sender, parseBlockPos(sender, args, 1, false));
    } else if (args.length == 5 && "frame".equals(args[0]) && "read".equals(args[1])) {
      readFrame(server, sender, parseBlockPos(sender, args, 2, false));
    } else if (args.length == 2 && "chest".equals(args[0])
        || args.length == 3 && "chest".equals(args[0]) && "open".equals(args[2])) {
      chest(server, sender, args);
    } else {
      throw new WrongUsageException(getUsage(sender));
    }
  }

  /**
   * Sets a bite on a new hook of the sender and reels it in through handleHookRetraction, so the
   * catch is the server's own, the table roll and all. The items it spawns are what it replies.
   */
  private static void fish(MinecraftServer server, ICommandSender sender, int count)
      throws CommandException {
    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
    WorldServer world = server.getWorld(0);
    List<ItemStack> caught = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      Set<EntityItem> before = new HashSet<>(world.getEntities(EntityItem.class, item -> true));
      EntityFishHook hook = new EntityFishHook(world, player);
      setTicksCatchable(hook);
      hook.handleHookRetraction();
      for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
        if (!before.contains(item)) {
          caught.add(item.getItem());
        }
      }
    }
    reply(sender, CATCH_REPLY + LootCommand.describe(caught));
  }

  private static void setTicksCatchable(EntityFishHook hook) {
    for (String name : Arrays.asList(TICKS_CATCHABLE_NAME, TICKS_CATCHABLE_SRG)) {
      try {
        Field field = EntityFishHook.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setInt(hook, TICKS_CATCHABLE);
        return;
      } catch (NoSuchFieldException e) {
        // The runtime names the field either way.
      } catch (IllegalAccessException e) {
        throw new IllegalStateException(e);
      }
    }
    throw new IllegalStateException("EntityFishHook has no ticksCatchable field");
  }

  /** Puts stone west of the position and an item frame facing east into the air there. */
  private static void placeFrame(MinecraftServer server, ICommandSender sender, BlockPos pos) {
    WorldServer world = server.getWorld(0);
    world.setBlockState(pos.west(), Blocks.STONE.getDefaultState());
    world.setBlockState(pos, Blocks.AIR.getDefaultState());
    EntityItemFrame frame = new EntityItemFrame(world, pos, EnumFacing.EAST);
    frame.setDisplayedItem(LootCommand.vanillaBook());
    world.spawnEntity(frame);
    reply(sender, FRAME_REPLY + nbt(frame.getDisplayedItem()));
  }

  private static void readFrame(MinecraftServer server, ICommandSender sender, BlockPos pos)
      throws CommandException {
    List<EntityItemFrame> frames =
        server.getWorld(0).getEntitiesWithinAABB(EntityItemFrame.class, new AxisAlignedBB(pos));
    if (frames.isEmpty()) {
      throw new CommandException("no item frame at " + pos);
    }
    reply(sender, FRAME_REPLY + nbt(frames.get(0).getDisplayedItem()));
  }

  /**
   * Counts the loaded chests near the player with the prefix, or opens the first one in position
   * order, as a player opening it does.
   */
  private static void chest(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
    List<TileEntityChest> chests = new ArrayList<>();
    for (TileEntity tile : server.getWorld(0).loadedTileEntityList) {
      if (tile instanceof TileEntityChest
          && player.getDistanceSq(tile.getPos()) <= NATURAL_RANGE * NATURAL_RANGE
          && LootCommand.lootTableName(tile).startsWith(args[1])) {
        chests.add((TileEntityChest) tile);
      }
    }
    chests.sort(Comparator.comparingLong(chest -> chest.getPos().toLong()));
    List<ItemStack> contents = new ArrayList<>();
    if (args.length == 3) {
      if (chests.isEmpty()) {
        throw new CommandException("no unopened chest with a table " + args[1]);
      }
      TileEntityChest chest = chests.get(0);
      player.displayGUIChest(chest);
      for (int slot = 0; slot < LootCommand.CHEST_SLOTS; slot++) {
        contents.add(chest.getStackInSlot(slot));
      }
      player.closeScreen();
    }
    String tail = contents.isEmpty() ? "" : " " + LootCommand.describe(contents);
    reply(sender, LootCommand.NATURAL_REPLY + "chests=" + chests.size() + tail);
  }

  private static String nbt(ItemStack stack) {
    return stack.writeToNBT(new NBTTagCompound()).toString();
  }

  private static void reply(ICommandSender sender, String text) {
    sender.sendMessage(new TextComponentString(text));
  }
}
