package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Keeps the chat the client receives, so a scenario can read what a command replied. */
final class ChatRecorder {

  private static final List<ITextComponent> RECEIVED = new CopyOnWriteArrayList<>();

  @SubscribeEvent
  public void onChat(ClientChatReceivedEvent event) {
    RECEIVED.add(event.getMessage());
  }

  static void clear() {
    RECEIVED.clear();
  }

  /** The text of every chat line received since the last clear, in order. */
  static List<String> texts() {
    List<String> texts = new ArrayList<>();
    for (ITextComponent message : RECEIVED) {
      texts.add(message.getUnformattedText());
    }
    return texts;
  }

  /** How many chat lines received since the last clear have the given translation key. */
  static int count(String key) {
    int count = 0;
    for (ITextComponent message : RECEIVED) {
      if (message instanceof TextComponentTranslation
          && key.equals(((TextComponentTranslation) message).getKey())) {
        count++;
      }
    }
    return count;
  }
}
