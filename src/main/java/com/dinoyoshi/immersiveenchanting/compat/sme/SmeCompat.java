package com.dinoyoshi.immersiveenchanting.compat.sme;

import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeRules;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

/**
 * The So Many Enchantments compat. It is active only when SME 1.0.8 or newer is loaded. This class
 * has no SME imports: the adapter is reached only through {@link #loadUpgrades}, behind {@link
 * #active}, so nothing SME loads without SME.
 */
public final class SmeCompat {

  static final String MODID = "somanyenchantments";
  private static final int[] MINIMUM = {1, 0, 8};
  private static final Pattern LEADING_VERSION = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

  private SmeCompat() {}

  /** Whether SME is loaded at a version the compat supports. */
  public static boolean active() {
    ModContainer mod = Loader.instance().getIndexedModList().get(MODID);
    return mod != null && isSupported(mod.getVersion());
  }

  /** Whether the version's leading major.minor[.patch] digits are at least 1.0.8. */
  static boolean isSupported(String version) {
    Matcher matcher = LEADING_VERSION.matcher(version);
    if (!matcher.find()) {
      return false;
    }
    int[] found = {
      Integer.parseInt(matcher.group(1)),
      Integer.parseInt(matcher.group(2)),
      matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3))
    };
    for (int i = 0; i < found.length; i++) {
      if (found[i] != MINIMUM[i]) {
        return found[i] > MINIMUM[i];
      }
    }
    return true;
  }

  /** Sets the server's and the client's upgrade rules from SME's live recipes, when active. */
  public static void loadUpgrades() {
    if (active()) {
      UpgradeRules rules = SmeRecipeReader.read();
      UpgradeList.setServer(rules);
      UpgradeList.setClient(rules);
    }
  }
}
