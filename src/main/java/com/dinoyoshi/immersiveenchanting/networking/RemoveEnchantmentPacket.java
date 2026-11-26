package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.Optional;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client to server: take one level of an enchantment off the tool in the open table, when the
 * server allows removal. The level goes free, and an item left with nothing reverts to its plain
 * form.
 */
public final class RemoveEnchantmentPacket implements IMessage {

  private String enchantmentId;

  public RemoveEnchantmentPacket() {}

  public RemoveEnchantmentPacket(String enchantmentId) {
    this.enchantmentId = enchantmentId;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    enchantmentId = ByteBufUtils.readUTF8String(buf);
  }

  @Override
  public void toBytes(ByteBuf buf) {
    ByteBufUtils.writeUTF8String(buf, enchantmentId);
  }

  /** Runs the removal on the server thread, for the table the player has open. */
  public static final class Handler implements IMessageHandler<RemoveEnchantmentPacket, IMessage> {

    @Override
    public IMessage onMessage(RemoveEnchantmentPacket message, MessageContext ctx) {
      EntityPlayerMP player = ctx.getServerHandler().player;
      player
          .getServerWorld()
          .addScheduledTask(
              () -> {
                if (player.openContainer instanceof EnchantingTableMenu) {
                  remove((EnchantingTableMenu) player.openContainer, message.enchantmentId, player);
                }
              });
      return null;
    }

    private static void remove(
        EnchantingTableMenu menu, String enchantmentId, EntityPlayerMP player) {
      if (!ServerConfig.enchantingtable.allowEnchantmentRemoval) {
        return;
      }
      Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(enchantmentId));
      if (enchantment == null) {
        return;
      }
      ItemStack tool = menu.getToolSlot().getStack();
      Map<Enchantment, Integer> enchantments = EnchantmentUtil.getEnchantments(tool);
      int level = enchantments.getOrDefault(enchantment, 0);
      if (level <= 0) {
        return;
      }
      if (level > 1) {
        enchantments.put(enchantment, level - 1);
      } else {
        enchantments.remove(enchantment);
        putFallback(enchantments, enchantmentId);
      }
      EnchantmentUtil.setEnchantments(tool, enchantments);

      menu.getToolSlot().putStack(EnchantmentUtil.tryConvertVanillaBook(tool));
      menu.getToolSlot().onSlotChanged();

      FxHelper.playEnchantmentRemove(player.world, menu.getBlockPos());
    }

    /** Puts back the tier a removed last level was bought from, at its max level, if it had one. */
    private static void putFallback(Map<Enchantment, Integer> enchantments, String enchantmentId) {
      Optional<String> source = UpgradeList.server().fallbackAfterRemoving(enchantmentId, 1);
      if (!source.isPresent()) {
        return;
      }
      Enchantment fallback = Enchantment.REGISTRY.getObject(new ResourceLocation(source.get()));
      if (fallback != null) {
        enchantments.put(fallback, EnchantmentUtil.maxLevel(source.get(), fallback));
      }
    }
  }
}
