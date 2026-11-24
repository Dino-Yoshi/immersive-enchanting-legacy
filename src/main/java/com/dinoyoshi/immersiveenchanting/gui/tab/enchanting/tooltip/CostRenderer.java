package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip;

import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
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
 * <p>Every item of every option is a step of the carousel, which moves on every item carousel speed
 * interval.
 */
public class CostRenderer {

  private List<RenderedCost> renderedCosts = new ArrayList<>();
  private List<RenderedCost> renderedFuelCosts = new ArrayList<>();

  /**
   * Loads the cost and fuel for an enchantment at a level. Call when the tooltip's node changes.
   */
  public void setCostToRender(String id, int level) {
    CostRegistry registry = CostRegistry.client();
    renderedCosts = options(registry.get(id).levelCosts().getLevel(level));
    renderedFuelCosts =
        options(registry.get(CostRegistry.ENCHANTING_FUELS).levelCosts().getLevel(level));
  }

  /** The item the cost shows right now, or null when the cost has no options. */
  public RenderedCost getCurrentRenderedCost() {
    return current(renderedCosts);
  }

  public RenderedCost getCurrentRenderedFuel() {
    return current(renderedFuelCosts);
  }

  /** Every item the cost cycles through, in order. */
  public List<RenderedCost> renderedCostOptions() {
    return renderedCosts;
  }

  /** Every item the fuel cycles through, in order. */
  public List<RenderedCost> renderedFuelOptions() {
    return renderedFuelCosts;
  }

  private static RenderedCost current(List<RenderedCost> options) {
    int index =
        Carousel.index(
            options.size(),
            Math.max(1, ClientConfig.itemCarouselSpeed),
            System.currentTimeMillis());
    return index < 0 ? null : options.get(index);
  }

  private static List<RenderedCost> options(CostHolder holder) {
    List<RenderedCost> entries = new ArrayList<>();
    for (Cost cost : holder.costs()) {
      for (ItemStack stack : stacks(cost.itemCost())) {
        entries.add(new RenderedCost(stack, cost.xpLevels()));
      }
    }
    return entries;
  }

  /** One stack per item of an option, or per ore dictionary entry for a tag. */
  private static List<ItemStack> stacks(ItemCost itemCost) {
    List<ItemStack> stacks = new ArrayList<>();
    if (itemCost.tag() != null) {
      for (ItemStack ore : OreDictionary.getOres(itemCost.tag(), false)) {
        stacks.add(sized(ore, itemCost.count()));
      }
    } else {
      for (int i = 0; i < itemCost.items().size(); i++) {
        Item item = Item.REGISTRY.getObject(new ResourceLocation(itemCost.items().get(i)));
        if (item != null) {
          stacks.add(new ItemStack(item, itemCost.count(), itemCost.metas().get(i)));
        }
      }
    }
    if (stacks.isEmpty()) {
      stacks.add(ItemStack.EMPTY);
    }
    return stacks;
  }

  private static ItemStack sized(ItemStack stack, int count) {
    ItemStack copy = stack.copy();
    copy.setCount(count);
    return copy;
  }
}
