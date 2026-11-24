package com.dinoyoshi.immersiveenchanting.command;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextFormatting;

/** Lists the registered enchantments that are switched off or have no cost file. */
final class DisabledEnchantments implements SubCommand {

  @Override
  public String name() {
    return "disabledEnchantments";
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
        "immersiveenchanting.command.disabled_enchantments",
        CostRegistry.server().disabledEnchantments(EnchantmentUtil.registeredIds()),
        TextFormatting.RED);
  }
}
