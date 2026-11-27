package com.dinoyoshi.immersiveenchanting.item;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A book that holds one enchantment. Replicated books carry a flag in their NBT. */
final class AncientBook extends Item {

  AncientBook() {
    setRegistryName(ImmersiveEnchanting.MODID, "ancient_book");
    setTranslationKey(ImmersiveEnchanting.MODID + ".ancient_book");
    setMaxStackSize(16);
    setCreativeTab(ModCreativeTab.ENCHANTING);
  }

  @Override
  public EnumRarity getRarity(ItemStack stack) {
    return EnumRarity.UNCOMMON;
  }

  @Override
  public boolean hasEffect(ItemStack stack) {
    return true;
  }

  @Override
  @SideOnly(Side.CLIENT)
  public void addInformation(
      ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
    Enchantment enchantment = EnchantmentUtil.getStoredEnchantment(stack);
    if (enchantment != null) {
      tooltip.add(
          TextFormatting.GOLD
              + I18n.format("item.immersiveenchanting.ancient_book.desc.enchantment")
              + " "
              + I18n.format(enchantment.getName()));
      if (ClientConfig.showAddedByTooltip) {
        String modName =
            ImmersiveEnchanting.getModName(enchantment.getRegistryName().getNamespace());
        tooltip.add(
            TextFormatting.BLUE
                + I18n.format(
                    "item.immersiveenchanting.ancient_book.desc.enchantment_added_by", modName));
      }
    }
    if (EnchantmentUtil.isReplicated(stack)) {
      tooltip.add(
          TextFormatting.GRAY
              + I18n.format("item.immersiveenchanting.ancient_book.desc.replicated"));
    }
    AncientBookTooltip.addUses(stack, tooltip);
  }
}
