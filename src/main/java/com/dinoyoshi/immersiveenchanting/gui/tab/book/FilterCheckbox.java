package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;

/** A checkbox that shows or hides one group of enchantments in the book tab. */
final class FilterCheckbox {

  private static final int X = 138;
  private static final int SPACING = 18;
  private static final int LABEL_OFFSET = 20;

  private final BookTab tab;
  private final BookFilters filter;
  private final int index;
  private boolean enabled = true;

  FilterCheckbox(BookTab tab, BookFilters filter, int index) {
    this.tab = tab;
    this.filter = filter;
    this.index = index;
  }

  BookFilters filter() {
    return filter;
  }

  boolean isEnabled() {
    return enabled;
  }

  void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  static int spacing() {
    return SPACING;
  }

  void render() {
    int x = tab.left() + X;
    int y = y();
    (enabled ? Sprite.CHECKBOX_ON : Sprite.CHECKBOX_OFF).draw(x, y);
    Minecraft.getMinecraft()
        .fontRenderer
        .drawStringWithShadow(I18n.format(filter.key()), x + LABEL_OFFSET, y, 0xFFFFFF);
  }

  /** Toggles the box when the click lands on it, and returns whether it did. */
  boolean onClick(int mouseX, int mouseY) {
    if (!isOver(mouseX, mouseY)) {
      return false;
    }
    Minecraft.getMinecraft()
        .getSoundHandler()
        .playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    enabled = !enabled;
    tab.scrollbar().resetScrollIndex();
    return true;
  }

  private boolean isOver(int mouseX, int mouseY) {
    int x = tab.left() + X;
    int y = y();
    return mouseX >= x
        && mouseX < x + Sprite.CHECKBOX_ON.width()
        && mouseY >= y
        && mouseY < y + Sprite.CHECKBOX_ON.height();
  }

  private int y() {
    return tab.top() + 12 + index * SPACING;
  }
}
