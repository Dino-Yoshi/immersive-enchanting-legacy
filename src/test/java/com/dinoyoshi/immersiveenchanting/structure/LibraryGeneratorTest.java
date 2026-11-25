package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LibraryGeneratorTest {

  @Test
  void overworldJudgesDesertAndJungleOnly() {
    assertArrayEquals(
        new LibraryType[] {LibraryType.DESERT, LibraryType.JUNGLE}, LibraryGenerator.typesIn(0));
  }

  @Test
  void endJudgesEndOnly() {
    assertArrayEquals(new LibraryType[] {LibraryType.END}, LibraryGenerator.typesIn(1));
  }

  @Test
  void otherDimensionsJudgeNothing() {
    assertEquals(0, LibraryGenerator.typesIn(-1).length);
    assertEquals(0, LibraryGenerator.typesIn(7).length);
  }
}
