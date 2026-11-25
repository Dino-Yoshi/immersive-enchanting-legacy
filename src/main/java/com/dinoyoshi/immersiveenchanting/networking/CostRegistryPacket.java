package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.mod_icons.ModIconMap;
import com.dinoyoshi.immersiveenchanting.datapack.mod_icons.ModIcons;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client, at login: the whole cost registry, the mod icon map and the server settings the
 * client follows. The client then shows the join warnings for that registry.
 */
public final class CostRegistryPacket implements IMessage {

  private ServerSettings settings;
  private CostRegistry registry;
  private ModIconMap icons;

  public CostRegistryPacket() {}

  CostRegistryPacket(CostRegistry registry, ModIconMap icons, ServerSettings settings) {
    this.registry = registry;
    this.icons = icons;
    this.settings = settings;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    settings = ServerSettings.read(buf);
    registry = CostRegistry.read(buf);
    icons = ModIconMap.read(buf);
  }

  @Override
  public void toBytes(ByteBuf buf) {
    settings.write(buf);
    registry.write(buf);
    icons.write(buf);
  }

  /** Replaces the client's copies, then shows the join warnings in chat. */
  private void apply() {
    CostRegistry.setClient(registry);
    ServerSettings.setClient(settings);
    ModIcons.set(icons);
    ClientPackets.showJoinWarnings(registry);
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
