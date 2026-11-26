package com.dinoyoshi.immersiveenchanting.compat.sme;

import com.dinoyoshi.immersiveenchanting.upgrade.TierUpgrade;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeRules;
import com.shultrea.rin.config.ModConfig;
import com.shultrea.rin.config.folders.UpgradeConfig;
import com.shultrea.rin.util.UpgradeRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.enchantment.Enchantment;

/**
 * Reads SME's live upgrade recipes into plain tier upgrades. The only class that imports SME. Both
 * of SME's upgrade switches must be on, or there are no upgrades.
 */
final class SmeRecipeReader {

  private SmeRecipeReader() {}

  static UpgradeRules read() {
    UpgradeConfig config = ModConfig.upgrade;
    if (!config.enableUpgrading || !config.allowTierUpgrades) {
      return UpgradeRules.NONE;
    }
    List<TierUpgrade> upgrades = new ArrayList<>();
    for (UpgradeRecipe recipe : UpgradeRecipe.UPGRADE_RECIPES) {
      Enchantment from = recipe.getInput();
      Enchantment to = recipe.getOutputEnchant();
      if (from == null || to == null) {
        continue;
      }
      int resultLevel = recipe.getOutputLvl(from.getMaxLevel());
      upgrades.add(
          new TierUpgrade(
              from.getRegistryName().toString(), to.getRegistryName().toString(), resultLevel));
    }
    return new UpgradeRules(upgrades);
  }
}
