package com.dinoyoshi.immersiveenchanting.datapack.node_sounds;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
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
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

/** Node sounds by enchantment ID, read from the client's {@code node_sounds.json}. */
public final class NodeSoundMap {

  private static final String FILE_NAME = "node_sounds.json";
  private static final String RESOURCE = "/assets/immersiveenchanting/" + FILE_NAME;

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

  /**
   * The file the resource manager picks, which replaces the bundled one entirely. Falls back to the
   * bundled map when the file cannot be read or does not parse.
   */
  public static NodeSoundMap load(IResourceManager resources) {
    ResourceLocation location = new ResourceLocation(ImmersiveEnchanting.MODID, FILE_NAME);
    try (IResource resource = resources.getResource(location);
        Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
      return parseOrBundled(reader, location.toString());
    } catch (IOException e) {
      ImmersiveEnchanting.LOGGER.error(
          "Cannot read {}, using the bundled node sounds: {}", location, e.getMessage());
      return bundled();
    }
  }

  static NodeSoundMap parseOrBundled(Reader reader, String name) {
    try {
      return parse(reader);
    } catch (RuntimeException e) {
      ImmersiveEnchanting.LOGGER.error(
          "Cannot parse {}, using the bundled node sounds: {}", name, e.getMessage());
      return bundled();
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
