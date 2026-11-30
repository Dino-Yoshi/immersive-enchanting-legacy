package com.dinoyoshi.immersiveenchanting.loot;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Remembers the drops present when a drop list is made, and tells which drops were added since. A
 * drop that was there is never added, and neither is one whose stack equals a stack noted at the
 * start, so a mod that re-adds a copy of a carried stack does not make it look new.
 *
 * @param <D> the drop type
 * @param <S> the stack type
 */
public final class AddedDrops<D, S> {

  private final Set<D> present = Collections.newSetFromMap(new IdentityHashMap<>());
  private final List<S> noted = new ArrayList<>();
  private final Function<D, S> stackOf;
  private final BiPredicate<S, S> sameStack;

  /**
   * Notes the given drops. Each stack is copied, so later changes to a drop's stack do not change
   * the note.
   */
  public AddedDrops(
      Collection<D> drops,
      Function<D, S> stackOf,
      UnaryOperator<S> copy,
      BiPredicate<S, S> sameStack) {
    this.stackOf = stackOf;
    this.sameStack = sameStack;
    for (D drop : drops) {
      present.add(drop);
      noted.add(copy.apply(stackOf.apply(drop)));
    }
  }

  /** Whether the drop was not there at the start and has a stack not noted at the start. */
  public boolean isAdded(D drop) {
    if (present.contains(drop)) {
      return false;
    }
    S stack = stackOf.apply(drop);
    for (S note : noted) {
      if (sameStack.test(note, stack)) {
        return false;
      }
    }
    return true;
  }
}
