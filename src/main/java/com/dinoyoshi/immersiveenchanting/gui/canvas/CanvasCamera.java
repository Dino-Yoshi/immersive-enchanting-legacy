package com.dinoyoshi.immersiveenchanting.gui.canvas;

import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;

/**
 * The view onto the canvas: a top-left corner in canvas space and a zoom. Dragging pans it and the
 * scroll wheel zooms it, within the canvas bounds.
 */
public class CanvasCamera {

  private static final float ZOOM_STEP = 0.1f;
  private static final float MIN_ZOOM = 0.7f;
  private static final float MAX_ZOOM = 1.7f;
  private static final int LEFT_BUTTON = 0;

  private final EnchantingTableScreen screen;
  public final int VIEWPORT_X;
  public final int VIEWPORT_Y;
  public final int VIEWPORT_WIDTH = 248;
  public final int VIEWPORT_HEIGHT = 118;

  private float x;
  private float y;
  private float zoom = 1f;
  private boolean dragging;
  private boolean draggingEnabled;
  private int lastMouseX;
  private int lastMouseY;

  public CanvasCamera(EnchantingTableScreen screen, int viewportX, int viewportY) {
    this.screen = screen;
    this.VIEWPORT_X = viewportX;
    this.VIEWPORT_Y = viewportY;
  }

  public void setDraggingEnabled(boolean enabled) {
    this.draggingEnabled = enabled;
  }

  public boolean isDraggingEnabled() {
    return draggingEnabled;
  }

  public boolean isDragging() {
    return dragging;
  }

  public float x() {
    return x;
  }

  public float y() {
    return y;
  }

  public float zoom() {
    return zoom;
  }

  /** Centres the camera on the canvas, taking the zoom into account. */
  public void centerCameraOnCanvas() {
    setPos(
        screen.canvas().getCenter().x - (float) VIEWPORT_WIDTH / (2 * zoom),
        screen.canvas().getCenter().y - (float) VIEWPORT_HEIGHT / (2 * zoom));
    clampPosition();
  }

  /** Sets the zoom and keeps the centre of the viewport fixed on the canvas. */
  public void setZoom(float zoom) {
    float centerX = VIEWPORT_WIDTH / 2f;
    float centerY = VIEWPORT_HEIGHT / 2f;
    float worldCenterX = this.x + centerX / this.zoom;
    float worldCenterY = this.y + centerY / this.zoom;

    this.zoom = zoom;

    float newWorldCenterX = this.x + centerX / this.zoom;
    float newWorldCenterY = this.y + centerY / this.zoom;

    this.x += worldCenterX - newWorldCenterX;
    this.y += worldCenterY - newWorldCenterY;
    clampPosition();
  }

  /** Starts a drag when the left button goes down over the viewport. */
  public boolean onMouseClick(int mouseX, int mouseY, int button) {
    if (button == LEFT_BUTTON && isMouseOverViewport(mouseX, mouseY) && draggingEnabled) {
      dragging = true;
      lastMouseX = mouseX;
      lastMouseY = mouseY;
      return true;
    }
    return false;
  }

  /** Pans the camera with the cursor while a drag is running. */
  public boolean onMouseDrag(int mouseX, int mouseY) {
    if (!dragging) {
      return false;
    }
    float dx = (mouseX - lastMouseX) / zoom;
    float dy = (mouseY - lastMouseY) / zoom;
    lastMouseX = mouseX;
    lastMouseY = mouseY;
    move(-dx, -dy);
    clampPosition();
    return true;
  }

  public void onMouseRelease() {
    dragging = false;
  }

  /** Zooms by one step per notch of the wheel, when the cursor is over the viewport. */
  public boolean onMouseScrolled(int mouseX, int mouseY, double notches) {
    if (!isMouseOverViewport(mouseX, mouseY) || !draggingEnabled) {
      return false;
    }
    float newZoom = zoom + (float) (ZOOM_STEP * notches);
    setZoom(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom)));
    return true;
  }

  /** Keeps the viewport inside the canvas, so no empty space shows at the edges. */
  public void clampPosition() {
    float maxX = screen.canvas().getSize() - VIEWPORT_WIDTH / zoom;
    float maxY = screen.canvas().getSize() - VIEWPORT_HEIGHT / zoom;
    setPos(Math.max(0, Math.min(x, maxX)), Math.max(0, Math.min(y, maxY)));
  }

  public boolean isMouseOverViewport(int mouseX, int mouseY) {
    return mouseX >= VIEWPORT_X
        && mouseX <= VIEWPORT_X + VIEWPORT_WIDTH
        && mouseY >= VIEWPORT_Y
        && mouseY <= VIEWPORT_Y + VIEWPORT_HEIGHT;
  }

  private void setPos(float x, float y) {
    this.x = x;
    this.y = y;
  }

  private void move(float dx, float dy) {
    this.x += dx;
    this.y += dy;
  }
}
