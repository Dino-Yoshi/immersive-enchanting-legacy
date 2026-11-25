package com.dinoyoshi.immersiveenchanting.command;

import com.dinoyoshi.immersiveenchanting.structure.LibraryRecord;
import com.dinoyoshi.immersiveenchanting.structure.LibraryRecords;
import com.dinoyoshi.immersiveenchanting.structure.LibrarySite;
import com.dinoyoshi.immersiveenchanting.structure.LibraryType;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/**
 * Records a library with the sender at its centre. It is built once the ground around it has
 * generated, the same as a natural one.
 */
final class PlaceLibrary implements SubCommand {

  private static final String USAGE =
      "/immersiveenchanting place <desert|jungle|end> [0|90|180|270]";

  @Override
  public String name() {
    return "place";
  }

  @Override
  public int permissionLevel() {
    return CommandPermissions.ADMIN;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length < 1 || args.length > 2) {
      throw new WrongUsageException(USAGE);
    }
    LibraryType type = LibraryType.byId(args[0]);
    if (type == null) {
      throw new CommandException("immersiveenchanting.command.unknown_library", args[0]);
    }
    Rotation rotation = rotation(args.length == 2 ? args[1] : "0");
    BlockPos at = sender.getPosition();
    BlockPos origin =
        new BlockPos(
            at.getX() - LibrarySite.sizeX(rotation) / 2,
            at.getY(),
            at.getZ() - LibrarySite.sizeZ(rotation) / 2);
    World world = sender.getEntityWorld();
    LibraryRecords records = LibraryRecords.of(world);
    if (records.find(type, origin) != null) {
      sender.sendMessage(
          new TextComponentTranslation(
              "immersiveenchanting.command.library_exists",
              type.id(),
              origin.getX(),
              origin.getZ()));
      return;
    }
    records.add(new LibraryRecord(type, origin, rotation));
    sender.sendMessage(
        new TextComponentTranslation(
            "immersiveenchanting.command.place_library", type.id(), origin.getX(), origin.getZ()));
  }

  private static Rotation rotation(String degrees) throws CommandException {
    Rotation rotation = null;
    try {
      int parsed = Integer.parseInt(degrees);
      // Only the plain spellings count, so "+90" or "090" stay bad rotations.
      if (String.valueOf(parsed).equals(degrees)) {
        rotation = LibrarySite.rotationOf(parsed);
      }
    } catch (NumberFormatException e) {
      // Not a number, so not a rotation either.
    }
    if (rotation == null) {
      throw new CommandException("immersiveenchanting.command.bad_rotation", degrees);
    }
    return rotation;
  }
}
