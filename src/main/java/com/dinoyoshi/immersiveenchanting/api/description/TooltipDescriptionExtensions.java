package com.dinoyoshi.immersiveenchanting.api.description;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.description.internal.EnchantLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.ModFilterLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.ReplicateLayoutExtension;
import com.dinoyoshi.immersiveenchanting.api.description.internal.TransmuteLayoutExtension;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The description extensions of the node tooltips, in the order they were registered. */
public final class TooltipDescriptionExtensions {

  private static final List<DescriptionLayoutExtension> EXTENSIONS = new ArrayList<>();

  private TooltipDescriptionExtensions() {}

  /** Adds an extension to the end of the list. */
  public static void register(DescriptionLayoutExtension extension) {
    EXTENSIONS.add(extension);
    ImmersiveEnchanting.LOGGER.debug("Registered description extension {}", extension);
  }

  /**
   * Runs every extension on the layout. One that throws is logged under its class name, and the
   * rest still run.
   */
  public static void apply(NodeTooltip tooltip, DescriptionLayout layout) {
    for (DescriptionLayoutExtension extension : EXTENSIONS) {
      try {
        extension.extendLayout(layout, tooltip);
      } catch (Exception e) {
        ImmersiveEnchanting.LOGGER.error(
            "Tooltip extension failed: {}", extension.getClass().getName(), e);
      }
    }
  }

  /** Clears the layout, then runs every extension on it. */
  public static void rebuild(NodeTooltip tooltip, DescriptionLayout layout) {
    layout.clear();
    apply(tooltip, layout);
  }

  /**
   * Adds the four built-in extensions. Runs first, so they come before any addon's extension, and
   * keeps the built-in line order.
   */
  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void registerInternalTooltipDescriptions(RegisterDescriptionLayoutEvent event) {
    event.register(new EnchantLayoutExtension());
    event.register(new TransmuteLayoutExtension());
    event.register(new ReplicateLayoutExtension());
    event.register(new ModFilterLayoutExtension());
  }

  /** Subscribes the built-in listener to Forge's event bus. Call once on the client. */
  public static void subscribeInternalTooltipDescriptions() {
    MinecraftForge.EVENT_BUS.register(TooltipDescriptionExtensions.class);
  }
}
