package com.dinoyoshi.immersiveenchanting.gui;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.canvas.CanvasCamera;
import com.dinoyoshi.immersiveenchanting.gui.core.ScreenState;
import com.dinoyoshi.immersiveenchanting.gui.core.Sprite;
import com.dinoyoshi.immersiveenchanting.gui.tab.TabButton;
import com.dinoyoshi.immersiveenchanting.gui.tab.book.BookTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.BranchManager;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.CostRenderer;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.tooltip.TooltipManager;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.FxHelper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/** The enchanting table's screen: the canvas with the enchanting tab, the book tab and the tabs. */
public final class EnchantingTableScreen extends GuiContainer {

  private static final int IMAGE_SIZE = 256;
  private static final int VIEWPORT_INSET = 4;
  private static final int WHEEL_NOTCH = 120;
  private static final float TOOLTIP_Z = 300F;
  private static final BooleanSupplier KEYBOARD_TAB = () -> Keyboard.isKeyDown(Keyboard.KEY_TAB);

  private static BooleanSupplier tabKeyReader = KEYBOARD_TAB;

  private final EnchantingTableMenu menu;
  private final Canvas canvas;
  private final EnchantingTab enchantingTab;
  private final BookTab bookTab;
  private final TabButton tabButton;
  private final CostRenderer enchantmentCostRenderer;
  private final TooltipManager tooltipManager;
  private final ControlsHint controlsHint = new ControlsHint(this);
  private CanvasCamera camera;
  private ScreenState state = ScreenState.ENCHANTING;
  private ItemStack lastTool = ItemStack.EMPTY;
  private List<String> lastAvailable = Collections.emptyList();

  public EnchantingTableScreen(EnchantingTableMenu menu) {
    super(menu);
    this.menu = menu;
    this.xSize = IMAGE_SIZE;
    this.ySize = IMAGE_SIZE;
    this.canvas = new Canvas(this);
    this.enchantingTab = new EnchantingTab(this);
    this.bookTab = new BookTab(this);
    this.tabButton = new TabButton(this);
    this.enchantmentCostRenderer = new CostRenderer();
    this.tooltipManager = new TooltipManager(this);
  }

  /**
   * Replaces the reader that says whether Tab is held, once per tick. Game tests replace it to hold
   * Tab; null restores the keyboard.
   */
  public static void setTabKeyReader(@Nullable BooleanSupplier reader) {
    tabKeyReader = reader == null ? KEYBOARD_TAB : reader;
  }

  @Override
  public void initGui() {
    super.initGui();
    camera = new CanvasCamera(this, guiLeft + VIEWPORT_INSET, guiTop + VIEWPORT_INSET);
    // Size the canvas for the tool first, so the camera centres on the final canvas.
    rebuildBranches();
    // A tool already in the table counts as just placed, so the canvas pans and zooms at once.
    camera.setDraggingEnabled(!menu.getToolSlot().getStack().isEmpty());
    camera.centerCameraOnCanvas();
  }

  @Override
  public void updateScreen() {
    super.updateScreen();
    ItemStack tool = menu.getToolSlot().getStack();
    List<String> available = menu.getAvailableEnchantments();
    if (!ItemStack.areItemStacksEqual(tool, lastTool) || !available.equals(lastAvailable)) {
      if (!ItemStack.areItemStacksEqual(tool, lastTool)) {
        enchantingTab.setDisplay(EnchantingTab.Display.ENCHANTMENTS);
        if (!tool.isEmpty()) {
          FxHelper.playToolSlotChanged();
        }
      }
      boolean toolChanged = tool.getItem() != lastTool.getItem();
      rebuildBranches();
      if (toolChanged && camera != null) {
        camera.setDraggingEnabled(!tool.isEmpty());
        resetCamera();
      }
    }
    updateTabDisplay(tool);
  }

  /**
   * Holding Tab on a tool shows the mod filters, and letting go returns to the enchantments. The
   * book tab never switches, and an Ancient Book or an empty slot has no filters to show.
   */
  private void updateTabDisplay(ItemStack tool) {
    if (tabKeyReader.getAsBoolean()) {
      if (state == ScreenState.ENCHANTING
          && enchantingTab.isDisplay(EnchantingTab.Display.ENCHANTMENTS)
          && !tool.isEmpty()
          && tool.getItem() != ModItems.ANCIENT_BOOK) {
        enchantingTab.setDisplay(EnchantingTab.Display.MOD_FILTERS);
        FxHelper.playTabDown();
        rebuildBranches();
        resetCamera();
        tooltipManager.unlockTooltip();
      }
    } else if (enchantingTab.isDisplay(EnchantingTab.Display.MOD_FILTERS)) {
      enchantingTab.setDisplay(EnchantingTab.Display.ENCHANTMENTS);
      FxHelper.playTabUp();
      rebuildBranches();
      resetCamera();
    }
  }

  /** Rebuilds the branches for the tool in the slot, and sizes the canvas to fit them. */
  public void rebuildBranches() {
    ItemStack tool = menu.getToolSlot().getStack();
    lastTool = tool.copy();
    lastAvailable = new ArrayList<>(menu.getAvailableEnchantments());
    enchantingTab.branchManager().buildBranches(tool);
    canvas.setSizeToFitNodes(
        BranchManager.highestLevel(CostRegistry.client()),
        enchantingTab.branchManager().longestBranch());
    enchantingTab.branchManager().positionBranches();
  }

  private void resetCamera() {
    camera.setZoom(1f);
    camera.centerCameraOnCanvas();
  }

  @Override
  protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
    if (camera != null) {
      drawCanvas(mouseX, mouseY);
    }
    Sprite.ENCHANTING_TABLE_GUI.draw(guiLeft, guiTop);
    tabButton.render(mouseX, mouseY);
    controlsHint.render(mouseX, mouseY);
  }

  /**
   * Draws the canvas and its nodes, moved and zoomed by the camera and clipped to the viewport. The
   * book tab is drawn in the same clip, as upstream does, and the table's frame goes over both.
   */
  private void drawCanvas(int mouseX, int mouseY) {
    enableViewportScissor();
    GlStateManager.pushMatrix();
    GlStateManager.translate(camera.VIEWPORT_X, camera.VIEWPORT_Y, 0F);
    GlStateManager.scale(camera.zoom(), camera.zoom(), 1F);
    GlStateManager.translate(-camera.x(), -camera.y(), 0F);
    canvas.render(mouseX, mouseY);
    if (state == ScreenState.ENCHANTING) {
      enchantingTab.render(mouseX, mouseY);
    }
    GlStateManager.popMatrix();
    if (state == ScreenState.BOOKS) {
      bookTab.render();
    }
    GL11.glDisable(GL11.GL_SCISSOR_TEST);
  }

  @Override
  protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
    fontRenderer.drawString(I18n.format("container.inventory"), 16, ySize - 94 - 33, 0x404040);
  }

  @Override
  public void drawScreen(int mouseX, int mouseY, float partialTicks) {
    drawDefaultBackground();
    super.drawScreen(mouseX, mouseY, partialTicks);
    if (state == ScreenState.ENCHANTING) {
      updateTooltips(mouseX, mouseY);
    }
    tabButton.renderTooltip(mouseX, mouseY);
    controlsHint.renderTooltip(mouseX, mouseY);
    if (!tooltipManager.isTooltipLocked()) {
      renderHoveredToolTip(mouseX, mouseY);
    }
  }

  /** Draws the open tooltip, and drops it when no node asked for it this frame. */
  private void updateTooltips(int mouseX, int mouseY) {
    // Lifted above the canvas, so its depth does not hide the tooltip. The container's slots leave
    // item lighting on, which would shade the tooltip, so it is off here as vanilla's tooltips do.
    GlStateManager.pushMatrix();
    GlStateManager.translate(0F, 0F, TOOLTIP_Z);
    RenderHelper.disableStandardItemLighting();
    enchantingTab.renderTooltip(mouseX, mouseY);
    List<Node> rendered = enchantingTab.branchManager().getAllNodes();
    if (tooltipManager.hasActiveTooltip()
        && !rendered.contains(tooltipManager.getActiveTooltipNode())) {
      tooltipManager.clearActiveTooltip();
    }
    if (tooltipManager.hasActiveTooltip()) {
      tooltipManager.getActiveTooltip().render(mouseX, mouseY);
    }
    GlStateManager.popMatrix();
    if (!tooltipManager.isTooltipRequestedThisFrame() && !tooltipManager.isTooltipLocked()) {
      tooltipManager.clearActiveTooltip();
    }
    tooltipManager.resetFrameState();
  }

  @Override
  public void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
    if (tabButton.onClick(mouseX, mouseY)) {
      return;
    }
    if (controlsHint.contains(mouseX, mouseY)) {
      return;
    }
    if (state == ScreenState.BOOKS && bookTab.onMouseClick(mouseX, mouseY)) {
      return;
    }
    if (state == ScreenState.ENCHANTING) {
      if (enchantingTab.onClick(mouseX, mouseY, button)) {
        return;
      }
      if (tooltipManager.hasActiveTooltip()
          && tooltipManager.getActiveTooltip().onMouseClick(mouseX, mouseY, button)) {
        return;
      }
      if (camera.onMouseClick(mouseX, mouseY, button)) {
        return;
      }
    }
    super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
    if (state == ScreenState.BOOKS && bookTab.onMouseDrag(mouseY)) {
      return;
    }
    if (camera != null && camera.onMouseDrag(mouseX, mouseY)) {
      return;
    }
    super.mouseClickMove(mouseX, mouseY, button, timeSinceLastClick);
  }

  @Override
  public void mouseReleased(int mouseX, int mouseY, int button) {
    bookTab.onMouseRelease();
    tooltipManager.resetHold();
    if (camera != null) {
      camera.onMouseRelease();
    }
    super.mouseReleased(mouseX, mouseY, button);
  }

  @Override
  public void handleMouseInput() throws IOException {
    int wheel = Mouse.getEventDWheel();
    if (wheel != 0 && camera != null && state == ScreenState.ENCHANTING) {
      int mouseX = Mouse.getEventX() * width / mc.displayWidth;
      int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
      camera.onMouseScrolled(mouseX, mouseY, wheel / (double) WHEEL_NOTCH);
    } else if (wheel != 0 && state == ScreenState.BOOKS) {
      bookTab.onMouseScrolled(wheel / WHEEL_NOTCH);
    }
    super.handleMouseInput();
  }

  /**
   * In the book tab the search takes every key but Escape, so typing never closes the screen or
   * triggers the inventory key.
   */
  @Override
  public void keyTyped(char typedChar, int keyCode) throws IOException {
    if (state == ScreenState.BOOKS && keyCode != Keyboard.KEY_ESCAPE) {
      bookTab.onKeyTyped(typedChar, keyCode);
      return;
    }
    super.keyTyped(typedChar, keyCode);
  }

  /** Clips the drawing to the viewport. GL's origin is the bottom left, in device pixels. */
  private void enableViewportScissor() {
    ScaledResolution resolution = new ScaledResolution(Minecraft.getMinecraft());
    int scale = resolution.getScaleFactor();
    GL11.glEnable(GL11.GL_SCISSOR_TEST);
    GL11.glScissor(
        camera.VIEWPORT_X * scale,
        mc.displayHeight - (camera.VIEWPORT_Y + camera.VIEWPORT_HEIGHT) * scale,
        camera.VIEWPORT_WIDTH * scale,
        camera.VIEWPORT_HEIGHT * scale);
  }

  public EnchantingTableMenu getMenu() {
    return menu;
  }

  /** The screen's top-left corner on the window. */
  public int originX() {
    return guiLeft;
  }

  public int originY() {
    return guiTop;
  }

  public ScreenState state() {
    return state;
  }

  public boolean isState(ScreenState state) {
    return this.state == state;
  }

  /** Switches between the enchanting tab and the book tab. */
  public void toggleTab() {
    if (state == ScreenState.ENCHANTING) {
      bookTab.init();
      state = ScreenState.BOOKS;
    } else {
      state = ScreenState.ENCHANTING;
    }
  }

  public Canvas canvas() {
    return canvas;
  }

  public CanvasCamera camera() {
    return camera;
  }

  public EnchantingTab enchantingTab() {
    return enchantingTab;
  }

  public BookTab bookTab() {
    return bookTab;
  }

  public CostRenderer enchantmentCostRenderer() {
    return enchantmentCostRenderer;
  }

  public TooltipManager tooltipManager() {
    return tooltipManager;
  }

  public ControlsHint controlsHint() {
    return controlsHint;
  }

  /** Draws an item at x, y with the lighting the GUI uses for items. */
  public void drawItem(ItemStack stack, int x, int y) {
    RenderHelper.enableGUIStandardItemLighting();
    Minecraft.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
    RenderHelper.disableStandardItemLighting();
  }

  public void drawItemTooltip(ItemStack stack, int mouseX, int mouseY) {
    renderToolTip(stack, mouseX, mouseY);
  }

  public void drawTextTooltipLines(List<String> lines, int mouseX, int mouseY) {
    drawHoveringText(lines, mouseX, mouseY);
  }

  public void drawTextTooltip(String text, int mouseX, int mouseY) {
    drawHoveringText(Collections.singletonList(text), mouseX, mouseY);
  }
}
