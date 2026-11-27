package com.dinoyoshi.immersiveenchanting.villager;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

/**
 * Stands in for the librarian's vanilla enchanted book trade while disableEnchantedBookTrades is
 * on. The option is read each time a trade is generated, so level-up offers follow it too, and
 * offers that already exist are never touched.
 *
 * <p>The swap is one of the mod's two reflective steps (the other is PackRuleReader). Forge keeps
 * the trade lists in the private field VillagerRegistry.VillagerCareer.trades and the careers in
 * the private field VillagerProfession.careers. Both names are checked against
 * forge-1.12.2-14.23.5.2847, the version this build runs on. If a Forge update renames them,
 * install logs once and leaves the vanilla trades in place.
 */
public final class EnchantedBookTradeGate implements EntityVillager.ITradeList {

  private static final ResourceLocation LIBRARIAN = new ResourceLocation("minecraft:librarian");

  private final EntityVillager.ITradeList vanilla;

  private EnchantedBookTradeGate(EntityVillager.ITradeList vanilla) {
    this.vanilla = vanilla;
  }

  @Override
  public void addMerchantRecipe(IMerchant merchant, MerchantRecipeList offers, Random random) {
    if (!ServerConfig.villagers.disableEnchantedBookTrades) {
      vanilla.addMerchantRecipe(merchant, offers, random);
    }
  }

  /** Replaces the vanilla librarian enchanted book trades with gates. Safe to call twice. */
  public static void install() {
    try {
      VillagerRegistry.VillagerProfession librarian =
          ForgeRegistries.VILLAGER_PROFESSIONS.getValue(LIBRARIAN);
      if (librarian == null) {
        throw new IllegalStateException("no librarian profession");
      }
      for (VillagerRegistry.VillagerCareer career : careers(librarian)) {
        for (List<EntityVillager.ITradeList> level : levels(career)) {
          wrap(level);
        }
      }
    } catch (ReflectiveOperationException | RuntimeException e) {
      ImmersiveEnchanting.LOGGER.warn(
          "Could not gate the librarian enchanted book trades, so vanilla trades stay: {}",
          e.toString());
    }
  }

  private static void wrap(List<EntityVillager.ITradeList> level) {
    for (int i = 0; i < level.size(); i++) {
      EntityVillager.ITradeList trade = level.get(i);
      if (trade.getClass() == EntityVillager.ListEnchantedBookForEmeralds.class) {
        level.set(i, new EnchantedBookTradeGate(trade));
      }
    }
  }

  @SuppressWarnings("unchecked")
  private static List<VillagerRegistry.VillagerCareer> careers(
      VillagerRegistry.VillagerProfession profession) throws ReflectiveOperationException {
    return (List<VillagerRegistry.VillagerCareer>) field(profession, "careers").get(profession);
  }

  @SuppressWarnings("unchecked")
  private static List<List<EntityVillager.ITradeList>> levels(
      VillagerRegistry.VillagerCareer career) throws ReflectiveOperationException {
    return (List<List<EntityVillager.ITradeList>>) field(career, "trades").get(career);
  }

  private static Field field(Object owner, String name) throws NoSuchFieldException {
    Field field = owner.getClass().getDeclaredField(name);
    field.setAccessible(true);
    return field;
  }
}
