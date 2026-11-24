package com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Writes cost data to bytes for the login sync, and reads it back. Levels are written in order. */
public final class CostStreams {

  private CostStreams() {}

  public static void writeCostData(ByteBuf buf, CostData data) {
    buf.writeBoolean(data.enabled());
    Map<Integer, CostHolder> levels = new TreeMap<>(data.levelCosts().levels());
    buf.writeInt(levels.size());
    for (Map.Entry<Integer, CostHolder> entry : levels.entrySet()) {
      buf.writeInt(entry.getKey());
      List<Cost> costs = entry.getValue().costs();
      buf.writeInt(costs.size());
      for (Cost cost : costs) {
        writeCost(buf, cost);
      }
    }
  }

  public static CostData readCostData(ByteBuf buf) {
    boolean enabled = buf.readBoolean();
    int levelCount = buf.readInt();
    Map<Integer, CostHolder> levels = new HashMap<>();
    for (int i = 0; i < levelCount; i++) {
      int level = buf.readInt();
      int costCount = buf.readInt();
      List<Cost> costs = new ArrayList<>(costCount);
      for (int j = 0; j < costCount; j++) {
        costs.add(readCost(buf));
      }
      levels.put(level, new CostHolder(costs));
    }
    return new CostData(enabled, new CostLevels(levels));
  }

  public static void writeString(ByteBuf buf, String text) {
    byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
    buf.writeInt(bytes.length);
    buf.writeBytes(bytes);
  }

  public static String readString(ByteBuf buf) {
    byte[] bytes = new byte[buf.readInt()];
    buf.readBytes(bytes);
    return new String(bytes, StandardCharsets.UTF_8);
  }

  private static void writeCost(ByteBuf buf, Cost cost) {
    ItemCost item = cost.itemCost();
    buf.writeBoolean(item.tag() != null);
    if (item.tag() != null) {
      writeString(buf, item.tag());
    }
    buf.writeInt(item.count());
    buf.writeInt(item.refs().size());
    for (ItemRef ref : item.refs()) {
      writeString(buf, ref.id());
      buf.writeInt(ref.meta());
    }
    buf.writeInt(cost.xpLevels());
  }

  private static Cost readCost(ByteBuf buf) {
    boolean hasTag = buf.readBoolean();
    String tag = hasTag ? readString(buf) : null;
    int count = buf.readInt();
    int refCount = buf.readInt();
    List<ItemRef> refs = new ArrayList<>(refCount);
    for (int i = 0; i < refCount; i++) {
      String id = readString(buf);
      refs.add(ItemRef.of(id, buf.readInt()));
    }
    int xpLevels = buf.readInt();
    ItemCost item = hasTag ? ItemCost.ofTag(tag, count) : ItemCost.ofItems(refs, count);
    return new Cost(item, xpLevels);
  }
}
