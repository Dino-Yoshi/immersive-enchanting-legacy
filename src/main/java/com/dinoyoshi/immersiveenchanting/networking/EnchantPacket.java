package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.upgrade.TierUpgrade;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.CostHelper;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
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
      Optional<TierUpgrade> upgrade = upgradeFor(menu, message);
      if (upgrade.isPresent()) {
        upgrade(menu, message, upgrade.get(), player);
        return;
      }
      Enchantment enchantment =
          Enchantment.REGISTRY.getObject(new ResourceLocation(message.enchantmentId));
      ItemStack tool = menu.getToolSlot().getStack();
      if (enchantment == null
          || !UpgradeList.server()
              .allowsDirectPurchase(
                  message.enchantmentId, EnchantmentUtil.getEnchantmentLevel(tool, enchantment))) {
        return;
      }
      if (!CostHelper.canEnchant(menu, message.enchantmentId, message.level, player)) {
        return;
      }
      EnchantmentUtil.addEnchantment(tool, enchantment, message.level);
      menu.getToolSlot().putStack(EnchantmentUtil.tryConvertVanillaBook(tool));
      menu.getToolSlot().onSlotChanged();
      playSuccess(menu, message, player);
    }

    private static void playSuccess(
        EnchantingTableMenu menu, EnchantPacket message, EntityPlayerMP player) {
      boolean highest =
          message.level == CostRegistry.server().get(message.enchantmentId).levelCosts().maxLevel();
      FxHelper.playEnchantSuccess(player.world, menu.getBlockPos(), highest);
    }

    /** The upgrade the purchase continues from an enchantment on the tool at its max level. */
    private static Optional<TierUpgrade> upgradeFor(
        EnchantingTableMenu menu, EnchantPacket message) {
      Map<Enchantment, Integer> equipped =
          EnchantmentUtil.getEnchantments(menu.getToolSlot().getStack());
      Map<String, Integer> levels = new HashMap<>();
      Map<String, Integer> maxLevels = new HashMap<>();
      for (Map.Entry<Enchantment, Integer> entry : equipped.entrySet()) {
        String id = entry.getKey().getRegistryName().toString();
        levels.put(id, entry.getValue());
        maxLevels.put(id, maxLevel(id, entry.getKey()));
      }
      return UpgradeList.server()
          .upgradeInto(levels, maxLevels, message.enchantmentId, message.level);
    }

    private static int maxLevel(String id, Enchantment enchantment) {
      CostRegistry registry = CostRegistry.server();
      return registry.isRegistered(id)
          ? registry.get(id).levelCosts().maxLevel()
          : enchantment.getMaxLevel();
    }

    /** Pays for the upgrade and swaps its source for it on the tool, or refuses it. */
    private static void upgrade(
        EnchantingTableMenu menu,
        EnchantPacket message,
        TierUpgrade upgrade,
        EntityPlayerMP player) {
      if (!CostHelper.canUpgrade(menu, message.enchantmentId, message.level, player)) {
        return;
      }
      ItemStack tool = menu.getToolSlot().getStack();
      Map<Enchantment, Integer> enchantments = EnchantmentUtil.getEnchantments(tool);
      enchantments.remove(Enchantment.REGISTRY.getObject(new ResourceLocation(upgrade.fromId())));
      enchantments.put(
          Enchantment.REGISTRY.getObject(new ResourceLocation(message.enchantmentId)),
          message.level);
      EnchantmentUtil.setEnchantments(tool, enchantments);
      menu.getToolSlot().putStack(EnchantmentUtil.tryConvertVanillaBook(tool));
      menu.getToolSlot().onSlotChanged();
      playSuccess(menu, message, player);
    }
  }
}
