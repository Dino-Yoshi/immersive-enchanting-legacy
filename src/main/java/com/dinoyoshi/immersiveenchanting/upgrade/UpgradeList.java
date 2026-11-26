package com.dinoyoshi.immersiveenchanting.upgrade;

/** The upgrade rules in force on the server, and the copy each client was sent. */
public final class UpgradeList {

  private static volatile UpgradeRules server = UpgradeRules.NONE;
  private static volatile UpgradeRules client = UpgradeRules.NONE;

  private UpgradeList() {}

  public static UpgradeRules server() {
    return server;
  }

  public static void setServer(UpgradeRules rules) {
    server = rules;
  }

  public static UpgradeRules client() {
    return client;
  }

  public static void setClient(UpgradeRules rules) {
    client = rules;
  }
}
