package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Keyboard;

/** Scenarios for the book tab: its list, the search bar and the filter checkboxes. */
final class BookTabScenarios {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final int TAB_BUTTON_X = 212;
  private static final int TAB_BUTTON_Y = 144;
  private static final int UNLOCKED_X = 146;
  private static final int UNLOCKED_Y = 20;
  private static final int LOCKED_X = 146;
  private static final int LOCKED_Y = 38;
  private static final char BACKSPACE = '\b';

  private BookTabScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("book-tab", BookTabScenarios::bookTab),
        new Scenario("book-tab-search", BookTabScenarios::bookTabSearch),
        new Scenario("book-tab-filter", BookTabScenarios::bookTabFilter));
  }

  /**
   * The tab button switches to the book tab. It lists every enabled enchantment, with Sharpness and
   * Unbreaking unlocked and the rest locked, and the total counts them all.
   */
  private static String bookTab(Harness h) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, 400);
    NodeScenarios.openWithSword(h, table);
    clickScreen(h, TAB_BUTTON_X + 4, TAB_BUTTON_Y + 4);
    h.check(
        h.onClient(() -> screen().isState(ScreenState.BOOKS)),
        "the tab button did not switch to the book tab");

    Set<String> enabled =
        new HashSet<>(h.onClient(() -> CostRegistry.client().enabledEnchantments()));
    List<String> listed = h.onClient(() -> screen().bookTab().listed());
    h.check(new HashSet<>(listed).equals(enabled), "the book tab lists " + listed);
    h.check(listed.size() == enabled.size(), "the total does not count every enchantment");
    Set<String> unlocked = new HashSet<>(Arrays.asList(SHARPNESS, UNBREAKING));
    for (String id : listed) {
      h.check(
          unlocked.contains(id) == offered(h).contains(id),
          id + " is listed as the wrong unlock state");
    }
    h.check(offered(h).equals(unlocked), "the table offers " + offered(h));
    h.screenshot("book-tab");
    EnchantingScenarios.closeScreen(h);
    return "the tab button opens the book tab listing "
        + listed.size()
        + " enchantments, with Sharpness and Unbreaking unlocked";
  }

  /** Typing into the search bar keeps the matching names only, and the E key does not close. */
  private static String bookTabSearch(Harness h) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, 402);
    NodeScenarios.openWithSword(h, table);
    clickScreen(h, TAB_BUTTON_X + 4, TAB_BUTTON_Y + 4);

    typeKey(h, 'e', Keyboard.KEY_E);
    h.check(
        h.onClient(() -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        "typing e closed the table screen");
    h.check(h.onClient(() -> bookQuery()).equals("e"), "the search is " + bookQuery());
    typeKey(h, BACKSPACE, Keyboard.KEY_BACK);
    h.check(h.onClient(() -> bookQuery()).isEmpty(), "backspace left " + bookQuery());

    for (char c : "sharp".toCharArray()) {
      typeKey(h, c, 0);
    }
    h.awaitUntil(
        "the search to leave only sharpness",
        false,
        () -> screen().bookTab().listed().equals(Arrays.asList(SHARPNESS)),
        200);
    h.screenshot("book-tab-search");
    EnchantingScenarios.closeScreen(h);
    return "typing sharp leaves only Sharpness, and typing e does not close the screen";
  }

  /** Unticking the locked filter by a click leaves only the unlocked enchantments. */
  private static String bookTabFilter(Harness h) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, 404);
    NodeScenarios.openWithSword(h, table);
    clickScreen(h, TAB_BUTTON_X + 4, TAB_BUTTON_Y + 4);

    clickScreen(h, LOCKED_X, LOCKED_Y);
    Set<String> unlocked = new HashSet<>(Arrays.asList(SHARPNESS, UNBREAKING));
    h.awaitUntil(
        "only the unlocked enchantments to remain",
        false,
        () -> new HashSet<>(screen().bookTab().listed()).equals(unlocked),
        200);
    h.check(
        h.onClient(() -> screen().bookTab().listed().size() == 2),
        "the total does not count the two unlocked enchantments");
    h.screenshot("book-tab-filter");
    EnchantingScenarios.closeScreen(h);
    return "unticking the locked filter leaves Sharpness and Unbreaking";
  }

  // Clicking and typing, the way a player does.

  private static void clickScreen(Harness h, int dx, int dy) throws Exception {
    h.onClient(
        () -> {
          EnchantingTableScreen screen = screen();
          screen.mouseClicked(screen.originX() + dx, screen.originY() + dy, 0);
          return null;
        });
  }

  private static void typeKey(Harness h, char character, int keyCode) throws Exception {
    h.onClient(
        () -> {
          screen().keyTyped(character, keyCode);
          return null;
        });
  }

  // Observation.

  private static EnchantingTableScreen screen() {
    return (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen;
  }

  private static String bookQuery() {
    return screen().bookTab().query();
  }

  private static Set<String> offered(Harness h) throws Exception {
    return new HashSet<>(
        h.onClient(
            () -> {
              Container menu = Minecraft.getMinecraft().player.openContainer;
              return menu instanceof EnchantingTableMenu
                  ? ((EnchantingTableMenu) menu).getAvailableEnchantments()
                  : Arrays.<String>asList();
            }));
  }
}
