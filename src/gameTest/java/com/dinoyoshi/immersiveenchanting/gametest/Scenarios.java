package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.GameType;
import net.minecraftforge.fml.common.Loader;

/** The scenario list. */
final class Scenarios {

  private Scenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(new Scenario("smoke", Scenarios::smoke));
  }

  /** The world loads, the player is in survival, and the mod is present. */
  private static String smoke(Harness h) throws Exception {
    h.check(Loader.isModLoaded(ImmersiveEnchanting.MODID), "the mod is not loaded");
    h.check(!h.clientInCreativeMode(), "the client player is in creative mode");
    GameType type = h.serverGameType();
    h.check(type == GameType.SURVIVAL, "the server game type is " + type);
    h.screenshot("smoke");
    return "survival world with " + ImmersiveEnchanting.MODID + " loaded";
  }
}
