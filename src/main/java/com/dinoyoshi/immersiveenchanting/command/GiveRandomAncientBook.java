package com.dinoyoshi.immersiveenchanting.command;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.List;
import java.util.Random;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;

/** Gives each target player an Ancient Book of a random enabled enchantment. */
final class GiveRandomAncientBook implements SubCommand {

  @Override
  public String name() {
    return "giveRandomAncientBook";
  }

  @Override
  public int permissionLevel() {
    return CommandPermissions.ADMIN;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 0) {
      throw new CommandException("immersiveenchanting.command.no_target");
    }
    List<EntityPlayerMP> players = CommandBase.getPlayers(server, sender, args[0]);
    Random random = server.getEntityWorld().rand;
    for (EntityPlayerMP player : players) {
      String id = CostRegistry.server().randomEnabledEnchantment(random);
      if (id == null) {
        throw new CommandException("immersiveenchanting.command.no_enabled");
      }
      ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK, 1);
      EnchantmentUtil.setStoredEnchantment(book, Enchantment.getEnchantmentByLocation(id));
      if (!player.inventory.addItemStackToInventory(book)) {
        player.dropItem(book, false);
      }
    }
    sender.sendMessage(
        new TextComponentTranslation("immersiveenchanting.command.give_random_ancient_book"));
  }
}
