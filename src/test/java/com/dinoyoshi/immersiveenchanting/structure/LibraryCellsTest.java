package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.OptionalInt;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

class LibraryCellsTest {

  private static final SiteRules.Verdict PASS = SiteRules.Verdict.PASS;
  private static final SiteRules.Verdict WATER = SiteRules.Verdict.WATER_OR_LAVA;

  @Test
  void firstPassingCandidateWins() {
    SiteRules.Verdict[] verdicts = new SiteRules.Verdict[8];
    verdicts[0] = WATER;
    verdicts[1] = SiteRules.Verdict.WRONG_BIOME;
    verdicts[2] = PASS;
    verdicts[3] = PASS;

    assertEquals(OptionalInt.of(2), LibraryCells.firstPassing(verdicts));
  }

  @Test
  void unknownEarlierCandidateMakesTheCellWait() {
    SiteRules.Verdict[] verdicts = new SiteRules.Verdict[8];
    verdicts[2] = PASS;

    assertFalse(LibraryCells.firstPassing(verdicts).isPresent());
  }

  @Test
  void cellWithNoPassingCandidateStaysEmpty() {
    SiteRules.Verdict[] verdicts = new SiteRules.Verdict[8];
    for (int i = 0; i < verdicts.length; i++) {
      verdicts[i] = WATER;
    }

    assertFalse(LibraryCells.firstPassing(verdicts).isPresent());
  }

  @Test
  void laterVerdictsNeverChangeAResolvedCell() {
    LibraryCells cells = new LibraryCells("test");
    cells.record(LibraryType.DESERT, 0, 0, 0, WATER);
    cells.record(LibraryType.DESERT, 0, 0, 1, PASS);
    assertEquals(
        OptionalInt.of(1), LibraryCells.firstPassing(cells.verdicts(LibraryType.DESERT, 0, 0)));

    cells.record(LibraryType.DESERT, 0, 0, 1, WATER);
    cells.record(LibraryType.DESERT, 0, 0, 2, PASS);

    assertEquals(
        OptionalInt.of(1), LibraryCells.firstPassing(cells.verdicts(LibraryType.DESERT, 0, 0)));
  }

  @Test
  void verdictsSurviveASaveAndKeepTheirUnknowns() {
    LibraryCells cells = new LibraryCells("test");
    cells.record(LibraryType.END, -1, 2, 3, SiteRules.Verdict.TOO_CLOSE);
    NBTTagCompound saved = new NBTTagCompound();
    cells.writeToNBT(saved);

    LibraryCells loaded = new LibraryCells("test");
    loaded.readFromNBT(saved);

    SiteRules.Verdict[] verdicts = loaded.verdicts(LibraryType.END, -1, 2);
    assertEquals(SiteRules.Verdict.TOO_CLOSE, verdicts[3]);
    assertNull(verdicts[0]);
    assertNull(loaded.verdicts(LibraryType.JUNGLE, -1, 2)[3]);
  }
}
