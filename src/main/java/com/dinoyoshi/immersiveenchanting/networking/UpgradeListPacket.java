package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.upgrade.TierUpgrade;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeRules;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client, at login: the server's tier upgrades as plain rows. The client draws its
 * upgrade nodes from these, never from its own So Many Enchantments config.
 */
public final class UpgradeListPacket implements IMessage {

  private List<TierUpgrade> upgrades = new ArrayList<>();

  public UpgradeListPacket() {}

  UpgradeListPacket(List<TierUpgrade> upgrades) {
    this.upgrades = upgrades;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    int count = buf.readInt();
    upgrades = new ArrayList<>(count);
    for (int i = 0; i < count; i++) {
      String fromId = ByteBufUtils.readUTF8String(buf);
      String toId = ByteBufUtils.readUTF8String(buf);
      upgrades.add(new TierUpgrade(fromId, toId, buf.readInt()));
    }
  }

  @Override
  public void toBytes(ByteBuf buf) {
    buf.writeInt(upgrades.size());
    for (TierUpgrade upgrade : upgrades) {
      ByteBufUtils.writeUTF8String(buf, upgrade.fromId());
      ByteBufUtils.writeUTF8String(buf, upgrade.toId());
      buf.writeInt(upgrade.resultLevel());
    }
  }

  /** The rows the client was sent, as the client's rules. */
  List<TierUpgrade> upgrades() {
    return upgrades;
  }

  /** Replaces the client's upgrade rules on the client thread. */
  public static final class Handler implements IMessageHandler<UpgradeListPacket, IMessage> {

    @Override
    public IMessage onMessage(UpgradeListPacket message, MessageContext ctx) {
      Minecraft.getMinecraft()
          .addScheduledTask(() -> UpgradeList.setClient(new UpgradeRules(message.upgrades)));
      return null;
    }
  }
}
