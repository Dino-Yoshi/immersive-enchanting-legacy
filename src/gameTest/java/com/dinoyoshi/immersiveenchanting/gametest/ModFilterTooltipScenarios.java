package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;

/** Scenarios for the tooltips and hover sounds of the mod filter nodes shown while Tab is held. */
final class ModFilterTooltipScenarios {

  private static final String MINECRAFT_FILTER = "immersiveenchanting:mod_filter/minecraft";
  private static final String ALL_FILTER = "immersiveenchanting:mod_filter/all";
  private static final String DISPENSE = "minecraft:block.dispenser.dispense";
  private static final String FORMATTING = "§[0-9a-fk-or]";
  private static final int SETTLE_TICKS = 10;

  private ModFilterTooltipScenarios() {}

  static List<Scenario> all() {
    return Scenario.inLaunch(
        Scenario.Launch.SME_STABLE,
        Arrays.asList(
            new Scenario("filter-tooltip-text", ModFilterTooltipScenarios::tooltipText),
            new Scenario("filter-tooltip-unlockable", ModFilterTooltipScenarios::tooltipUnlockable),
            new Scenario("filter-hover-sound", ModFilterTooltipScenarios::hoverSound)));
  }

  /**
   * Hovering Minecraft's filter says what a click does, and the active All filter says it is
   * showing every mod, in light purple. Neither shows the enchantment cost or its load error.
   */
  private static String tooltipText(Harness h) throws Exception {
    BlockPos table = ModFilterScenarios.placeTable(h, 480);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      showFilters(h);

      Hover minecraft = hover(h, MINECRAFT_FILTER);
      h.check(
          MINECRAFT_FILTER.equals(minecraft.tooltipBranch),
          "hovering the Minecraft filter did not open its tooltip (tooltip: "
              + minecraft.tooltipBranch
              + ")");
      h.check(
          "Click to show Minecraft enchantments".equals(join(minecraft.lines)),
          "the Minecraft filter reads \"" + join(minecraft.lines) + "\"");

      Hover all = hover(h, ALL_FILTER);
      h.check(
          ALL_FILTER.equals(all.tooltipBranch),
          "hovering the All filter did not open its tooltip (tooltip: " + all.tooltipBranch + ")");
      h.check(
          "Showing All enchantments".equals(join(all.lines)),
          "the All filter reads \"" + join(all.lines) + "\"");
      h.check(
          all.rawLines.size() == 1
              && all.rawLines.get(0).startsWith(TextFormatting.LIGHT_PURPLE.toString()),
          "the All filter line is not light purple: " + all.rawLines);
    } finally {
      ModFilterScenarios.cleanUp(h);
    }
    return "a mod filter says what a click does, and All says it is showing every mod";
  }

  /**
   * A right click on an open filter tooltip, as the lock scenario does it, leaves it unlocked. The
   * pointer is moved onto the node the way a player does, and the click and the lock check share
   * one client task, so no frame clears the tooltip between them.
   */
  private static String tooltipUnlockable(Harness h) throws Exception {
    BlockPos table = ModFilterScenarios.placeTable(h, 500);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      showFilters(h);

      Hover minecraft = hover(h, MINECRAFT_FILTER);
      h.pointAt(minecraft.mouseX, minecraft.mouseY);
      h.awaitUntil(
          "the Minecraft filter tooltip",
          false,
          () -> {
            NodeTooltip tooltip = screen().tooltipManager().getActiveTooltip();
            return tooltip != null && MINECRAFT_FILTER.equals(tooltip.node().branchId());
          },
          200);

      boolean[] clicked =
          h.onClient(
              () -> {
                boolean open = screen().tooltipManager().hasActiveTooltip();
                screen().mouseClicked(minecraft.mouseX, minecraft.mouseY, 1);
                return new boolean[] {open, screen().tooltipManager().isTooltipLocked()};
              });
      h.check(clicked[0], "the Minecraft filter tooltip was not open for the click");
      h.check(!clicked[1], "a right click locked the filter tooltip");
    } finally {
      ModFilterScenarios.cleanUp(h);
    }
    return "a right click does not lock a filter tooltip";
  }

  /**
   * Hovering a filter node plays the dispenser sound at volume 0.5, with a random pitch from 0 up
   * to 2, in place of the node's own sound.
   */
  private static String hoverSound(Harness h) throws Exception {
    BlockPos table = ModFilterScenarios.placeTable(h, 520);
    ModFilterScenarios.openWithTool(h, table, "minecraft:diamond_sword", Items.DIAMOND_SWORD);
    try {
      showFilters(h);

      for (String branch : Arrays.asList(MINECRAFT_FILTER, ALL_FILTER)) {
        Hover hover = hover(h, branch);
        List<SoundRecorder.Played> dispenses = new ArrayList<>();
        for (SoundRecorder.Played sound : hover.sounds) {
          if (sound.name.equals(DISPENSE)) {
            dispenses.add(sound);
          }
        }
        h.check(
            dispenses.size() == 1,
            "hovering " + branch + " played " + dispenses.size() + " dispenser sounds");
        SoundRecorder.Played sound = dispenses.get(0);
        h.check(sound.volume == 0.5F, "the filter sound is at volume " + sound.volume);
        h.check(
            sound.pitch >= 0F && sound.pitch < 2F,
            "the filter sound is at pitch " + sound.pitch + ", not within [0, 2)");
      }
    } finally {
      ModFilterScenarios.cleanUp(h);
    }
    return "hovering a filter node plays the dispenser sound at volume 0.5 and a pitch below 2";
  }

  // Setup.

  /** Holds Tab until the mod filters are on screen and the nodes have settled. */
  private static void showFilters(Harness h) throws Exception {
    ModFilterScenarios.holdTab(h, true);
    ModFilterScenarios.awaitDisplay(h, EnchantingTab.Display.MOD_FILTERS);
    h.awaitTicks(SETTLE_TICKS);
  }

  // Observation.

  private static EnchantingTableScreen screen() {
    return Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen
        ? (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen
        : null;
  }

  private static String join(List<String> lines) {
    return String.join(" ", lines);
  }

  /**
   * Moves the mouse over a filter's node, draws the screen as a hover does, and reads the tooltip
   * and the sounds in the same client task, as the node scenarios do.
   */
  private static Hover hover(Harness h, String branch) throws Exception {
    return h.onClient(
        () -> {
          EnchantingTableScreen screen = screen();
          Node node = firstNode(branch);
          int x = (int) screen.canvas().canvasToScreen(node.canvasX() + Node.WIDTH / 2f, 0).x;
          int y = (int) screen.canvas().canvasToScreen(0, node.canvasY() + Node.HEIGHT / 2f).y;
          // A frame with the mouse away first, so a tooltip left from an earlier hover closes.
          SoundRecorder.clear();
          screen.drawScreen(0, 0, 0F);
          screen.drawScreen(x, y, 0F);
          Hover hover = new Hover(x, y);
          hover.sounds = SoundRecorder.heard();
          NodeTooltip tooltip = screen.tooltipManager().getActiveTooltip();
          if (tooltip != null) {
            hover.tooltipBranch = tooltip.node().branchId();
            hover.rawLines = tooltip.description().getDescriptionLayout().texts();
            for (String line : hover.rawLines) {
              hover.lines.add(line.replaceAll(FORMATTING, ""));
            }
          }
          return hover;
        });
  }

  private static Node firstNode(String branch) {
    for (Node node : screen().enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(branch)) {
        return node;
      }
    }
    throw new IllegalStateException("no node on the " + branch + " branch");
  }

  /** What a filter's tooltip showed after a hover, and the sounds the hover started. */
  private static final class Hover {
    final int mouseX;
    final int mouseY;
    String tooltipBranch;
    List<String> rawLines = new ArrayList<>();
    List<String> lines = new ArrayList<>();
    List<SoundRecorder.Played> sounds = new ArrayList<>();

    Hover(int mouseX, int mouseY) {
      this.mouseX = mouseX;
      this.mouseY = mouseY;
    }
  }
}
