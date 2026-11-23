package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.util.CostHelper;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: enchant the tool in the open table with an enchantment at a level. */
public final class EnchantPacket implements IMessage {

  private String enchantmentId;
  private int level;

  public EnchantPacket() {}

  public EnchantPacket(String enchantmentId, int level) {
    this.enchantmentId = enchantmentId;
    this.level = level;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    enchantmentId = ByteBufUtils.readUTF8String(buf);
    level = buf.readInt();
  }

  @Override
  public void toBytes(ByteBuf buf) {
    ByteBufUtils.writeUTF8String(buf, enchantmentId);
    buf.writeInt(level);
  }

  /** Runs the enchant on the server thread, for the table the player has open. */
  public static final class Handler implements IMessageHandler<EnchantPacket, IMessage> {

    @Override
    public IMessage onMessage(EnchantPacket message, MessageContext ctx) {
      EntityPlayerMP player = ctx.getServerHandler().player;
      player
          .getServerWorld()
          .addScheduledTask(
              () -> {
                if (player.openContainer instanceof EnchantingTableMenu) {
                  enchant((EnchantingTableMenu) player.openContainer, message, player);
                }
              });
      return null;
    }

    private static void enchant(
        EnchantingTableMenu menu, EnchantPacket message, EntityPlayerMP player) {
      if (!CostHelper.canEnchant(menu, message.enchantmentId, message.level, player)) {
        return;
      }
      Enchantment enchantment =
          Enchantment.REGISTRY.getObject(new ResourceLocation(message.enchantmentId));
      ItemStack tool = menu.getToolSlot().getStack();
      EnchantmentUtil.addEnchantment(tool, enchantment, message.level);
      menu.getToolSlot().putStack(EnchantmentUtil.tryConvertVanillaBook(tool));
      menu.getToolSlot().onSlotChanged();

      boolean highest =
          message.level == CostRegistry.server().get(message.enchantmentId).levelCosts().maxLevel();
      FxHelper.playEnchantSuccess(player.world, menu.getBlockPos(), highest);
    }
  }
}
