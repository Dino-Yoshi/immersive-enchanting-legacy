package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasRenderable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

/** The connector lines between the nodes of a branch, drawn once into a texture. */
public class BranchTexture extends CanvasRenderable {

  private static final int WHITE = 0xFFFFFFFF;
  private static final int BLACK = 0xFF000000;
  private static final int TRANSPARENT = 0x00000000;
  private static int textureCount;

  private final NodeBranch branch;
  private final List<Pixel> precomputedPixels = new ArrayList<>();
  private final ResourceLocation textureId;
  private boolean baked;
  private int textureWidth;
  private int textureHeight;

  BranchTexture(NodeBranch branch, Canvas canvas) {
    super(canvas);
    this.branch = branch;
    this.textureId = new ResourceLocation(ImmersiveEnchanting.MODID, "branch/" + textureCount++);
  }

  @Override
  public void render(int mouseX, int mouseY) {
    if (!baked) {
      return;
    }
    boolean focused =
        canvas().screen().tooltipManager().hasActiveTooltip()
            && branch.nodes().contains(canvas().screen().tooltipManager().getActiveTooltipNode());
    int brightness = focused ? Canvas.FULL_BRIGHTNESS : canvas().getCurrentBrightness();
    blit(textureId, textureWidth, textureHeight, brightness);
  }

  /** Draws the lines from the centre to the first node, then between each pair of nodes. */
  void calculateNodeConnections() {
    precomputedPixels.clear();
    baked = false;
    if (branch.nodes().isEmpty()) {
      return;
    }
    connectNodeToCenter(branch.nodes().get(0));
    for (int i = 1; i < branch.nodes().size(); i++) {
      connectNodes(branch.nodes().get(i - 1), branch.nodes().get(i));
    }
    bakeTexture();
  }

  private void connectNodeToCenter(Node node) {
    int bx = (int) Math.round(node.canvasX() + node.getScaledLength(Node.WIDTH) / 2.0);
    int by = (int) Math.round(node.canvasY() + node.getScaledLength(Node.HEIGHT) / 2.0);
    makeTexture((int) canvas().getCenter().x, (int) canvas().getCenter().y, bx, by);
  }

  private void connectNodes(Node first, Node second) {
    int ax = (int) Math.round(first.canvasX() + first.getScaledLength(Node.WIDTH) / 2.0);
    int ay = (int) Math.round(first.canvasY() + first.getScaledLength(Node.HEIGHT) / 2.0);
    int bx = (int) Math.round(second.canvasX() + second.getScaledLength(Node.WIDTH) / 2.0);
    int by = (int) Math.round(second.canvasY() + second.getScaledLength(Node.HEIGHT) / 2.0);
    makeTexture(ax, ay, bx, by);
  }

  /** Rasterises a one-pixel line with a one-pixel black outline around its white pixels. */
  private void makeTexture(int x1, int y1, int x2, int y2) {
    Set<Long> whitePixels = new HashSet<>();

    int dx = Math.abs(x2 - x1);
    int dy = Math.abs(y2 - y1);
    int sx = x1 < x2 ? 1 : -1;
    int sy = y1 < y2 ? 1 : -1;
    int err = dx - dy;
    int cx = x1;
    int cy = y1;
    while (true) {
      whitePixels.add(key(cx, cy));
      if (cx == x2 && cy == y2) {
        break;
      }
      int e2 = err * 2;
      if (e2 > -dy) {
        err -= dy;
        cx += sx;
      }
      if (e2 < dx) {
        err += dx;
        cy += sy;
      }
    }

    for (long p : whitePixels) {
      precomputedPixels.add(new Pixel((int) (p >> 32), (int) p, WHITE));
    }
    for (long p : whitePixels) {
      int px = (int) (p >> 32);
      int py = (int) p;
      addBorder(px - 1, py, whitePixels);
      addBorder(px + 1, py, whitePixels);
      addBorder(px, py - 1, whitePixels);
      addBorder(px, py + 1, whitePixels);
      addBorder(px - 1, py - 1, whitePixels);
      addBorder(px + 1, py - 1, whitePixels);
      addBorder(px - 1, py + 1, whitePixels);
      addBorder(px + 1, py + 1, whitePixels);
    }
  }

  private void addBorder(int x, int y, Set<Long> whitePixels) {
    if (!whitePixels.contains(key(x, y))) {
      precomputedPixels.add(new Pixel(x, y, BLACK));
    }
  }

  private void bakeTexture() {
    if (precomputedPixels.isEmpty()) {
      return;
    }
    int minX = Integer.MAX_VALUE;
    int minY = Integer.MAX_VALUE;
    int maxX = Integer.MIN_VALUE;
    int maxY = Integer.MIN_VALUE;
    for (Pixel p : precomputedPixels) {
      minX = Math.min(minX, p.x);
      minY = Math.min(minY, p.y);
      maxX = Math.max(maxX, p.x);
      maxY = Math.max(maxY, p.y);
    }

    textureWidth = maxX - minX + 1;
    textureHeight = maxY - minY + 1;
    setCanvasPos(minX, minY);

    DynamicTexture texture = new DynamicTexture(textureWidth, textureHeight);
    int[] data = texture.getTextureData();
    Arrays.fill(data, TRANSPARENT);
    for (Pixel p : precomputedPixels) {
      data[(p.y - minY) * textureWidth + (p.x - minX)] = p.color;
    }
    texture.updateDynamicTexture();

    Minecraft.getMinecraft().getTextureManager().deleteTexture(textureId);
    Minecraft.getMinecraft().getTextureManager().loadTexture(textureId, texture);
    baked = true;
  }

  /** Packs two coordinates into one key for a set. */
  private static long key(int x, int y) {
    return (((long) x) << 32) | (y & 0xFFFFFFFFL);
  }
}
