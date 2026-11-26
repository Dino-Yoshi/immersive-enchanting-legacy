package com.dinoyoshi.immersiveenchanting.upgrade;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Reads the recorded SME upgrade fixtures from the test resources. */
final class SmeFixtures {

  static final String[] NAMES = {
    "dregora-stable", "dregora-beta", "sme-default", "upgrading-off", "edited-order", "mode-0"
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
}
