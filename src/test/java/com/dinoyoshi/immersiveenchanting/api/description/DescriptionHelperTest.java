package com.dinoyoshi.immersiveenchanting.api.description;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class DescriptionHelperTest {

  @Test
  void costLinesComeInTheOrderMaterialsFuelsLevels() {
    assertEquals(
        Arrays.asList(
            DescriptionHelper.CostLine.MATERIALS,
            DescriptionHelper.CostLine.FUELS,
            DescriptionHelper.CostLine.LEVELS),
        DescriptionHelper.costLines(true, true, 3));
  }

  @Test
  void costLinesSkipWhatTheCostDoesNotNeed() {
    assertEquals(
        Collections.singletonList(DescriptionHelper.CostLine.FUELS),
        DescriptionHelper.costLines(false, true, 0));
    assertEquals(
        Collections.singletonList(DescriptionHelper.CostLine.MATERIALS),
        DescriptionHelper.costLines(true, false, 0));
    assertEquals(Collections.emptyList(), DescriptionHelper.costLines(false, false, 0));
  }

  @Test
  void itemLinesAreTwoRowsTallAndTheLevelsLineIsOne() {
    assertEquals(2, DescriptionHelper.CostLine.MATERIALS.rows());
    assertEquals(2, DescriptionHelper.CostLine.FUELS.rows());
    assertEquals(1, DescriptionHelper.CostLine.LEVELS.rows());
  }

  @Test
  void wrapKeepsEveryWordWithinTheWidth() {
    assertEquals(
        Arrays.asList("Could not find cost", "data for this level"),
        DescriptionHelper.wrap("Could not find cost data for this level", 22));
  }

  @Test
  void wrapLeavesAShortTextAsOneLine() {
    assertEquals(Collections.singletonList("Equipped."), DescriptionHelper.wrap("Equipped.", 32));
  }
}
