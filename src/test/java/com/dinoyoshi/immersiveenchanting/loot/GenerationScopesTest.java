package com.dinoyoshi.immersiveenchanting.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class GenerationScopesTest {

  private static final String OVERWORLD = "overworld";
  private static final String NETHER = "nether";

  @Test
  void closingWithoutAnOpenScopeReturnsNothing() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();

    assertEquals(Collections.emptyList(), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void closeReturnsTheElementsAddedDuringTheScope() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing chest = new Thing(1, 1);
    loaded.add(chest);

    assertEquals(
        Collections.singletonList(chest), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void closeWithAnotherWorldLeavesTheScopeOpen() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing chest = new Thing(1, 1);
    loaded.add(chest);

    assertEquals(Collections.emptyList(), scopes.close(NETHER, 1, 1, loaded, Thing::chunk));
    assertEquals(
        Collections.singletonList(chest), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void closeWithAnotherChunkLeavesTheScopeOpen() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    loaded.add(new Thing(1, 1));

    assertEquals(Collections.emptyList(), scopes.close(OVERWORLD, 2, 1, loaded, Thing::chunk));
    assertEquals(1, scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk).size());
  }

  @Test
  void innerCloseReturnsOnlyItsOwnAdditions() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing outer = new Thing(1, 1);
    loaded.add(outer);
    scopes.open(OVERWORLD, 2, 2, loaded);
    Thing inner = new Thing(2, 2);
    loaded.add(inner);

    assertEquals(
        Collections.singletonList(inner), scopes.close(OVERWORLD, 2, 2, loaded, Thing::chunk));
  }

  @Test
  void closingAnOuterScopeDiscardsEveryCandidateFromTheUnmatchedInnerWindow() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing outerBeforeInner = new Thing(1, 1);
    loaded.add(outerBeforeInner);
    scopes.open(OVERWORLD, 2, 2, loaded);
    Thing inner = new Thing(2, 2);
    loaded.add(inner);
    Thing outerAfterInner = new Thing(1, 1);
    loaded.add(outerAfterInner);

    assertEquals(
        Collections.singletonList(outerBeforeInner),
        scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
    assertEquals(Collections.emptyList(), scopes.close(OVERWORLD, 2, 2, loaded, Thing::chunk));
  }

  @Test
  void discardedInnerCandidatesStayExcludedFromEveryOpenAncestor() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing outer = new Thing(1, 1);
    loaded.add(outer);
    scopes.open(OVERWORLD, 2, 2, loaded);
    Thing middle = new Thing(2, 2);
    loaded.add(middle);
    scopes.open(OVERWORLD, 3, 3, loaded);
    Thing failedInner = new Thing(20, 20);
    loaded.add(failedInner);

    assertEquals(
        Collections.singletonList(middle), scopes.close(OVERWORLD, 2, 2, loaded, Thing::chunk));
    assertEquals(Arrays.asList(outer, middle), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void discardingAnotherWorldsInnerScopeProtectsItsSameWorldAncestor() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> overworld = new ArrayList<>();
    List<Thing> nether = new ArrayList<>();
    scopes.open(NETHER, 2, 2, nether);
    scopes.open(OVERWORLD, 1, 1, overworld);
    scopes.open(NETHER, 3, 3, nether);
    Thing failedInner = new Thing(20, 20);
    nether.add(failedInner);
    Thing overworldCandidate = new Thing(2, 2);
    overworld.add(overworldCandidate);

    assertEquals(
        Collections.singletonList(overworldCandidate),
        scopes.close(OVERWORLD, 1, 1, overworld, Thing::chunk));
    assertEquals(Collections.emptyList(), scopes.close(NETHER, 2, 2, nether, Thing::chunk));
  }

  @Test
  void dropAllClosesEveryScope() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    loaded.add(new Thing(1, 1));

    scopes.dropAll();

    assertEquals(Collections.emptyList(), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void elementsBelowTheTailWindowAreNeverReturned() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = existing(GenerationScopes.TAIL + 10);
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing added = new Thing(1, 1);
    loaded.add(added);

    assertEquals(
        Collections.singletonList(added), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void removalsBelowAndAboveTheWindowKeepOldElementsOut() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    int size = GenerationScopes.TAIL + 40;
    List<Thing> loaded = existing(size);
    scopes.open(OVERWORLD, 1, 1, loaded);
    loaded.remove(3);
    loaded.remove(loaded.size() - 2);
    Thing added = new Thing(1, 1);
    loaded.add(added);

    assertEquals(
        Collections.singletonList(added), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void manyRemovalsHideNewElementsRatherThanReturnOldOnes() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    int size = GenerationScopes.TAIL + 40;
    List<Thing> loaded = existing(size);
    scopes.open(OVERWORLD, 1, 1, loaded);
    for (int i = 0; i < GenerationScopes.TAIL + 4; i++) {
      loaded.remove(0);
    }
    loaded.add(new Thing(1, 1));

    assertTrue(scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk).isEmpty());
  }

  @Test
  void elementInAChunkReadFromDiskIsNotReturned() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    scopes.readFromDisk(OVERWORLD, 2, 2);
    Thing fromDisk = new Thing(2, 2);
    Thing generated = new Thing(1, 1);
    loaded.add(fromDisk);
    loaded.add(generated);

    assertEquals(
        Collections.singletonList(generated), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void diskReadInAnotherWorldDoesNotExcludeElements() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.open(OVERWORLD, 1, 1, loaded);
    scopes.readFromDisk(NETHER, 2, 2);
    Thing chest = new Thing(2, 2);
    loaded.add(chest);

    assertEquals(
        Collections.singletonList(chest), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  @Test
  void diskReadBeforeTheScopeOpensDoesNotExcludeElements() {
    GenerationScopes<String, Thing> scopes = new GenerationScopes<>();
    List<Thing> loaded = new ArrayList<>();
    scopes.readFromDisk(OVERWORLD, 2, 2);
    scopes.open(OVERWORLD, 1, 1, loaded);
    Thing chest = new Thing(2, 2);
    loaded.add(chest);

    assertEquals(
        Collections.singletonList(chest), scopes.close(OVERWORLD, 1, 1, loaded, Thing::chunk));
  }

  private static List<Thing> existing(int count) {
    List<Thing> loaded = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      loaded.add(new Thing(0, 0));
    }
    return loaded;
  }

  /** A stand-in for a tile entity: an identity and the chunk it lies in. */
  private static final class Thing {
    private final long chunk;

    Thing(int chunkX, int chunkZ) {
      this.chunk = GenerationScopes.chunkKey(chunkX, chunkZ);
    }

    long chunk() {
      return chunk;
    }
  }
}
