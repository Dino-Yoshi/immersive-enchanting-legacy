package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.List;
import java.util.stream.Collectors;

/** A named scenario. The body returns a short reason when it passes. */
final class Scenario {

  interface Body {
    String run(Harness harness) throws Exception;
  }

  /**
   * The game launch a scenario runs in. Each scenario belongs to exactly one launch: NO_SME without
   * So Many Enchantments, SME_STABLE with its player stable config, SME_DEFAULT with its default
   * config, SME_BETA with its player beta config, INSPIRATIONS with Inspirations and Mantle.
   */
  enum Launch {
    NO_SME,
    SME_STABLE,
    SME_DEFAULT,
    SME_BETA,
    INSPIRATIONS
  }

  final String name;
  final Launch launch;
  final Body body;

  Scenario(String name, Body body) {
    this(name, Launch.NO_SME, body);
  }

  Scenario(String name, Launch launch, Body body) {
    this.name = name;
    this.launch = launch;
    this.body = body;
  }

  /** The same scenarios, placed in another launch. */
  static List<Scenario> inLaunch(Launch launch, List<Scenario> scenarios) {
    return scenarios.stream()
        .map(scenario -> new Scenario(scenario.name, launch, scenario.body))
        .collect(Collectors.toList());
  }
}
