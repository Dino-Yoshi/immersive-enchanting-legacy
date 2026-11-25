package com.dinoyoshi.immersiveenchanting.api.description;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class TooltipDescriptionExtensionsTest {

  @Test
  void applyRunsEveryExtensionInOrderAndSkipsOneThatThrows() {
    List<String> ran = new ArrayList<>();
    TooltipDescriptionExtensions.register((layout, tooltip) -> ran.add("first"));
    TooltipDescriptionExtensions.register(
        (layout, tooltip) -> {
          throw new IllegalStateException("extension failed");
        });
    TooltipDescriptionExtensions.register((layout, tooltip) -> ran.add("third"));

    TooltipDescriptionExtensions.apply(null, null);

    assertEquals(Arrays.asList("first", "third"), ran);
  }
}
