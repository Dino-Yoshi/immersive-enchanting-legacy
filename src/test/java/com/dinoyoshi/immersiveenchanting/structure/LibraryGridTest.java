package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Rotation;
import org.junit.jupiter.api.Test;

class LibraryGridTest {

  // Expected values were produced by running java.util.Random in jshell with the same formula the
  // grid documents: the cell stream is new Random(cellX * 341873128712L + cellZ * 132897987541L +
  // seed + salt), each candidate draws nextInt(30) for x then z, and the site rotation is
  // new Random(chunkX * 341873128712L + chunkZ * 132897987541L + seed + salt + 7919).nextInt(4)
  // with 0 = NONE, 1 = CLOCKWISE_90, 2 = CLOCKWISE_180, 3 = COUNTERCLOCKWISE_90.

  @Test
  void desertCellZeroFollowsTheSeededStream() {
    List<LibrarySite> sites = LibraryGrid.candidates(12345L, LibraryType.DESERT, 0, 0);

    assertSites(
        sites,
        new int[][] {{16, 9}, {17, 4}, {13, 16}, {10, 13}, {7, 5}, {0, 10}, {29, 20}, {15, 18}},
        new Rotation[] {
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.NONE,
          Rotation.CLOCKWISE_90,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.CLOCKWISE_90,
          Rotation.CLOCKWISE_180,
          Rotation.NONE,
          Rotation.CLOCKWISE_90
        });
  }

  @Test
  void desertCellWithNegativeCoordinatesFollowsTheSeededStream() {
    List<LibrarySite> sites = LibraryGrid.candidates(12345L, LibraryType.DESERT, -1, 2);

    assertSites(
        sites,
        new int[][] {
          {-30, 119},
          {-25, 124},
          {-40, 114},
          {-40, 123},
          {-50, 102},
          {-25, 121},
          {-36, 121},
          {-34, 122}
        },
        new Rotation[] {
          Rotation.CLOCKWISE_90,
          Rotation.CLOCKWISE_90,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.CLOCKWISE_180,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.CLOCKWISE_180,
          Rotation.CLOCKWISE_180,
          Rotation.CLOCKWISE_180
        });
  }

  @Test
  void jungleCellWithNegativeZFollowsTheSeededStream() {
    List<LibrarySite> sites = LibraryGrid.candidates(-987654321L, LibraryType.JUNGLE, 3, -4);

    assertSites(
        sites,
        new int[][] {
          {172, -192},
          {169, -178},
          {170, -178},
          {176, -184},
          {173, -181},
          {167, -200},
          {174, -187},
          {156, -179}
        },
        new Rotation[] {
          Rotation.NONE,
          Rotation.CLOCKWISE_180,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.CLOCKWISE_180,
          Rotation.CLOCKWISE_180,
          Rotation.NONE
        });
  }

  @Test
  void endCellZeroFollowsTheSeededStream() {
    List<LibrarySite> sites = LibraryGrid.candidates(-987654321L, LibraryType.END, 0, 0);

    assertSites(
        sites,
        new int[][] {{20, 13}, {21, 11}, {29, 8}, {3, 20}, {26, 17}, {13, 26}, {8, 8}, {12, 10}},
        new Rotation[] {
          Rotation.CLOCKWISE_90,
          Rotation.NONE,
          Rotation.NONE,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.CLOCKWISE_180,
          Rotation.CLOCKWISE_90,
          Rotation.COUNTERCLOCKWISE_90,
          Rotation.CLOCKWISE_90
        });
  }

  @Test
  void firstCandidateIsTheClassicRandomSpreadPick() {
    LibrarySite first = LibraryGrid.candidates(12345L, LibraryType.DESERT, 0, 0).get(0);

    assertEquals(16, first.chunkX());
    assertEquals(9, first.chunkZ());
  }

  @Test
  void chunksMapToTheirCellWithFloorDivision() {
    assertEquals(0, LibraryGrid.cellOf(0, 50));
    assertEquals(0, LibraryGrid.cellOf(49, 50));
    assertEquals(1, LibraryGrid.cellOf(50, 50));
    assertEquals(-1, LibraryGrid.cellOf(-1, 50));
    assertEquals(-1, LibraryGrid.cellOf(-50, 50));
    assertEquals(-2, LibraryGrid.cellOf(-51, 50));
  }

  @Test
  void candidatesStayInsideTheirCellAcrossNegativeAndPositiveCells() {
    for (LibraryType type : LibraryType.values()) {
      for (int cellX = -6; cellX <= 6; cellX++) {
        for (int cellZ = -6; cellZ <= 6; cellZ++) {
          for (LibrarySite site : LibraryGrid.candidates(-424242L, type, cellX, cellZ)) {
            assertEquals(cellX, LibraryGrid.cellOf(site.chunkX(), type.spacing()));
            assertEquals(cellZ, LibraryGrid.cellOf(site.chunkZ(), type.spacing()));
          }
        }
      }
    }
  }

  @Test
  void candidatesFromNeighbouringCellsKeepTheSeparation() {
    for (LibraryType type : LibraryType.values()) {
      for (int cellX = -5; cellX <= 5; cellX++) {
        for (int cellZ = -5; cellZ <= 5; cellZ++) {
          List<LibrarySite> here = LibraryGrid.candidates(777L, type, cellX, cellZ);
          for (int dx = 0; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
              if (dx == 0 && dz <= 0) {
                continue;
              }
              for (LibrarySite a : here) {
                for (LibrarySite b : LibraryGrid.candidates(777L, type, cellX + dx, cellZ + dz)) {
                  int distance =
                      Math.max(
                          Math.abs(a.chunkX() - b.chunkX()), Math.abs(a.chunkZ() - b.chunkZ()));
                  assertTrue(distance >= type.separation(), "too close: " + distance);
                }
              }
            }
          }
        }
      }
    }
  }

  @Test
  void sameSeedGivesTheSameCandidatesInTheSameOrderAndRotation() {
    List<LibrarySite> first = LibraryGrid.candidates(12345L, LibraryType.DESERT, -1, 2);
    List<LibrarySite> second = LibraryGrid.candidates(12345L, LibraryType.DESERT, -1, 2);

    assertEquals(first.size(), second.size());
    for (int i = 0; i < first.size(); i++) {
      assertEquals(first.get(i).chunkX(), second.get(i).chunkX());
      assertEquals(first.get(i).chunkZ(), second.get(i).chunkZ());
      assertEquals(first.get(i).rotation(), second.get(i).rotation());
    }
  }

  @Test
  void resolveReturnsTheFirstCandidateThatPasses() {
    List<LibrarySite> candidates = LibraryGrid.candidates(12345L, LibraryType.DESERT, 0, 0);
    List<LibrarySite> asked = new ArrayList<>();

    Optional<LibrarySite> chosen =
        LibraryGrid.resolve(
            12345L,
            LibraryType.DESERT,
            0,
            0,
            site -> {
              asked.add(site);
              return site.chunkX() == candidates.get(3).chunkX()
                      && site.chunkZ() == candidates.get(3).chunkZ()
                  ? validDesert()
                  : invalidDesert();
            });

    assertTrue(chosen.isPresent());
    assertEquals(candidates.get(3).chunkX(), chosen.get().chunkX());
    assertEquals(candidates.get(3).chunkZ(), chosen.get().chunkZ());
    assertEquals(candidates.get(3).rotation(), chosen.get().rotation());
    assertEquals(4, asked.size());
  }

  @Test
  void resolveReturnsEmptyWhenNoCandidatePasses() {
    List<LibrarySite> asked = new ArrayList<>();

    Optional<LibrarySite> chosen =
        LibraryGrid.resolve(
            12345L,
            LibraryType.DESERT,
            0,
            0,
            site -> {
              asked.add(site);
              return invalidDesert();
            });

    assertFalse(chosen.isPresent());
    assertEquals(LibraryGrid.CANDIDATES_PER_CELL, asked.size());
  }

  private static SiteFacts validDesert() {
    return new SiteFacts("minecraft:desert", false, 0, false, false);
  }

  private static SiteFacts invalidDesert() {
    return new SiteFacts("minecraft:plains", false, 0, false, false);
  }

  private static void assertSites(List<LibrarySite> sites, int[][] chunks, Rotation[] rotations) {
    assertEquals(chunks.length, sites.size());
    for (int i = 0; i < chunks.length; i++) {
      assertEquals(chunks[i][0], sites.get(i).chunkX(), "chunkX of candidate " + i);
      assertEquals(chunks[i][1], sites.get(i).chunkZ(), "chunkZ of candidate " + i);
      assertEquals(rotations[i], sites.get(i).rotation(), "rotation of candidate " + i);
    }
  }
}
