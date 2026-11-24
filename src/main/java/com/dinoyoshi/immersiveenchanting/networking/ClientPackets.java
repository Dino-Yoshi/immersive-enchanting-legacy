package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.JoinWarnings;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The client side of the packet handlers. Only client code touches these classes, so the packet
 * classes can be loaded on a dedicated server without it.
 */
@SideOnly(Side.CLIENT)
final class ClientPackets {

  private ClientPackets() {}

  /** Stores the offered enchantments on the open table menu. */
  static void setOffers(List<String> enchantments) {
    EntityPlayer player = Minecraft.getMinecraft().player;
    if (player == null || !(player.openContainer instanceof EnchantingTableMenu)) {
      return;
    }
    List<String> offered =
        ServerSettings.client().areAncientBooksRequired()
            ? enchantments
            : CostRegistry.client().enabledEnchantments();
    ((EnchantingTableMenu) player.openContainer).setAvailableEnchantments(offered);
  }

  /** Shows the join warnings for a cost registry in chat. */
  static void showJoinWarnings(CostRegistry registry) {
    EntityPlayer player = Minecraft.getMinecraft().player;
    if (player == null) {
      return;
    }
    for (JoinWarnings.Warning warning :
        JoinWarnings.select(registry, EnchantmentUtil.registeredIds())) {
      TextComponentTranslation text =
          warning.argument() == null
              ? new TextComponentTranslation(warning.key())
              : new TextComponentTranslation(warning.key(), warning.argument());
      player.sendMessage(
          new TextComponentString("[ImmersiveEnchanting] ")
              .appendSibling(text.setStyle(new Style().setColor(TextFormatting.RED))));
    }
  }

  /** Replaces the contents of the table at pos, if it is loaded. */
  static void setTable(BlockPos pos, NBTTagCompound stacks) {
    World world = Minecraft.getMinecraft().world;
    if (world == null) {
      return;
    }
    TileEntity tile = world.getTileEntity(pos);
    IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
    if (inventory != null) {
      inventory.deserializeNBT(stacks);
    }
  }
}
