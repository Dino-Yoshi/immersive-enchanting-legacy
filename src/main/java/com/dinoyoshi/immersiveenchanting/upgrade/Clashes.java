package com.dinoyoshi.immersiveenchanting.upgrade;

import java.util.Collection;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;

/** Whether adding an enchantment to an item would clash with one it already has. */
public final class Clashes {

  private Clashes() {}

  /**
   * True when some id in {@code itemIds}, other than the candidate and the ignored id, is not
   * compatible with the candidate.
   */
  public static boolean clashes(
      String candidateId,
      Collection<String> itemIds,
      @Nullable String ignoredId,
      BiPredicate<String, String> compatible) {
    for (String id : itemIds) {
      if (!id.equals(candidateId) && !id.equals(ignoredId) && !compatible.test(candidateId, id)) {
        return true;
      }
    }
    return false;
  }
}
