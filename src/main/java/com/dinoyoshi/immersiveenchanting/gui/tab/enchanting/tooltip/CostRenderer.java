package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostHolder;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.ItemCost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Looks up the cost and fuel for the node that a tooltip shows, from the client's registry.
 *
 * <p>Each option shows its first item. Cycling through the options is not done yet.
 */
public class CostRenderer {

  private List<RenderedCost> renderedCosts = new ArrayList<>();
  private List<RenderedCost> renderedFuelCosts = new ArrayList<>();

  /**
   * Loads the cost and fuel for an enchantment at a level. Call when the tooltip's node changes.
   */
  public void setCostToRender(String id, int level) {
    CostRegistry registry = CostRegistry.client();
    renderedCosts = firstItems(registry.get(id).levelCosts().getLevel(level));
    renderedFuelCosts =
        firstItems(registry.get(CostRegistry.ENCHANTING_FUELS).levelCosts().getLevel(level));
  }

  /** The first option's item, or null when the cost has no options. */
  public RenderedCost getCurrentRenderedCost() {
    return renderedCosts.isEmpty() ? null : renderedCosts.get(0);
  }

  public RenderedCost getCurrentRenderedFuel() {
    return renderedFuelCosts.isEmpty() ? null : renderedFuelCosts.get(0);
  }

  private static List<RenderedCost> firstItems(CostHolder holder) {
    List<RenderedCost> entries = new ArrayList<>();
    for (Cost cost : holder.costs()) {
      entries.add(new RenderedCost(firstStack(cost.itemCost()), cost.xpLevels()));
    }
    return entries;
  }

  private static ItemStack firstStack(ItemCost itemCost) {
    if (itemCost.tag() != null) {
      List<ItemStack> ores = OreDictionary.getOres(itemCost.tag(), false);
      return ores.isEmpty() ? ItemStack.EMPTY : sized(ores.get(0), itemCost.count());
    }
    if (itemCost.items().isEmpty()) {
      return ItemStack.EMPTY;
    }
    Item item = Item.REGISTRY.getObject(new ResourceLocation(itemCost.items().get(0)));
    if (item == null) {
      return ItemStack.EMPTY;
    }
    return new ItemStack(item, itemCost.count(), itemCost.metas().get(0));
  }

  private static ItemStack sized(ItemStack stack, int count) {
    ItemStack copy = stack.copy();
    copy.setCount(count);
    return copy;
  }
}
