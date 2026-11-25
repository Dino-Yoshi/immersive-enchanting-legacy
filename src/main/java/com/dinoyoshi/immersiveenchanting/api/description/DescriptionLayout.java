package com.dinoyoshi.immersiveenchanting.api.description;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** The rows of a node's description, drawn one under another. */
public class DescriptionLayout {

  private static final int PADDING_HEIGHT = 4;
  private static final int PADDING_WIDTH = 8;

  private final List<DescriptionLine> lines = new ArrayList<>();
  private final int lineSpace;

  /** Extra width for descriptions with item icons. */
  public int widthPadding;

  public DescriptionLayout() {
    lineSpace = Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT;
  }

  /** Inserts a line at lineNumber, padding with empty rows if the layout is shorter. */
  public void insertLine(int lineNumber, DescriptionLine line) {
    while (lines.size() < lineNumber) {
      lines.add(
          new DescriptionLine() {
            @Override
            public void render(int lineX, int lineY, int mouseX, int mouseY) {}
          });
    }
    lines.add(lineNumber, line);
  }

  /** Removes every line. */
  public void clear() {
    lines.clear();
  }

  /** Draws each line below the last, starting at startX, startY. */
  public void render(int startX, int startY, int mouseX, int mouseY) {
    int yOffset = 0;
    for (DescriptionLine line : lines) {
      line.render(startX, startY + yOffset, mouseX, mouseY);
      yOffset += lineSpace;
    }
  }

  /** The height the layout needs, padding included. */
  public int getRenderedHeight() {
    return (lines.size() + 1) * lineSpace + PADDING_HEIGHT;
  }

  /** The width the layout needs, from its longest line. */
  public int getRenderedWidth() {
    return Minecraft.getMinecraft().fontRenderer.getStringWidth(longestText())
        + PADDING_WIDTH
        + widthPadding;
  }

  /** The text of every line, top to bottom, formatting codes included. */
  public List<String> texts() {
    List<String> texts = new ArrayList<>();
    for (DescriptionLine line : lines) {
      texts.add(line.getText());
    }
    return texts;
  }

  private String longestText() {
    String longest = "";
    for (DescriptionLine line : lines) {
      String text = line.getText();
      if (text.length() > longest.length()) {
        longest = text;
      }
    }
    return longest;
  }
}
