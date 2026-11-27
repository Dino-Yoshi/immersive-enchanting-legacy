package com.dinoyoshi.immersiveenchanting.item;

import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.item.AncientBookUses.Line;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Adds the Shift lines to an Ancient Book's tooltip. */
@SideOnly(Side.CLIENT)
public final class AncientBookTooltip {

  private static final BooleanSupplier KEYBOARD_SHIFT = GuiScreen::isShiftKeyDown;

  private static BooleanSupplier shiftKeyReader = KEYBOARD_SHIFT;

  private AncientBookTooltip() {}

  /**
   * Replaces the reader that says whether Shift is held. Game tests replace it to hold Shift; null
   * restores the keyboard.
   */
  public static void setShiftKeyReader(@Nullable BooleanSupplier reader) {
    shiftKeyReader = reader == null ? KEYBOARD_SHIFT : reader;
  }

  static void addUses(ItemStack stack, List<String> tooltip) {
    for (Line line :
        AncientBookUses.lines(
            shiftKeyReader.getAsBoolean(),
            EnchantmentUtil.isReplicated(stack),
            CostRegistry.client().isShown(CostRegistry.TRANSMUTE),
            ServerSettings.client().areAncientBooksRequired())) {
      tooltip.add(line.color + I18n.format(line.key));
    }
  }
}
