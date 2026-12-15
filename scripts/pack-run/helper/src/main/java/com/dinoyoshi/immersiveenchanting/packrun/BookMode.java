package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;

/** Switches Immersive Enchanting's enchanted book loot mode, which its loot code reads live. */
final class BookMode {

  static final String[] MODES = {"REPLACE", "REMOVE", "KEEP"};
  private static final String CONFIG = "com.dinoyoshi.immersiveenchanting.config.ServerConfig";
  private static final String LOOT_CONFIG = CONFIG + "$Loot";
  private static final String FOLLOW_MODE = "worldGenBooksFollowMode";

  private BookMode() {}

  static Object save() {
    return Reflect.get(mode(), loot());
  }

  static void set(String mode) {
    Field field = mode();
    Reflect.set(field, loot(), Reflect.constant(field.getType(), mode));
  }

  static void restore(Object saved) {
    Reflect.set(mode(), loot(), saved);
  }

  static void setWorldGeneration(String mode, boolean followMode) {
    set(mode);
    Reflect.set(followMode(), loot(), followMode);
  }

  private static Object loot() {
    return Reflect.get(Reflect.field(Reflect.type(CONFIG), "loot"), null);
  }

  private static Field mode() {
    return Reflect.field(Reflect.type(LOOT_CONFIG), "enchantedBookLootMode");
  }

  private static Field followMode() {
    return Reflect.field(Reflect.type(LOOT_CONFIG), FOLLOW_MODE);
  }
}
