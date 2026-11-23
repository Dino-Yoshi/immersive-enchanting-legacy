package com.dinoyoshi.immersiveenchanting.util;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.Payer;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.StackView;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Pays enchanting costs from item stacks and a player, using the server's cost registry. */
public final class CostHelper {

  private CostHelper() {}

  public static boolean tryConsumeValidCostAndFuel(
      String costId, int level, ItemStack cost, ItemStack fuel, EntityPlayer player) {
    return CostRegistry.server().pay(costId, level, view(cost), view(fuel), payer(player));
  }

  /**
   * Whether a stack is an enchanting fuel at any level. The client asks its copy of the registry,
   * the server its own. Nothing is fuel without a registry.
   */
  public static boolean isEnchantingFuel(ItemStack stack, boolean clientSide) {
    CostRegistry registry = clientSide ? CostRegistry.client() : CostRegistry.server();
    return registry.isEnchantingFuel(view(stack));
  }

  private static StackView view(final ItemStack stack) {
    return new StackView() {
      @Override
      public String itemId() {
        return Item.REGISTRY.getNameForObject(stack.getItem()).toString();
      }

      @Override
      public int meta() {
        return stack.getMetadata();
      }

      @Override
      public int count() {
        return stack.getCount();
      }

      @Override
      public boolean isOre(String oreName) {
        for (ItemStack ore : OreDictionary.getOres(oreName, false)) {
          if (OreDictionary.itemMatches(ore, stack, false)) {
            return true;
          }
        }
        return false;
      }

      @Override
      public void shrink(int amount) {
        stack.shrink(amount);
      }
    };
  }

  private static Payer payer(final EntityPlayer player) {
    return new Payer() {
      @Override
      public boolean creative() {
        return player.capabilities.isCreativeMode;
      }

      @Override
      public int experienceLevel() {
        return player.experienceLevel;
      }

      @Override
      public void addExperienceLevels(int amount) {
        player.addExperienceLevel(amount);
      }
    };
  }
}
