package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: the central slot was clicked, to take the tool out or put it in. */
public final class UpdateToolSlotMessage implements IMessage {

  private boolean take;

  public UpdateToolSlotMessage() {}

  public UpdateToolSlotMessage(boolean take) {
    this.take = take;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    take = buf.readBoolean();
  }

  @Override
  public void toBytes(ByteBuf buf) {
    buf.writeBoolean(take);
  }

  /** Runs the click on the server thread, for the menu the player has open. */
  public static final class Handler implements IMessageHandler<UpdateToolSlotMessage, IMessage> {

    @Override
    public IMessage onMessage(UpdateToolSlotMessage message, MessageContext ctx) {
      EntityPlayerMP player = ctx.getServerHandler().player;
      player
          .getServerWorld()
          .addScheduledTask(
              () -> {
                if (player.openContainer instanceof EnchantingTableMenu) {
                  ((EnchantingTableMenu) player.openContainer).moveTool(player, message.take);
                }
              });
      return null;
    }
  }
}
