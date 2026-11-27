package com.dinoyoshi.immersiveenchanting.item;

import static net.minecraft.util.text.TextFormatting.DARK_GRAY;
import static net.minecraft.util.text.TextFormatting.GRAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.item.AncientBookUses.Line;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class AncientBookUsesTest {

  private static final String LANG = "/assets/immersiveenchanting/lang/en_us.lang";

  private static final Line PROMPT = new Line(AncientBookUses.HOLD_SHIFT, DARK_GRAY);
  private static final Line BOOKSHELF = new Line(AncientBookUses.USE_IN_BOOKSHELF, GRAY);
  private static final Line TRANSMUTABLE = new Line(AncientBookUses.TRANSMUTABLE, GRAY);
  private static final Line NOT_TRANSMUTABLE = new Line(AncientBookUses.NOT_TRANSMUTABLE, GRAY);

  static Stream<Arguments> allCombinations() {
    return Stream.of(
        Arguments.of(false, false, false, false, Collections.emptyList()),
        Arguments.of(false, false, false, true, Arrays.asList(PROMPT)),
        Arguments.of(false, false, true, false, Arrays.asList(PROMPT)),
        Arguments.of(false, false, true, true, Arrays.asList(PROMPT)),
        Arguments.of(false, true, false, false, Collections.emptyList()),
        Arguments.of(false, true, false, true, Arrays.asList(PROMPT)),
        Arguments.of(false, true, true, false, Arrays.asList(PROMPT)),
        Arguments.of(false, true, true, true, Arrays.asList(PROMPT)),
        Arguments.of(true, false, false, false, Collections.emptyList()),
        Arguments.of(true, false, false, true, Arrays.asList(BOOKSHELF)),
        Arguments.of(true, false, true, false, Arrays.asList(TRANSMUTABLE)),
        Arguments.of(true, false, true, true, Arrays.asList(BOOKSHELF, TRANSMUTABLE)),
        Arguments.of(true, true, false, false, Collections.emptyList()),
        Arguments.of(true, true, false, true, Arrays.asList(BOOKSHELF)),
        Arguments.of(true, true, true, false, Arrays.asList(NOT_TRANSMUTABLE)),
        Arguments.of(true, true, true, true, Arrays.asList(BOOKSHELF, NOT_TRANSMUTABLE)));
  }

  @ParameterizedTest
  @MethodSource("allCombinations")
  void linesForEachCombination(
      boolean shiftHeld,
      boolean replicated,
      boolean transmuteShown,
      boolean booksRequired,
      List<Line> expected) {
    assertEquals(
        expected, AncientBookUses.lines(shiftHeld, replicated, transmuteShown, booksRequired));
  }

  @Test
  void promptShowsWithoutShift() {
    assertEquals(Arrays.asList(PROMPT), AncientBookUses.lines(false, false, true, true));
  }

  @Test
  void replicatedCopyCannotBeTransmuted() {
    assertEquals(
        Arrays.asList(BOOKSHELF, NOT_TRANSMUTABLE), AncientBookUses.lines(true, true, true, true));
  }

  @Test
  void noPromptWhenShiftWouldShowNothing() {
    assertTrue(AncientBookUses.lines(false, false, false, false).isEmpty());
    assertTrue(AncientBookUses.lines(true, false, false, false).isEmpty());
  }

  @Test
  void bookshelfLineComesBeforeTransmuteLine() {
    List<Line> lines = AncientBookUses.lines(true, false, true, true);
    assertEquals(Arrays.asList(BOOKSHELF, TRANSMUTABLE), lines);
  }

  @Test
  void everyKeyIsInTheLangFile() throws IOException {
    Map<String, String> lang = readLang();
    assertEquals("Hold Shift for uses", lang.get(AncientBookUses.HOLD_SHIFT));
    assertEquals("Use in Chiseled Bookshelf", lang.get(AncientBookUses.USE_IN_BOOKSHELF));
    assertEquals("Transmutable in Table", lang.get(AncientBookUses.TRANSMUTABLE));
    assertEquals("Cannot be Transmuted", lang.get(AncientBookUses.NOT_TRANSMUTABLE));
  }

  private static Map<String, String> readLang() throws IOException {
    Map<String, String> lang = new HashMap<>();
    try (InputStream in = AncientBookUsesTest.class.getResourceAsStream(LANG);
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
