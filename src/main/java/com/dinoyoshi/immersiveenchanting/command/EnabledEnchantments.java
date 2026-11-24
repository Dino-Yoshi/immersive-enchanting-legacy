package com.dinoyoshi.immersiveenchanting.command;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextFormatting;

/** Lists the enabled enchantments, the ones the table offers. */
final class EnabledEnchantments implements SubCommand {

  @Override
  public String name() {
    return "enabledEnchantments";
  }

  @Override
  public int permissionLevel() {
    return CommandPermissions.ADMIN;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    ImmersiveEnchantingCommand.reply(
        sender,
        "immersiveenchanting.command.enabled_enchantments",
        CostRegistry.server().enabledEnchantments(),
        TextFormatting.GREEN);
  }
}
