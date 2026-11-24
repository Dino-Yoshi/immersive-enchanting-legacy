package com.dinoyoshi.immersiveenchanting.event;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.gui.ModGuiHandler;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.util.BookshelfChecker;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Replaces the vanilla enchanting table screen with the mod's. */
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class EnchantingTableOpenHandler {

  private EnchantingTableOpenHandler() {}

  /**
   * Cancels the right-click on both sides. The server opens the mod's screen, and the client gets
   * the same result so the vanilla screen never opens.
   */
  @SubscribeEvent
  public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
    EntityPlayer player = event.getEntityPlayer();
    World world = player.world;
    BlockPos pos = event.getPos();
    if (world.getBlockState(pos).getBlock() != Blocks.ENCHANTING_TABLE) {
      return;
    }
    if (player.isSneaking() && !player.getHeldItem(event.getHand()).isEmpty()) {
      return;
    }
    event.setCanceled(true);
    event.setCancellationResult(EnumActionResult.SUCCESS);
    if (!world.isRemote && event.getHand() == EnumHand.MAIN_HAND) {
      player.openGui(
          ImmersiveEnchanting.instance,
          ModGuiHandler.ENCHANTING_TABLE,
          world,
          pos.getX(),
          pos.getY(),
          pos.getZ());
      if (player instanceof EntityPlayerMP) {
        ModPackets.sendAvailableEnchantments(
            (EntityPlayerMP) player, BookshelfChecker.enchantmentsNear(pos, world));
      }
    }
  }
}
