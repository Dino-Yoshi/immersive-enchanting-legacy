package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.JoinWarnings;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client, at login: the whole cost registry and the server settings the client follows.
 * The client then shows the join warnings for that registry.
 */
public final class CostRegistryPacket implements IMessage {

  private ServerSettings settings;
  private CostRegistry registry;

  public CostRegistryPacket() {}

  CostRegistryPacket(CostRegistry registry, ServerSettings settings) {
    this.registry = registry;
    this.settings = settings;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    settings = ServerSettings.read(buf);
    registry = CostRegistry.read(buf);
  }

  @Override
  public void toBytes(ByteBuf buf) {
    settings.write(buf);
    registry.write(buf);
  }

  /** Replaces the client's copies, then shows the join warnings in chat. */
  private void apply() {
    CostRegistry.setClient(registry);
    ServerSettings.setClient(settings);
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

  /** Applies the registry on the client thread. */
  public static final class Handler implements IMessageHandler<CostRegistryPacket, IMessage> {

    @Override
    public IMessage onMessage(CostRegistryPacket message, MessageContext ctx) {
      Minecraft.getMinecraft().addScheduledTask(message::apply);
      return null;
    }
  }
}
