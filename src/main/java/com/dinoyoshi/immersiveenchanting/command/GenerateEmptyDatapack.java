package com.dinoyoshi.immersiveenchanting.command;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StubCostFiles;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.DimensionManager;

/**
 * Writes stub cost files into a folder under the world's generated directory. The mod never reads
 * that folder; a pack maker copies the stubs into the config folder.
 */
final class GenerateEmptyDatapack implements SubCommand {

  private static final String FOLDER = "immersiveenchanting_GENERATED_DATAPACK";
  private static final String GENERATED = "generated";
  private static final String SUCCESS = "immersiveenchanting.command.generate_empty_datapack";
  private static final String FAILED = "immersiveenchanting.command.generate_empty_datapack_failed";

  @Override
  public String name() {
    return "generateEmptyDatapack";
  }

  @Override
  public int permissionLevel() {
    return CommandPermissions.OWNER;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    Path folder =
        new File(new File(DimensionManager.getCurrentSaveRootDirectory(), GENERATED), FOLDER)
            .toPath()
            .toAbsolutePath()
            .normalize();
    try {
      StubCostFiles.write(folder, maxLevels());
    } catch (IOException e) {
      throw new CommandException(FAILED, e.getMessage());
    }
    TextComponentString path = new TextComponentString(folder.toString());
    path.setStyle(new Style().setColor(TextFormatting.GREEN));
    sender.sendMessage(new TextComponentTranslation(SUCCESS, path));
  }

  /** The max level of every registered enchantment, by its registry id. */
  private static Map<String, Integer> maxLevels() {
    Map<String, Integer> levels = new LinkedHashMap<>();
    for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
      levels.put(key.toString(), Enchantment.REGISTRY.getObject(key).getMaxLevel());
    }
    return levels;
  }
}
