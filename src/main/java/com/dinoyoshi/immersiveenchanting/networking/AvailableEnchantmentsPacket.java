package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: the enchantments the table offers, found from the bookshelves around it. */
public final class AvailableEnchantmentsPacket implements IMessage {

  private List<String> enchantments;

  public AvailableEnchantmentsPacket() {}

  AvailableEnchantmentsPacket(List<String> enchantments) {
    this.enchantments = enchantments;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    int count = buf.readInt();
    enchantments = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
      enchantments.add(ByteBufUtils.readUTF8String(buf));
    }
  }

  @Override
  public void toBytes(ByteBuf buf) {
    buf.writeInt(enchantments.size());
    for (String enchantment : enchantments) {
      ByteBufUtils.writeUTF8String(buf, enchantment);
    }
  }

  /**
   * Stores the list on the open table menu. Without the Ancient Book requirement the menu offers
   * the enabled enchantments of the client's registry instead.
   */
  private void apply() {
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

  /** Applies the list on the client thread. */
  public static final class Handler
      implements IMessageHandler<AvailableEnchantmentsPacket, IMessage> {

    @Override
    public IMessage onMessage(AvailableEnchantmentsPacket message, MessageContext ctx) {
      Minecraft.getMinecraft().addScheduledTask(message::apply);
      return null;
    }
  }
}
