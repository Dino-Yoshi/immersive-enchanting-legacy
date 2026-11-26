package com.dinoyoshi.immersiveenchanting.gametest;

import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.oredict.OreDictionary;

/** Development-only entry point. Runs the scenario suite once the main menu is shown. */
@Mod(
    modid = "immersiveenchantinggametest",
    name = "Immersive Enchanting Game Tests",
    version = "1.0",
    clientSideOnly = true,
    acceptableRemoteVersions = "*")
public final class GameTests {

  private final Harness harness = new Harness();
  private boolean started;

  @Mod.EventHandler
  public void init(FMLInitializationEvent event) {
    Minecraft.getMinecraft().gameSettings.pauseOnLostFocus = false;
    // Test only: a second gemLapis item, so the fuel carousel has something to cycle through.
    OreDictionary.registerOre("gemLapis", new ItemStack(Items.EMERALD));
    MinecraftForge.EVENT_BUS.register(this);
    MinecraftForge.EVENT_BUS.register(new SoundRecorder());
    MinecraftForge.EVENT_BUS.register(new ChatRecorder());
    MinecraftForge.EVENT_BUS.register(new ItemTooltipRecorder());
    MinecraftForge.EVENT_BUS.register(new NodeApiAddon());
    MinecraftForge.EVENT_BUS.register(new FakeTooltipAddon());
  }

  @SubscribeEvent
  public void onClientTick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END) {
      return;
    }
    harness.onClientTick();
    if (!started && Harness.readyToStart()) {
      started = true;
      new Suite(harness).start();
    }
  }

  /** While a scenario holds the pointer, every frame is drawn with the pointer where it is held. */
  @SubscribeEvent
  public void onDrawScreen(GuiScreenEvent.DrawScreenEvent.Pre event) {
    int[] pointer = harness.pointer();
    if (pointer != null) {
      event.setCanceled(true);
      event.getGui().drawScreen(pointer[0], pointer[1], event.getRenderPartialTicks());
    }
  }
}
