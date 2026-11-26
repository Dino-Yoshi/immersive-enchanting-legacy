package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Keeps the item stacks whose tooltips the client draws, so a scenario can read what a hover
 * showed.
 */
final class ItemTooltipRecorder {

  private static final List<ItemStack> DRAWN = new CopyOnWriteArrayList<>();

  @SubscribeEvent
  public void onTooltip(RenderTooltipEvent.Pre event) {
    if (!event.getStack().isEmpty()) {
      DRAWN.add(event.getStack());
    }
  }

  static void clear() {
    DRAWN.clear();
  }

  /** The stacks whose tooltips were drawn since the last clear, in order. */
  static List<ItemStack> stacks() {
    return new ArrayList<>(DRAWN);
  }
}
