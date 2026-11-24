package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class BranchFactoryTest {

  private static final double EPSILON = 1e-5;

  @Test
  void branchAnglesAreSpacedEvenlyAroundTheCircle() {
    assertAngles(BranchFactory.branchAngles(4), 0, Math.PI / 2, Math.PI, 3 * Math.PI / 2);
  }

  @Test
  void singleBranchPointsRight() {
    assertAngles(BranchFactory.branchAngles(1), 0);
  }

  @Test
  void noBranchesHaveNoAngles() {
    assertEquals(Collections.emptyList(), BranchFactory.branchAngles(0));
  }

  @Test
  void nodesRunFromLevelOneUpToTheEquippedLevelPlusOne() {
    assertEquals(Arrays.asList(1), BranchFactory.nodeLevels(0, 5));
    assertEquals(Arrays.asList(1, 2, 3, 4), BranchFactory.nodeLevels(3, 5));
  }

  @Test
  void nodesStopAtTheMaxLevel() {
    assertEquals(Arrays.asList(1, 2, 3, 4, 5), BranchFactory.nodeLevels(7, 5));
    assertEquals(Arrays.asList(1, 2), BranchFactory.nodeLevels(1, 2));
  }

  @Test
  void nodeIsObtainedOnlyWhenTheEquippedLevelReachesIt() {
    assertEquals(NodeState.OBTAINED, BranchFactory.nodeState(3, 3, true));
    assertEquals(NodeState.UNOBTAINED, BranchFactory.nodeState(2, 3, true));
    assertEquals(NodeState.UNOBTAINED, BranchFactory.nodeState(0, 1, true));
  }

  @Test
  void unavailableEnchantmentIsLockedWhateverItsLevel() {
    assertEquals(NodeState.LOCKED, BranchFactory.nodeState(0, 1, false));
    assertEquals(NodeState.LOCKED, BranchFactory.nodeState(3, 2, false));
  }

  @Test
  void topLevelNodeIsElite() {
    assertEquals(NodeTier.ELITE, BranchFactory.nodeTier(5, 5));
    assertEquals(NodeTier.BASIC, BranchFactory.nodeTier(4, 5));
  }

  @Test
  void replicateNodeIsShownUnlessItsEntryIsDisabled() {
    assertTrue(BranchFactory.showsReplicateNode(true, true));
    assertFalse(BranchFactory.showsReplicateNode(true, false));
  }

  @Test
  void replicateNodeIsShownWhenItsEntryIsMissing() {
    assertTrue(BranchFactory.showsReplicateNode(false, false));
  }

  @Test
  void transmuteNodeIsUnobtainedWhenItsEnchantmentIsOnTheShelves() {
    assertEquals(NodeState.UNOBTAINED, BranchFactory.transmuteState(true, false));
  }

  @Test
  void transmuteNodeIsLockedWhenItsEnchantmentIsNotOnTheShelves() {
    assertEquals(NodeState.LOCKED, BranchFactory.transmuteState(false, false));
  }

  @Test
  void transmuteNodeAlertsWhenTheBookIsReplicatedWhateverTheShelves() {
    assertEquals(NodeState.ALERT, BranchFactory.transmuteState(true, true));
    assertEquals(NodeState.ALERT, BranchFactory.transmuteState(false, true));
  }

  @Test
  void transmuteNodeIsShownUnlessItsEntryIsDisabled() {
    assertTrue(BranchFactory.showsTransmuteNode(true, true));
    assertFalse(BranchFactory.showsTransmuteNode(true, false));
    assertTrue(BranchFactory.showsTransmuteNode(false, false));
  }

  private static void assertAngles(java.util.List<Float> actual, double... expected) {
    assertEquals(expected.length, actual.size());
    for (int i = 0; i < expected.length; i++) {
      assertEquals(expected[i], actual.get(i), EPSILON);
    }
  }
}
