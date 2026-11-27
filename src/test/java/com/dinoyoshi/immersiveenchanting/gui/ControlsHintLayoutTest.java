package com.dinoyoshi.immersiveenchanting.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import org.junit.jupiter.api.Test;

class ControlsHintLayoutTest {

  private static final int VIEWPORT_X = 10;
  private static final int VIEWPORT_Y = 20;
  private static final int VIEWPORT_WIDTH = 248;
  private static final int LEFT =
      VIEWPORT_X + VIEWPORT_WIDTH - ControlsHintLayout.SIZE - ControlsHintLayout.MARGIN;
  private static final int TOP = VIEWPORT_Y + ControlsHintLayout.MARGIN;
  private static final String LANG = "/assets/immersiveenchanting/lang/en_us.lang";

  private static final Map<String, String> ENGLISH = new HashMap<>();

  static {
    ENGLISH.put("immersiveenchanting.controls.title", "Controls");
    ENGLISH.put("immersiveenchanting.controls.drag", "Drag: move the view");
    ENGLISH.put("immersiveenchanting.controls.scroll", "Scroll: zoom");
    ENGLISH.put("immersiveenchanting.controls.tab", "Hold Tab: filter by mod");
    ENGLISH.put("immersiveenchanting.controls.click", "Click a node: enchant item");
  }

  private static boolean contains(int mouseX, int mouseY) {
    return ControlsHintLayout.contains(VIEWPORT_X, VIEWPORT_Y, VIEWPORT_WIDTH, mouseX, mouseY);
  }

  @Test
  void pointInTheMiddleIsInside() {
    assertTrue(contains(LEFT + 6, TOP + 6));
  }

  @Test
  void leftAndTopEdgesAreInside() {
    assertTrue(contains(LEFT, TOP + 6));
    assertTrue(contains(LEFT + 6, TOP));
  }

  @Test
  void lastPixelIsInside() {
    assertTrue(contains(LEFT + 11, TOP + 11));
  }

  @Test
  void leftOfTheSquareIsOutside() {
    assertFalse(contains(LEFT - 1, TOP + 6));
  }

  @Test
  void rightOfTheSquareIsOutside() {
    assertFalse(contains(LEFT + 12, TOP + 6));
  }

  @Test
  void aboveTheSquareIsOutside() {
    assertFalse(contains(LEFT + 6, TOP - 1));
  }

  @Test
  void belowTheSquareIsOutside() {
    assertFalse(contains(LEFT + 6, TOP + 12));
  }

  @Test
  void linesAreTheFiveControlKeysInOrder() {
    assertEquals(
        Arrays.asList(
            "immersiveenchanting.controls.title",
            "immersiveenchanting.controls.drag",
            "immersiveenchanting.controls.scroll",
            "immersiveenchanting.controls.tab",
            "immersiveenchanting.controls.click"),
        ControlsHintLayout.LINE_KEYS);
  }

  @Test
  void everyLineHasItsEnglishTextInTheLangFile() throws IOException {
    Map<String, String> lang = readLang();
    for (Map.Entry<String, String> entry : ENGLISH.entrySet()) {
      assertEquals(entry.getValue(), lang.get(entry.getKey()), entry.getKey());
    }
  }

  private static Map<String, String> readLang() throws IOException {
    Map<String, String> lang = new HashMap<>();
    try (InputStream in = ControlsHintLayoutTest.class.getResourceAsStream(LANG);
        Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name())) {
      while (scanner.hasNextLine()) {
        String line = scanner.nextLine();
        int equals = line.indexOf('=');
        if (equals > 0) {
          lang.put(line.substring(0, equals), line.substring(equals + 1));
        }
      }
    }
    return lang;
  }
}
