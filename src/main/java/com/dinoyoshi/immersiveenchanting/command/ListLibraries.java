package com.dinoyoshi.immersiveenchanting.command;

import com.dinoyoshi.immersiveenchanting.structure.LibraryRecord;
import com.dinoyoshi.immersiveenchanting.structure.LibraryRecords;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;

/**
 * Lists every library recorded in the sender's dimension, with its type, origin, rotation and
 * state.
 */
final class ListLibraries implements SubCommand {

  private static final String USAGE = "/immersiveenchanting list";

  @Override
  public String name() {
    return "list";
  }

  @Override
  public int permissionLevel() {
    return CommandPermissions.ADMIN;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length != 0) {
      throw new WrongUsageException(USAGE);
    }
    List<LibraryRecord> records = LibraryRecords.of(sender.getEntityWorld()).all();
    if (records.isEmpty()) {
      sender.sendMessage(new TextComponentTranslation("immersiveenchanting.command.list_empty"));
      return;
    }
    for (LibraryRecord record : records) {
      BlockPos origin = record.origin();
      String key =
          record.state() == LibraryRecord.State.BUILT
              ? "immersiveenchanting.command.list_built"
              : "immersiveenchanting.command.list_pending";
      sender.sendMessage(
          new TextComponentTranslation(
              key,
              record.type().id(),
              origin.getX(),
              origin.getY(),
              origin.getZ(),
              degrees(record.rotation())));
    }
  }

  private static int degrees(Rotation rotation) {
    switch (rotation) {
      case CLOCKWISE_90:
        return 90;
      case CLOCKWISE_180:
        return 180;
      case COUNTERCLOCKWISE_90:
        return 270;
      default:
        return 0;
    }
  }
}
