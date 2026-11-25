package com.dinoyoshi.immersiveenchanting.command;

import java.util.Arrays;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

/**
 * The {@code /immersiveenchanting} root. Each subcommand names the op level it needs, and the root
 * itself asks for the lowest of them, so a sender without that level gets no result at all.
 */
public final class ImmersiveEnchantingCommand extends CommandBase {

  static final String NAME = "immersiveenchanting";

  private static final List<SubCommand> SUBCOMMANDS =
      Arrays.<SubCommand>asList(
          new EnabledEnchantments(),
          new DisabledEnchantments(),
          new GiveRandomAncientBook(),
          new GenerateEmptyDatapack(),
          new PlaceLibrary(),
          new ListLibraries());

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/" + NAME + " <subcommand>";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return CommandPermissions.ADMIN;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    SubCommand subcommand = find(args.length > 0 ? args[0] : "");
    if (subcommand == null) {
      throw new WrongUsageException(getUsage(sender));
    }
    if (!CommandPermissions.has(sender, subcommand.permissionLevel())) {
      throw new CommandException("commands.generic.permission");
    }
    subcommand.execute(server, sender, Arrays.copyOfRange(args, 1, args.length));
  }

  private static SubCommand find(String name) {
    for (SubCommand subcommand : SUBCOMMANDS) {
      if (subcommand.name().equals(name)) {
        return subcommand;
      }
    }
    return null;
  }

  /** Sends a translated line with the ids in the given colour, as upstream's wording has them. */
  static void reply(ICommandSender sender, String key, List<String> ids, TextFormatting colour) {
    TextComponentString list = new TextComponentString(String.join(", ", ids));
    list.setStyle(new Style().setColor(colour));
    TextComponentTranslation message = new TextComponentTranslation(key, list);
    message.setStyle(new Style().setColor(TextFormatting.WHITE));
    sender.sendMessage(message);
  }
}
