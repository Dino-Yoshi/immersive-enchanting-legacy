package com.dinoyoshi.immersiveenchanting.datapack.mod_icons;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostStreams;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** The item drawn on each mod filter node, by mod id, read from a JSON object of ids to items. */
public final class ModIconMap {

  static final String RESOURCE = "/assets/immersiveenchanting/mod_icons.json";
  static final String FALLBACK_ITEM = "immersiveenchanting:ancient_book";

  private final Map<String, String> items;
  private final Set<String> warned = new HashSet<>();

  private ModIconMap(Map<String, String> items) {
    this.items = items;
  }

  /** The map shipped in the jar. */
  public static ModIconMap bundled() {
    try (InputStream in = ModIconMap.class.getResourceAsStream(RESOURCE);
        Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
      return read(reader);
    } catch (IOException | NullPointerException e) {
      throw new IllegalStateException("cannot read " + RESOURCE, e);
    }
  }

  /** Parses the file's text, or throws IllegalArgumentException when it is not a map of strings. */
  public static ModIconMap parse(String json) {
    return read(new StringReader(json));
  }

  /**
   * The map in the file at path, or the bundled map when there is no file. A file that does not
   * parse also gives the bundled map, with an error logged.
   */
  public static ModIconMap load(Path path) {
    if (!Files.exists(path)) {
      return bundled();
    }
    try {
      return parseOrBundled(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
    } catch (IOException e) {
      ImmersiveEnchanting.LOGGER.error("Using the bundled mod icons: cannot read " + path, e);
      return bundled();
    }
  }

  /** The parsed text, or the bundled map with an error logged when the text is broken. */
  public static ModIconMap parseOrBundled(String json) {
    try {
      return parse(json);
    } catch (IllegalArgumentException e) {
      ImmersiveEnchanting.LOGGER.error("Using the bundled mod icons: " + e.getMessage(), e);
      return bundled();
    }
  }

  private static ModIconMap read(Reader reader) {
    try {
      Map<String, String> items = new HashMap<>();
      for (Entry<String, JsonElement> entry :
          new JsonParser().parse(reader).getAsJsonObject().entrySet()) {
        JsonElement value = entry.getValue();
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
          throw new IllegalArgumentException(entry.getKey() + " is not an item id");
        }
        items.put(entry.getKey(), value.getAsString());
      }
      return new ModIconMap(items);
    } catch (RuntimeException e) {
      throw new IllegalArgumentException("the mod icon file is not a map of item ids", e);
    }
  }

  /** Writes every entry, for the server to send a client its copy of the map. */
  public void write(ByteBuf buf) {
    buf.writeInt(items.size());
    for (Entry<String, String> entry : items.entrySet()) {
      CostStreams.writeString(buf, entry.getKey());
      CostStreams.writeString(buf, entry.getValue());
    }
  }

  /** Reads a map written by {@link #write}. */
  public static ModIconMap read(ByteBuf buf) {
    int size = buf.readInt();
    Map<String, String> items = new HashMap<>();
    for (int i = 0; i < size; i++) {
      String modId = CostStreams.readString(buf);
      items.put(modId, CostStreams.readString(buf));
    }
    return new ModIconMap(items);
  }

  /**
   * The item id for a mod's node: its entry, or the Ancient Book when it has none. Empty when that
   * item does not exist, with a warning logged once per mod.
   */
  public Optional<String> itemFor(String modId, Predicate<String> hasItem) {
    String id = items.getOrDefault(modId, FALLBACK_ITEM);
    if (hasItem.test(id)) {
      return Optional.of(id);
    }
    if (warned.add(modId)) {
      ImmersiveEnchanting.LOGGER.warn(
          "The mod icon for " + modId + " names " + id + ", which does not exist");
    }
    return Optional.empty();
  }
}
