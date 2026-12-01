package com.dinoyoshi.immersiveenchanting;

import com.dinoyoshi.immersiveenchanting.command.ImmersiveEnchantingCommand;
import com.dinoyoshi.immersiveenchanting.compat.sme.SmeCompat;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostDatapack;
import com.dinoyoshi.immersiveenchanting.datapack.mod_icons.ModIconDatapack;
import com.dinoyoshi.immersiveenchanting.event.GeneratedChestHandler;
import com.dinoyoshi.immersiveenchanting.gui.ModGuiHandler;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.structure.LibraryGenerator;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import com.dinoyoshi.immersiveenchanting.villager.EnchantedBookTradeGate;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
    modid = ImmersiveEnchanting.MODID,
    name = "Immersive Enchanting Legacy",
    version = Tags.VERSION,
    acceptableRemoteVersions = "*",
    dependencies = "after:loottweaker")
public final class ImmersiveEnchanting {

  public static final String MODID = "immersiveenchanting";
  public static final Logger LOGGER = LogManager.getLogger(MODID);

  @Mod.Instance(MODID)
  public static ImmersiveEnchanting instance;

  @SidedProxy(
      clientSide = "com.dinoyoshi.immersiveenchanting.client.ClientProxy",
      serverSide = "com.dinoyoshi.immersiveenchanting.CommonProxy")
  static CommonProxy proxy;

  @Mod.EventHandler
  public void preInit(FMLPreInitializationEvent event) {
    TableInventoryCapability.register();
    ModPackets.register();
  }

  @Mod.EventHandler
  public void init(FMLInitializationEvent event) {
    NetworkRegistry.INSTANCE.registerGuiHandler(this, new ModGuiHandler());
    GameRegistry.registerWorldGenerator(new LibraryGenerator(), 0);
    GameRegistry.registerWorldGenerator(new GeneratedChestHandler.Closer(), Integer.MAX_VALUE);
    proxy.init();
  }

  @Mod.EventHandler
  public void postInit(FMLPostInitializationEvent event) {
    EnchantedBookTradeGate.install();
    proxy.postInit(event);
  }

  @Mod.EventHandler
  public void serverAboutToStart(FMLServerAboutToStartEvent event) {
    CostDatapack.reload();
    SmeCompat.loadUpgrades();
    ModIconDatapack.reload();
  }

  @Mod.EventHandler
  public void serverStarting(FMLServerStartingEvent event) {
    event.registerServerCommand(new ImmersiveEnchantingCommand());
  }

  /** The mod's display name for a namespace, or the namespace when no such mod is loaded. */
  public static String getModName(String namespace) {
    ModContainer mod = Loader.instance().getIndexedModList().get(namespace);
    return capitalise(mod != null ? mod.getName() : namespace);
  }

  static String capitalise(String name) {
    if (name.isEmpty()) {
      return name;
    }
    return Character.toUpperCase(name.charAt(0)) + name.substring(1);
  }
}
