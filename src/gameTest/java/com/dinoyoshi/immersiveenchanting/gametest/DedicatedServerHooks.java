package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.util.EnchantingTableContainer;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.UserListOpsEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

/**
 * Development-only server side. Adds commands that change a table the way another player would, and
 * that give or take away the op player's op level, so a scenario can check a non-op.
 */
@Mod(
    modid = "immersiveenchantinggameserver",
    name = "Immersive Enchanting Server Tests",
    version = "1.0",
    acceptableRemoteVersions = "*")
public final class DedicatedServerHooks {

  @Mod.EventHandler
  public void preInit(FMLPreInitializationEvent event) {
    MinecraftForge.EVENT_BUS.register(new LootRig());
    if (Boolean.getBoolean(GeneratedChestStandIns.PROPERTY)) {
      GeneratedChestStandIns.register();
    }
  }

  @Mod.EventHandler
  public void serverStarting(FMLServerStartingEvent event) {
    event.registerServerCommand(new TablePutCommand());
    event.registerServerCommand(new OpToggleCommand());
    event.registerServerCommand(new LootCommand());
    event.registerServerCommand(new CatchCommand());
    event.registerServerCommand(new TradeCommand());
    event.registerServerCommand(new LibraryTestCommand());
    event.registerServerCommand(new GeneratedChestCommand());
    event.registerServerCommand(new MobDropCommand());
    event.registerServerCommand(new SpawnedDropCommand());
  }

  /**
   * /ietest tableput x y z slot item: writes one item into a table through the table's container.
   */
  static final class TablePutCommand extends CommandBase {

    @Override
    public String getName() {
      return "ietest";
    }

    @Override
    public String getUsage(ICommandSender sender) {
      return "/ietest tableput <x> <y> <z> <slot> <item>";
    }

    @Override
    public int getRequiredPermissionLevel() {
      return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
      if (args.length != 6 || !"tableput".equals(args[0])) {
        throw new WrongUsageException(getUsage(sender));
      }
      BlockPos pos = parseBlockPos(sender, args, 1, false);
      int slot = parseInt(args[4], 0, IEnchantingTableInventory.SIZE - 1);
      Item item = getItemByText(sender, args[5]);
      TileEntity tile = sender.getEntityWorld().getTileEntity(pos);
      IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
      if (inventory == null) {
        throw new CommandException("no enchanting table at " + pos);
      }
      new EnchantingTableContainer(tile, inventory)
          .setInventorySlotContents(slot, new ItemStack(item));
    }
  }

  /**
   * /ietestop op|deop name: runs the op or deop command as the server console, so it works for a
   * player with no op level. Level 0 lets a non-op run it to get the op level back. /ietestop level
   * name n sets an op's level from 0 to 4, so a scenario can check a level-2 op.
   */
  static final class OpToggleCommand extends CommandBase {

    @Override
    public String getName() {
      return "ietestop";
    }

    @Override
    public String getUsage(ICommandSender sender) {
      return "/ietestop <op|deop> <player> | /ietestop level <player> <0-4>";
    }

    @Override
    public int getRequiredPermissionLevel() {
      return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
      return true;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
      if (args.length == 3 && "level".equals(args[0])) {
        int level = parseInt(args[2], 0, 4);
        EntityPlayerMP player = getPlayer(server, sender, args[1]);
        server
            .getPlayerList()
            .getOppedPlayers()
            .addEntry(new UserListOpsEntry(player.getGameProfile(), level, false));
        return;
      }
      if (args.length != 2 || !("op".equals(args[0]) || "deop".equals(args[0]))) {
        throw new WrongUsageException(getUsage(sender));
      }
      server.getCommandManager().executeCommand(server, args[0] + " " + args[1]);
    }
  }
}
