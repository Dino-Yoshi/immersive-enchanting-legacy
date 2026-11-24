package com.dinoyoshi.immersiveenchanting.gui.tab.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class BookListingTest {

  private static final String SHARPNESS = "minecraft:sharpness";
  private static final String UNBREAKING = "minecraft:unbreaking";
  private static final String FIRE_ASPECT = "minecraft:fire_aspect";
  private static final String POWER = "minecraft:power";
  private static final List<String> ENABLED =
      Arrays.asList(SHARPNESS, UNBREAKING, FIRE_ASPECT, POWER);
  private static final List<String> AVAILABLE = Arrays.asList(UNBREAKING, SHARPNESS);
  private static final Map<String, String> NAMES = new HashMap<>();

  static {
    NAMES.put(SHARPNESS, "Sharpness");
    NAMES.put(UNBREAKING, "Unbreaking");
    NAMES.put(FIRE_ASPECT, "Fire Aspect");
    NAMES.put(POWER, "Power");
  }

  private static final Function<String, String> NAME = NAMES::get;

  @Test
  void unlockedFilterListsOnlyAvailableEnchantmentsByName() {
    List<String> listed =
        BookListing.listed(AVAILABLE, ENABLED, EnumSet.of(BookFilters.UNLOCKED), "", NAME);
    assertEquals(Arrays.asList(SHARPNESS, UNBREAKING), listed);
  }

  @Test
  void lockedFilterListsEnabledEnchantmentsNotAvailable() {
    List<String> listed =
        BookListing.listed(AVAILABLE, ENABLED, EnumSet.of(BookFilters.LOCKED), "", NAME);
    assertEquals(Arrays.asList(FIRE_ASPECT, POWER), listed);
  }

  @Test
  void bothFiltersListEverythingSortedByName() {
    List<String> listed =
        BookListing.listed(
            AVAILABLE, ENABLED, EnumSet.of(BookFilters.UNLOCKED, BookFilters.LOCKED), "", NAME);
    assertEquals(Arrays.asList(FIRE_ASPECT, POWER, SHARPNESS, UNBREAKING), listed);
  }

  @Test
  void noFilterListsNothing() {
    List<String> listed =
        BookListing.listed(AVAILABLE, ENABLED, EnumSet.noneOf(BookFilters.class), "", NAME);
    assertEquals(Collections.emptyList(), listed);
  }

  @Test
  void disabledEnchantmentsStayOutOfTheLockedFilter() {
    List<String> listed =
        BookListing.listed(
            Collections.emptyList(),
            Collections.singletonList(POWER),
            EnumSet.of(BookFilters.LOCKED),
            "",
            NAME);
    assertEquals(Collections.singletonList(POWER), listed);
  }

  @Test
  void searchMatchesDisplayNameIgnoringCase() {
    List<String> listed =
        BookListing.listed(
            AVAILABLE,
            ENABLED,
            EnumSet.of(BookFilters.UNLOCKED, BookFilters.LOCKED),
            "SHARP",
            NAME);
    assertEquals(Collections.singletonList(SHARPNESS), listed);
  }

  @Test
  void searchMatchesPartOfAName() {
    List<String> listed =
        BookListing.listed(
            AVAILABLE, ENABLED, EnumSet.of(BookFilters.UNLOCKED, BookFilters.LOCKED), "aspe", NAME);
    assertEquals(Collections.singletonList(FIRE_ASPECT), listed);
  }

  @Test
  void searchDoesNotMatchTheRegistryId() {
    List<String> listed =
        BookListing.listed(
            AVAILABLE,
            ENABLED,
            EnumSet.of(BookFilters.UNLOCKED, BookFilters.LOCKED),
            "minecraft",
            NAME);
    assertEquals(Collections.emptyList(), listed);
  }

  @Test
  void searchWithNoMatchListsNothing() {
    List<String> listed =
        BookListing.listed(
            AVAILABLE, ENABLED, EnumSet.of(BookFilters.UNLOCKED, BookFilters.LOCKED), "zzz", NAME);
    assertEquals(Collections.emptyList(), listed);
  }
}
