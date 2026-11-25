package com.dinoyoshi.immersiveenchanting.client;

import com.dinoyoshi.immersiveenchanting.CommonProxy;
import com.dinoyoshi.immersiveenchanting.api.ApiPostEvents;
import com.dinoyoshi.immersiveenchanting.api.description.TooltipDescriptionExtensions;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.BranchFactory;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientProxy extends CommonProxy {

  @Override
  public void init() {
    ClientRegistry.bindTileEntitySpecialRenderer(
        TileEntityEnchantmentTable.class, new EnchantingTableItemRenderer());
    MinecraftForge.EVENT_BUS.register(BranchFactory.class);
    TooltipDescriptionExtensions.subscribeInternalTooltipDescriptions();
  }

  @Override
  public void postInit(FMLPostInitializationEvent event) {
    ApiPostEvents.postRegisterTooltipDescriptionsEvent(event);
  }
}
