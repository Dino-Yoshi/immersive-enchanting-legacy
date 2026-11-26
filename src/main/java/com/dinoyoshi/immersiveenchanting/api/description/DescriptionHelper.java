package com.dinoyoshi.immersiveenchanting.api.description;

import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.FuelsLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.LevelsLine;
import com.dinoyoshi.immersiveenchanting.api.description.internal.lines.MaterialsLine;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.NodeTooltip;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

/** Text and cost lines for node descriptions. */
public final class DescriptionHelper {

  public static final int DEFAULT_LINE_WIDTH = 32;

  private static final int TEXT_COLOR = 0xFFFFFF;

  /** The cost rows a description can show, in the order they are drawn. */
  public enum CostLine {
    MATERIALS(2),
    FUELS(2),
    LEVELS(1);

    private final int rows;

    CostLine(int rows) {
      this.rows = rows;
    }

    public int rows() {
      return rows;
    }
  }

  private DescriptionHelper() {}

  public static void text(String text, int x, int y) {
    Minecraft.getMinecraft().fontRenderer.drawString(text, x, y, TEXT_COLOR, true);
  }

  /** Draws text in the galactic alphabet, the alternate font that upstream uses for unknowns. */
  public static void galacticText(String text, int x, int y) {
    Minecraft.getMinecraft().standardGalacticFontRenderer.drawString(text, x, y, TEXT_COLOR, true);
  }

  /**
   * The cost lines a cost needs, in order. An empty material or fuel or zero levels leaves it out.
   */
  static List<CostLine> costLines(boolean materials, boolean fuels, int xpLevels) {
    List<CostLine> lines = new ArrayList<>();
    if (materials) {
      lines.add(CostLine.MATERIALS);
    }
    if (fuels) {
      lines.add(CostLine.FUELS);
    }
    if (xpLevels > 0) {
      lines.add(CostLine.LEVELS);
    }
    return lines;
  }

  /**
   * Inserts the cost lines at the top of the description, or a red error in their place when the
   * client's registry has no usable cost for the node.
   */
  public static void insertCostLines(NodeTooltip tooltip, DescriptionLayout description) {
    insertCostLines(tooltip, description, 0);
  }

  /** Inserts the cost lines from lineStart down, or a red error in their place. */
  public static void insertCostLines(
      NodeTooltip tooltip, DescriptionLayout description, int lineStart) {
    String enchantment = tooltip.node().costId();
    CostRegistry registry = CostRegistry.client();
    if (!registry.isRegistered(enchantment)) {
      lineWrap(
          I18n.format("immersiveenchanting.tooltip.desc.cost_load_error", fileOf(enchantment)),
          DEFAULT_LINE_WIDTH,
          description,
          lineStart);
      return;
    }
    if (!registry.isRegistered(CostRegistry.ENCHANTING_FUELS)) {
      lineWrap(
          I18n.format("immersiveenchanting.tooltip.desc.fuels_load_error"),
          DEFAULT_LINE_WIDTH,
          description,
          lineStart);
      return;
    }
    if (tooltip.screen().enchantmentCostRenderer().getCurrentRenderedCost() == null) {
      lineWrap(
          I18n.format("immersiveenchanting.tooltip.desc.no_cost_data", fileOf(enchantment)),
          DEFAULT_LINE_WIDTH,
          description,
          lineStart);
      return;
    }
    if (tooltip.screen().enchantmentCostRenderer().getCurrentRenderedFuel() == null) {
      lineWrap(
          I18n.format("immersiveenchanting.tooltip.desc.no_fuel_data"),
          DEFAULT_LINE_WIDTH,
          description,
          lineStart);
      return;
    }

    boolean materials =
        !tooltip.screen().enchantmentCostRenderer().getCurrentRenderedCost().stack().isEmpty();
    boolean fuels =
        !tooltip.screen().enchantmentCostRenderer().getCurrentRenderedFuel().stack().isEmpty();
    int xpLevels = tooltip.screen().enchantmentCostRenderer().getCurrentRenderedCost().xpLevels();
    int row = lineStart;
    for (CostLine line : costLines(materials, fuels, xpLevels)) {
      switch (line) {
        case MATERIALS:
          description.insertLine(row, new MaterialsLine(tooltip));
          break;
        case FUELS:
          description.insertLine(row, new FuelsLine(tooltip));
          break;
        default:
          description.insertLine(row, new LevelsLine(tooltip));
          break;
      }
      row += line.rows();
    }
  }

  /**
   * Splits text into word-wrapped chunks of at most lineSize characters and inserts each as a red
   * line, starting at lineStart. Returns the number of lines inserted.
   */
  public static int lineWrap(
      String text, int lineSize, DescriptionLayout description, int lineStart) {
    return lineWrap(text, TextFormatting.RED, lineSize, description, lineStart);
  }

  /** As {@link #lineWrap(String, int, DescriptionLayout, int)}, in the given colour. */
  public static int lineWrap(
      String text,
      TextFormatting colour,
      int lineSize,
      DescriptionLayout description,
      int lineStart) {
    List<String> chunks = wrap(text, lineSize);
    for (int i = 0; i < chunks.size(); i++) {
      final String chunk = colour + chunks.get(i);
      description.insertLine(
          lineStart + i,
          new DescriptionLine() {
            @Override
            public void render(int lineX, int lineY, int mouseX, int mouseY) {
              text(chunk, lineX, lineY);
            }

            @Override
            public String getText() {
              return chunk;
            }
          });
    }
    return chunks.size();
  }

  /** Word-wraps text so that no chunk is longer than width, except for a single long word. */
  public static List<String> wrap(String text, int width) {
    List<String> chunks = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    for (String word : text.trim().split("\\s+")) {
      if (current.length() > 0 && current.length() + 1 + word.length() > width) {
        chunks.add(current.toString());
        current.setLength(0);
      }
      if (current.length() > 0) {
        current.append(' ');
      }
      current.append(word);
    }
    if (current.length() > 0) {
      chunks.add(current.toString());
    }
    return chunks;
  }

  private static String fileOf(String enchantmentId) {
    return enchantmentId.replace(":", "/");
  }
}
