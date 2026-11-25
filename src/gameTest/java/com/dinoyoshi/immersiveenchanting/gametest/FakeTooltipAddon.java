package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.api.description.DescriptionHelper;
import com.dinoyoshi.immersiveenchanting.api.description.DescriptionLine;
import com.dinoyoshi.immersiveenchanting.api.description.RegisterDescriptionLayoutEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * A stand-in addon for the tooltip API scenarios. It uses only the api package, and its extensions
 * act only while their scenario flag is set.
 */
public final class FakeTooltipAddon {

  static final String LINE = "Fake addon line";
  static final String FAILURE = "fake addon extension failed";

  static volatile boolean lineEnabled;
  static volatile boolean throwEnabled;

  @SubscribeEvent
  public void onRegister(RegisterDescriptionLayoutEvent event) {
    event.register(
        (description, tooltip) -> {
          if (!lineEnabled) {
            return;
          }
          description.insertLine(
              description.texts().size(),
              new DescriptionLine() {
                @Override
                public void render(int lineX, int lineY, int mouseX, int mouseY) {
                  DescriptionHelper.text(LINE, lineX, lineY);
                }

                @Override
                public String getText() {
                  return LINE;
                }
              });
        });
    event.register(
        (description, tooltip) -> {
          if (throwEnabled) {
            throw new IllegalStateException(FAILURE);
          }
        });
  }
}
