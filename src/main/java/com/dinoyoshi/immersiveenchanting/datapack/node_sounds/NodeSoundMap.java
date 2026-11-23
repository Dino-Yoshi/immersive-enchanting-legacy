package com.dinoyoshi.immersiveenchanting.datapack.node_sounds;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

/** Node sounds by enchantment ID, read from the jar's {@code node_sounds.json}. */
public final class NodeSoundMap {

  private static final String RESOURCE = "/assets/immersiveenchanting/node_sounds.json";

  private final Map<String, NodeSound> sounds;

  private NodeSoundMap(Map<String, NodeSound> sounds) {
    this.sounds = sounds;
  }

  /** The map shipped in the jar. */
  public static NodeSoundMap bundled() {
    try (InputStream in = NodeSoundMap.class.getResourceAsStream(RESOURCE);
        Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
      return parse(reader);
    } catch (IOException | NullPointerException e) {
      throw new IllegalStateException("cannot read " + RESOURCE, e);
    }
  }

  static NodeSoundMap parse(String json) {
    return parse(new StringReader(json));
  }

  private static NodeSoundMap parse(Reader reader) {
    JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
    JsonObject enchantments = root.getAsJsonObject("enchantments");
    Map<String, NodeSound> sounds = new HashMap<>();
    for (Entry<String, JsonElement> entry : enchantments.entrySet()) {
      JsonObject value = entry.getValue().getAsJsonObject();
      sounds.put(
          entry.getKey(),
          new NodeSound(
              value.get("sound").getAsString(),
              value.get("volume").getAsFloat(),
              value.get("pitch").getAsFloat()));
    }
    return new NodeSoundMap(sounds);
  }

  public boolean contains(String enchantmentId) {
    return sounds.containsKey(enchantmentId);
  }

  /** The node sound for an enchantment, or null when it has none. */
  public NodeSound get(String enchantmentId) {
    return sounds.get(enchantmentId);
  }
}
