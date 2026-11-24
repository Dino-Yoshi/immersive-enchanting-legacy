package com.dinoyoshi.immersiveenchanting.networking;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: the full contents of one table. */
public final class TableInventoryPacket implements IMessage {

  private BlockPos pos;
  private NBTTagCompound stacks;

  public TableInventoryPacket() {}

  TableInventoryPacket(BlockPos pos, NBTTagCompound stacks) {
    this.pos = pos;
    this.stacks = stacks;
  }

  @Override
  public void fromBytes(ByteBuf buf) {
    pos = BlockPos.fromLong(buf.readLong());
    stacks = ByteBufUtils.readTag(buf);
  }

  @Override
  public void toBytes(ByteBuf buf) {
    buf.writeLong(pos.toLong());
    ByteBufUtils.writeTag(buf, stacks);
  }

  private void apply() {
    ClientPackets.setTable(pos, stacks);
  }

  /** Applies the contents on the client thread. */
  public static final class Handler implements IMessageHandler<TableInventoryPacket, IMessage> {

    @Override
    public IMessage onMessage(TableInventoryPacket message, MessageContext ctx) {
      Minecraft.getMinecraft().addScheduledTask(message::apply);
      return null;
    }
  }
}
