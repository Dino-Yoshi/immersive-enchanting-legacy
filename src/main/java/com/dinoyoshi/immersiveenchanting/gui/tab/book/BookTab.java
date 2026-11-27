package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentTextureHelper;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

/** The book tab: the enchantments that exist, with filters, a search bar and a scrollbar. */
public final class BookTab {

  static final int MAX_BOXES_RENDERED = 6;

  private static final int LIST_X = 13;
  private static final int LIST_Y = 6;
  private static final int BOX_HEIGHT = 19;
  private static final int TOTAL_X = 138;
  private static final int TOTAL_OFFSET = 16;

  private final EnchantingTableScreen screen;
  private final List<FilterCheckbox> filterCheckboxes = new ArrayList<>();
  private final Scrollbar scrollbar;
  private final Searchbar searchbar;

  public BookTab(EnchantingTableScreen screen) {
    this.screen = screen;
    filterCheckboxes.add(new FilterCheckbox(this, BookFilters.UNLOCKED, 0));
    filterCheckboxes.add(new FilterCheckbox(this, BookFilters.LOCKED, 1));
    scrollbar = new Scrollbar(this);
    searchbar = new Searchbar(this);
  }

  /** Shows both filters, the top of the list and an empty search, as each time the tab opens. */
  public void init() {
    for (FilterCheckbox checkbox : filterCheckboxes) {
      checkbox.setEnabled(true);
    }
    scrollbar.resetScrollIndex();
    searchbar.clear();
  }

  public void render() {
    List<String> listed = listed();
    for (FilterCheckbox checkbox : filterCheckboxes) {
      checkbox.render();
    }
    int totalY = top() + filterCheckboxes.size() * FilterCheckbox.spacing() + TOTAL_OFFSET;
    String total = I18n.format("immersiveenchanting.label.total_enchantments", listed.size());
    Minecraft.getMinecraft()
        .fontRenderer
        .drawStringWithShadow(total, left() + TOTAL_X, totalY, 0xFFFFFF);

    int y = top() + LIST_Y;
    for (int i = 0; i < MAX_BOXES_RENDERED; i++) {
      int index = scrollbar.scrollIndex() + i;
      String id = index < listed.size() ? listed.get(index) : null;
      new EnchantmentBox(this, id).render(left() + LIST_X, y);
      y += BOX_HEIGHT;
    }
    scrollbar.render(listed.size());
    searchbar.render();
  }

  /** Routes a click to the scrollbar or a filter, and returns whether either took it. */
  public boolean onMouseClick(int mouseX, int mouseY) {
    if (scrollbar.onClick(mouseX, mouseY)) {
      return true;
    }
    for (FilterCheckbox checkbox : filterCheckboxes) {
      if (checkbox.onClick(mouseX, mouseY)) {
        return true;
      }
    }
    return false;
  }

  public boolean onMouseDrag(int mouseY) {
    return scrollbar.onDrag(mouseY, listed().size());
  }

  public void onMouseRelease() {
    scrollbar.onRelease();
  }

  public void onMouseScrolled(int notches) {
    scrollbar.onScroll(notches, listed().size());
  }

  /** Backspace edits the search, and printable characters are typed into it. */
  public void onKeyTyped(char typedChar, int keyCode) {
    if (keyCode == Keyboard.KEY_BACK) {
      searchbar.backspace();
    } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
      searchbar.type(typedChar);
    }
  }

  public String query() {
    return searchbar.query();
  }

  /** The enchantments the tab lists now, after the filters and the search. */
  public List<String> listed() {
    Set<BookFilters> filters = EnumSet.noneOf(BookFilters.class);
    for (FilterCheckbox checkbox : filterCheckboxes) {
      if (checkbox.isEnabled()) {
        filters.add(checkbox.filter());
      }
    }
    return BookListing.listed(
        screen.getMenu().getAvailableEnchantments(),
        CostRegistry.client().enabledEnchantments(),
        filters,
        searchbar.query(),
        this::displayName);
  }

  /** The picture for the enchantment at its max level, as the book tab draws it. */
  public ResourceLocation iconOf(String id) {
    ResourceLocation location = new ResourceLocation(id);
    Enchantment enchantment = Enchantment.REGISTRY.getObject(location);
    int maxLevel =
        CostRegistry.client().isRegistered(id)
            ? CostRegistry.client().get(id).levelCosts().maxLevel()
            : enchantment == null ? 1 : enchantment.getMaxLevel();
    return EnchantmentTextureHelper.getTexture(location, maxLevel);
  }

  public boolean isUnlocked(String id) {
    return screen.getMenu().getAvailableEnchantments().contains(id);
  }

  String displayName(String id) {
    Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(id));
    return enchantment == null ? id : I18n.format(enchantment.getName());
  }

  int left() {
    return screen.originX();
  }

  int top() {
    return screen.originY();
  }

  Scrollbar scrollbar() {
    return scrollbar;
  }
}
