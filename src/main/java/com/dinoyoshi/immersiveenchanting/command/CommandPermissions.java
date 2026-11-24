package com.dinoyoshi.immersiveenchanting.command;

import net.minecraft.command.ICommandSender;

/** The op levels the mod's commands need: admin commands need 2, owner commands need 4. */
final class CommandPermissions {

  static final int ADMIN = 2;
  static final int OWNER = 4;

  private CommandPermissions() {}

  /** Whether the sender holds the op level for a command under the mod's root. */
  static boolean has(ICommandSender sender, int level) {
    return sender.canUseCommand(level, ImmersiveEnchantingCommand.NAME);
  }
}
