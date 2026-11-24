package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.util.CostHelper;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client to server: replicate the Ancient Book in the open table. The original is used up and two
 * books drop, a normal copy and one marked as replicated, then the table closes.
 */
public final class ReplicatePacket implements IMessage {

  private static final int PICKUP_DELAY = 40;

  @Override
  public void fromBytes(ByteBuf buf) {}

  @Override
  public void toBytes(ByteBuf buf) {}

  /** Runs the replicate on the server thread, for the table the player has open. */
  public static final class Handler implements IMessageHandler<ReplicatePacket, IMessage> {

    @Override
    public IMessage onMessage(ReplicatePacket message, MessageContext ctx) {
      EntityPlayerMP player = ctx.getServerHandler().player;
      player
          .getServerWorld()
          .addScheduledTask(
              () -> {
                if (player.openContainer instanceof EnchantingTableMenu) {
                  replicate((EnchantingTableMenu) player.openContainer, player);
                }
              });
      return null;
    }

    private static void replicate(EnchantingTableMenu menu, EntityPlayerMP player) {
      if (!CostHelper.canReplicate(menu, player)) {
        return;
      }
      Slot toolSlot = menu.getToolSlot();
      ItemStack original = toolSlot.getStack();
      toolSlot.putStack(ItemStack.EMPTY);
      toolSlot.onSlotChanged();

      ItemStack copy = original.copy();
      EnchantmentUtil.setReplicated(copy);

      BlockPos tablePos = menu.getBlockPos();
      WorldServer world = player.getServerWorld();
      for (ItemStack stack : Arrays.asList(original, copy)) {
        EntityItem entity =
            new EntityItem(
                world, tablePos.getX() + 0.5, tablePos.getY() + 1, tablePos.getZ() + 0.5, stack);
        entity.setPickupDelay(PICKUP_DELAY);
        entity.motionX = 0;
        entity.motionY = 0;
        entity.motionZ = 0;
        world.spawnEntity(entity);
      }

      FxHelper.playReplicate(world, tablePos);
      player.closeScreen();
    }
  }
}
