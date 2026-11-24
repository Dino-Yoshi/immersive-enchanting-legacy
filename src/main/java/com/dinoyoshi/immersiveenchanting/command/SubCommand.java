package com.dinoyoshi.immersiveenchanting.command;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

/** One subcommand of {@code /immersiveenchanting}, gated by the op level it returns. */
interface SubCommand {

  String name();

  int permissionLevel();

  /** Runs with the arguments that follow the subcommand name. */
  void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException;
}
