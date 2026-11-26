package com.dinoyoshi.immersiveenchanting.upgrade;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads the recorded SME upgrade fixtures from the test resources. */
final class SmeFixtures {

  static final String[] NAMES = {
    "player-stable", "player-beta", "sme-default", "upgrading-off", "edited-order", "mode-0"
  };

  private SmeFixtures() {}

  /** One fixture row: source, source max, target, target max, and the target level. */
  static final class Row {
    final String fromId;
    final int fromMax;
    final String toId;
    final int toMax;
    final int resultLevel;

    Row(String fromId, int fromMax, String toId, int toMax, int resultLevel) {
      this.fromId = fromId;
      this.fromMax = fromMax;
      this.toId = toId;
      this.toMax = toMax;
      this.resultLevel = resultLevel;
    }

    TierUpgrade upgrade() {
      return new TierUpgrade(fromId, toId, resultLevel);
    }
  }

  static List<Row> rows(String name) throws IOException {
    List<Row> rows = new ArrayList<>();
    String path = "/sme-fixtures/" + name + ".tsv";
    try (InputStream in = SmeFixtures.class.getResourceAsStream(path)) {
      if (in == null) {
        throw new IOException("missing fixture " + path);
      }
      BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      reader.readLine();
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        String[] f = line.split("\t");
        rows.add(
            new Row(
                f[0],
                Integer.parseInt(f[1]),
                f[2],
                Integer.parseInt(f[3]),
                Integer.parseInt(f[4])));
      }
    }
    return rows;
  }

  static List<TierUpgrade> upgrades(String name) throws IOException {
    List<TierUpgrade> upgrades = new ArrayList<>();
    for (Row row : rows(name)) {
      upgrades.add(row.upgrade());
    }
    return upgrades;
  }

  /** A recorded clash table: each enchantment's id and the ids it clashes with. */
  static final class ClashTable {
    private final List<String> ids = new ArrayList<>();
    private final Map<String, Set<String>> clashing = new HashMap<>();

    List<String> ids() {
      return ids;
    }

    /** False only when either line lists the other. Ids outside the table are compatible. */
    boolean compatible(String a, String b) {
      return !clashing.getOrDefault(a, Collections.emptySet()).contains(b)
          && !clashing.getOrDefault(b, Collections.emptySet()).contains(a);
    }
  }

  static ClashTable clashes(String name) throws IOException {
    ClashTable table = new ClashTable();
    String path = "/sme-fixtures/" + name + "-clashes.tsv";
    try (InputStream in = SmeFixtures.class.getResourceAsStream(path)) {
      if (in == null) {
        throw new IOException("missing fixture " + path);
      }
      BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      reader.readLine();
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        String[] f = line.split("\t");
        table.ids.add(f[0]);
        table.clashing.put(
            f[0],
            f[1].equals("-")
                ? Collections.emptySet()
                : new HashSet<>(Arrays.asList(f[1].split(","))));
      }
    }
    return table;
  }
}
