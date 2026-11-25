package com.dinoyoshi.immersiveenchanting.api;

import com.dinoyoshi.immersiveenchanting.api.description.RegisterDescriptionLayoutEvent;
import com.dinoyoshi.immersiveenchanting.api.description.TooltipDescriptionExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;

/** Posts the API events once the mods are loaded. */
public final class ApiPostEvents {

  private ApiPostEvents() {}

  /** Posts {@link RegisterDescriptionLayoutEvent} on Forge's bus. Called once, on the client. */
  public static void postRegisterTooltipDescriptionsEvent(FMLPostInitializationEvent event) {
    MinecraftForge.EVENT_BUS.post(
        new RegisterDescriptionLayoutEvent(TooltipDescriptionExtensions::register));
  }
}
