package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.upgrade.Removal;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import io.netty.buffer.ByteBuf;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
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
      Enchantment enchantment = enchantment(enchantmentId);
      if (enchantment == null) {
        return;
      }
      ItemStack tool = menu.getToolSlot().getStack();
      Map<Enchantment, Integer> enchantments = EnchantmentUtil.getEnchantments(tool);
      if (enchantments.getOrDefault(enchantment, 0) <= 0) {
        return;
      }
      BiPredicate<String, String> compatible =
          EnchantmentUtil.takesEveryEnchantment(tool.getItem())
              ? (a, b) -> true
              : EnchantmentUtil::isCompatible;
      Map<String, Integer> remaining =
          Removal.after(
              idsOf(enchantments),
              enchantmentId,
              UpgradeList.server(),
              Handler::maxLevel,
              compatible);
      EnchantmentUtil.setEnchantments(tool, enchantmentsOf(remaining));

      menu.getToolSlot().putStack(EnchantmentUtil.tryConvertVanillaBook(tool));
      menu.getToolSlot().onSlotChanged();

      FxHelper.playEnchantmentRemove(player.world, menu.getBlockPos());
    }

    private static int maxLevel(String id) {
      Enchantment enchantment = enchantment(id);
      return enchantment == null ? 0 : EnchantmentUtil.maxLevel(id, enchantment);
    }

    private static Map<String, Integer> idsOf(Map<Enchantment, Integer> enchantments) {
      Map<String, Integer> ids = new LinkedHashMap<>();
      for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
        ids.put(entry.getKey().getRegistryName().toString(), entry.getValue());
      }
      return ids;
    }

    /** Ids missing from the registry are dropped. */
    private static Map<Enchantment, Integer> enchantmentsOf(Map<String, Integer> ids) {
      Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
      for (Map.Entry<String, Integer> entry : ids.entrySet()) {
        Enchantment enchantment = enchantment(entry.getKey());
        if (enchantment != null) {
          enchantments.put(enchantment, entry.getValue());
        }
      }
      return enchantments;
    }

    @Nullable
    private static Enchantment enchantment(String id) {
      return Enchantment.REGISTRY.getObject(new ResourceLocation(id));
    }
  }
}
