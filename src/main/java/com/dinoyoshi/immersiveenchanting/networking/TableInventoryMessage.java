package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: the full contents of one table. */
public final class TableInventoryMessage implements IMessage {

  private BlockPos pos;
  private NBTTagCompound stacks;

  public TableInventoryMessage() {}

  TableInventoryMessage(BlockPos pos, NBTTagCompound stacks) {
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
    World world = Minecraft.getMinecraft().world;
    if (world == null) {
      return;
    }
    TileEntity tile = world.getTileEntity(pos);
    IEnchantingTableInventory inventory = TableInventoryCapability.get(tile);
    if (inventory != null) {
      inventory.deserializeNBT(stacks);
    }
  }

  /** Applies the contents on the client thread. */
  public static final class Handler implements IMessageHandler<TableInventoryMessage, IMessage> {

    @Override
    public IMessage onMessage(TableInventoryMessage message, MessageContext ctx) {
      Minecraft.getMinecraft().addScheduledTask(message::apply);
      return null;
    }
  }
}
