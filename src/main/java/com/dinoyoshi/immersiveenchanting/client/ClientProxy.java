package com.dinoyoshi.immersiveenchanting.client;

import com.dinoyoshi.immersiveenchanting.CommonProxy;
import com.dinoyoshi.immersiveenchanting.api.ApiPostEvents;
import com.dinoyoshi.immersiveenchanting.api.description.TooltipDescriptionExtensions;
import com.dinoyoshi.immersiveenchanting.datapack.pack_icons.PackIcons;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.BranchFactory;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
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
    registerNodeSounds(Minecraft.getMinecraft().getResourceManager());
    registerPackIcons(Minecraft.getMinecraft().getResourceManager());
  }

  @Override
  public void postInit(FMLPostInitializationEvent event) {
    ApiPostEvents.postRegisterTooltipDescriptionsEvent(event);
  }

  /** Node sounds come from the client's resource packs, so a reload reads them again. */
  private static void registerNodeSounds(IResourceManager resources) {
    FxHelper.reloadNodeSounds(resources);
    if (resources instanceof IReloadableResourceManager) {
      ((IReloadableResourceManager) resources).registerReloadListener(FxHelper::reloadNodeSounds);
    }
  }

  /** Pack icons come from the client's resource packs, so a reload reads them again. */
  private static void registerPackIcons(IResourceManager resources) {
    PackIcons.reload(resources);
    if (resources instanceof IReloadableResourceManager) {
      ((IReloadableResourceManager) resources).registerReloadListener(PackIcons::reload);
    }
  }
}
