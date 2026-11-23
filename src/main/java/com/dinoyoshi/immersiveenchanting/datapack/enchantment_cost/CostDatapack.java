package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.oredict.OreDictionary;

/** Loads the cost registry from the jar and the config folder when a server starts. */
public final class CostDatapack {

  private static final String OVERRIDE_FOLDER = "immersiveenchanting/enchantment_costs";

  private CostDatapack() {}

  public static void reload() {
    Map<String, String> defaults;
    try {
      defaults = CostDefaults.read();
    } catch (IOException e) {
      ImmersiveEnchanting.LOGGER.error("The default cost files could not be read", e);
      defaults = new HashMap<>();
    }
    File overrides = new File(Loader.instance().getConfigDir(), OVERRIDE_FOLDER);
    CostRegistry registry =
        CostRegistry.load(defaults, overrides.toPath(), new ForgeItems(), enchantmentIds());
    CostRegistry.setServer(registry);
    for (String problem : registry.problems()) {
      ImmersiveEnchanting.LOGGER.error(problem);
    }
    ImmersiveEnchanting.LOGGER.info("Loaded {} cost files", defaults.size());
  }

  private static List<String> enchantmentIds() {
    List<String> ids = new ArrayList<>();
    for (ResourceLocation key : Enchantment.REGISTRY.getKeys()) {
      ids.add(key.toString());
    }
    return ids;
  }

  /** Looks items up in the 1.12.2 registry and the ore dictionary. */
  private static final class ForgeItems implements ItemLookup {

    @Override
    public boolean hasItem(String id) {
      return Item.REGISTRY.containsKey(new ResourceLocation(id));
    }

    @Override
    public boolean hasOreName(String name) {
      return OreDictionary.doesOreNameExist(name);
    }
  }
}
