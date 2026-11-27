package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;

/** Scenario for the controls hint: its states, its lines, and the click it swallows. */
final class ControlsHintScenarios {

  private static final List<String> LINES =
      Arrays.asList(
          "Controls",
          "Drag: move the view",
          "Scroll: zoom",
          "Hold Tab: filter by mod",
          "Click a node: enchant item");

  private ControlsHintScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(new Scenario("controls-hint", ControlsHintScenarios::controlsHint));
  }

  /**
   * The "?" shows on the enchanting tab, even with an empty table, and lists the five controls on
   * hover. Panning and zooming leave it in place, a click on it does nothing, and it is gone on the
   * book tab.
   */
  private static String controlsHint(Harness h) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, 420);

    EnchantingScenarios.openTable(h, table);
    h.check(
        h.onClient(() -> screen().controlsHint().isShown()),
        "the hint is not shown on an empty table");
    EnchantingScenarios.closeScreen(h);

    NodeScenarios.openWithSword(h, table);
    NodeScenarios.awaitNodes(h);
    int x = h.onClient(() -> screen().controlsHint().left()) + 6;
    int y = h.onClient(() -> screen().controlsHint().top()) + 6;

    List<String> lines = h.onClient(() -> stripped(screen().controlsHint().tooltipLines(x, y)));
    h.check(LINES.equals(lines), "the hint lists " + lines);
    h.check(
        h.onClient(() -> screen().controlsHint().tooltipLines(x, y).get(0).startsWith("§d")),
        "the title is not light purple");
    h.check(
        h.onClient(() -> screen().controlsHint().tooltipLines(0, 0).isEmpty()),
        "the hint lists lines away from the button");

    int left = h.onClient(() -> screen().controlsHint().left());
    int top = h.onClient(() -> screen().controlsHint().top());
    h.onClient(
        () -> {
          screen().camera().setZoom(1.5F);
          return null;
        });
    h.check(
        h.onClient(
            () -> screen().controlsHint().left() == left && screen().controlsHint().top() == top),
        "zooming moved the hint");
    h.onClient(
        () -> {
          screen().camera().setZoom(1F);
          return null;
        });

    NodeScenarios.screenshotWithHover(h, "controls-hint", x, y);

    List<Boolean> afterClick =
        h.onClient(
            () -> {
              EnchantingTableScreen screen = screen();
              screen.mouseClicked(x, y, 0);
              boolean enchanting = screen.isState(ScreenState.ENCHANTING);
              boolean dragging = screen.camera().isDragging();
              boolean locked = screen.tooltipManager().isTooltipLocked();
              screen.mouseReleased(x, y, 0);
              return Arrays.asList(enchanting, !dragging, !locked);
            });
    h.check(afterClick.get(0), "the click on the hint switched the tab");
    h.check(afterClick.get(1), "the click on the hint started a camera drag");
    h.check(afterClick.get(2), "the click on the hint locked a tooltip");

    h.onClient(
        () -> {
          screen().toggleTab();
          return null;
        });
    h.check(
        h.onClient(
            () ->
                !screen().controlsHint().isShown()
                    && !screen().controlsHint().contains(x, y)
                    && screen().controlsHint().tooltipLines(x, y).isEmpty()),
        "the hint is still shown on the book tab");
    h.onClient(
        () -> {
          screen().toggleTab();
          return null;
        });

    EnchantingScenarios.closeScreen(h);
    return "the hint lists the five controls on the enchanting tab, stays put, swallows a click and"
        + " is hidden on the book tab";
  }

  private static List<String> stripped(List<String> lines) {
    List<String> plain = new ArrayList<>();
    for (String line : lines) {
      plain.add(line.replaceAll("§[0-9a-fk-or]", ""));
    }
    return plain;
  }

  private static EnchantingTableScreen screen() {
    return (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen;
  }
}
