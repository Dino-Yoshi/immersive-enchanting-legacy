package com.dinoyoshi.immersiveenchanting.networking;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.util.BookshelfChecker;
import com.dinoyoshi.immersiveenchanting.util.CostHelper;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client to server: transmute the Ancient Book in the open table into another enchantment. The
 * book's enchantment must be on the shelves, and the new one is picked from the enabled
 * enchantments that are not. The book drops from the table and the table closes.
 */
public final class TransmutePacket implements IMessage {

  private static final int PICKUP_DELAY = 40;

  @Override
  public void fromBytes(ByteBuf buf) {}

  @Override
  public void toBytes(ByteBuf buf) {}

  /** The enchantments a transmute may pick from: the enabled ones not on the shelves, or all. */
  static List<String> targetCandidates(List<String> enabled, List<String> onShelves) {
    List<String> fresh = new ArrayList<>();
    for (String id : enabled) {
      if (!onShelves.contains(id)) {
        fresh.add(id);
      }
    }
    return fresh.isEmpty() ? new ArrayList<>(enabled) : fresh;
  }

  /** Runs the transmute on the server thread, for the table the player has open. */
  public static final class Handler implements IMessageHandler<TransmutePacket, IMessage> {

    @Override
    public IMessage onMessage(TransmutePacket message, MessageContext ctx) {
      EntityPlayerMP player = ctx.getServerHandler().player;
      player
          .getServerWorld()
          .addScheduledTask(
              () -> {
                if (player.openContainer instanceof EnchantingTableMenu) {
                  transmute((EnchantingTableMenu) player.openContainer, player);
                }
              });
      return null;
    }

    private static void transmute(EnchantingTableMenu menu, EntityPlayerMP player) {
      Slot toolSlot = menu.getToolSlot();
      Enchantment oldEnchantment = EnchantmentUtil.getStoredEnchantment(toolSlot.getStack());
      if (oldEnchantment == null) {
        return;
      }
      Enchantment newEnchantment = chooseTarget(menu, player);
      if (newEnchantment == null
          || !CostHelper.canTransmute(menu, oldEnchantment.getRegistryName().toString(), player)) {
        return;
      }

      ItemStack book = toolSlot.getStack();
      EnchantmentUtil.setStoredEnchantment(book, newEnchantment);
      ItemStack transmuted = book.copy();
      toolSlot.putStack(ItemStack.EMPTY);
      toolSlot.onSlotChanged();

      BlockPos tablePos = menu.getBlockPos();
      WorldServer world = player.getServerWorld();
      EntityItem entity =
          new EntityItem(
              world, tablePos.getX() + 0.5, tablePos.getY() + 1, tablePos.getZ() + 0.5, transmuted);
      entity.setPickupDelay(PICKUP_DELAY);
      entity.motionX = 0;
      entity.motionY = 0;
      entity.motionZ = 0;
      world.spawnEntity(entity);

      TextComponentTranslation name = new TextComponentTranslation(newEnchantment.getName());
      name.setStyle(new Style().setColor(TextFormatting.GOLD));
      TextComponentTranslation message =
          new TextComponentTranslation("immersiveenchanting.action_bar.transmute_success", name);
      message.setStyle(new Style().setColor(TextFormatting.GRAY));
      player.sendStatusMessage(message, true);
      player.closeScreen();

      FxHelper.playTransmute(world, tablePos);
    }

    /** A random enchantment from the server's candidates, or null when it has none. */
    private static Enchantment chooseTarget(EnchantingTableMenu menu, EntityPlayerMP player) {
      List<String> onShelves = BookshelfChecker.enchantmentsNear(menu.getBlockPos(), player.world);
      List<String> candidates =
          targetCandidates(CostRegistry.server().enabledEnchantments(), onShelves);
      if (candidates.isEmpty()) {
        return null;
      }
      String id = candidates.get(player.world.rand.nextInt(candidates.size()));
      return Enchantment.REGISTRY.getObject(new ResourceLocation(id));
    }
  }
}
