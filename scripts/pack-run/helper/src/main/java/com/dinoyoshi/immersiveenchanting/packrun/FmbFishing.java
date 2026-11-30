package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;

/**
 * Puts Fishing Made Better's catch state in place for one catch: a fish in the chunk's population
 * and the player's fishing data that its catch code reads. The mod's own handler then rolls the
 * treasure and drops from its loot table, so the drop is the mod's, not the helper's.
 */
final class FmbFishing {

  private static final String HOOK = "fishingmadebetter:hook_basic";
  private static final int ALWAYS_TREASURE = 1000;
  private static final String PACKAGE = "net.theawesomegem.fishingmadebetter.common.";
  private static final String CONFIG = PACKAGE + "configuration.ConfigurationManager";
  private static final String FISH_CONFIG = PACKAGE + "configuration.CustomConfigurationHandler";
  private static final String ROD = PACKAGE + "item.fishingrod.ItemBetterFishingRod";
  private static final String SERVER_CONFIG = CONFIG + "$ServerConfig";
  private static final String FISHING_CAP =
      PACKAGE + "capability.fishing.FishingCapabilityProvider";
  private static final String CHUNK_CAP = PACKAGE + "capability.world.ChunkCapabilityProvider";
  private static final String FISHING_DATA = PACKAGE + "capability.fishing.IFishingData";
  private static final String CHUNK_DATA = PACKAGE + "capability.world.IChunkFishingData";
  private static final String POPULATION = PACKAGE + "capability.world.PopulationData";
  private static final String CAUGHT = PACKAGE + "data.FishCaughtData";

  private FmbFishing() {}

  /**
   * Makes every catch skip the minigame and always roll the treasure: the roll is 0 to 100, and a
   * treasure comes when it is under the base chance plus the hook's modifier. Returns the values to
   * restore.
   */
  static Object[] configure() {
    Object server = Reflect.get(Reflect.field(Reflect.type(CONFIG), "server"), null);
    Class<?> type = Reflect.type(SERVER_CONFIG);
    Object[] saved = {
      Reflect.get(Reflect.field(type, "skipMinigame"), server),
      Reflect.get(Reflect.field(type, "baseTreasureChance"), server)
    };
    Reflect.set(Reflect.field(type, "skipMinigame"), server, true);
    Reflect.set(Reflect.field(type, "baseTreasureChance"), server, ALWAYS_TREASURE);
    return saved;
  }

  static void restore(Object[] saved) {
    Object server = Reflect.get(Reflect.field(Reflect.type(CONFIG), "server"), null);
    Class<?> type = Reflect.type(SERVER_CONFIG);
    Reflect.set(Reflect.field(type, "skipMinigame"), server, saved[0]);
    Reflect.set(Reflect.field(type, "baseTreasureChance"), server, saved[1]);
  }

  /** A wooden rod with a basic hook, which the mod's catch code reads. */
  static ItemStack rod(Item rod) {
    ItemStack stack = new ItemStack(rod);
    Item hook = Item.REGISTRY.getObject(new ResourceLocation(HOOK));
    if (hook == null) {
      throw new IllegalStateException("no item " + HOOK);
    }
    Reflect.call(Reflect.type(ROD), null, "setHookItem", stack, hook);
    return stack;
  }

  /**
   * Sets the fishing state for one catch of the hook: the first fish of the mod's fish list, with
   * its population in the chunk. Call again before each catch.
   */
  @SuppressWarnings("unchecked")
  static void arm(WorldServer world, EntityPlayer player, EntityFishHook hook) {
    Object fishing = player.getCapability(capability(FISHING_CAP, "FISHING_DATA_CAP"), null);
    Object chunk =
        world
            .getChunk(hook.getPosition())
            .getCapability(capability(CHUNK_CAP, "CHUNK_FISHING_DATA_CAP"), null);
    Object caught = caught();
    String fishId = (String) Reflect.get(Reflect.field(Reflect.type(CAUGHT), "fishId"), caught);
    Map<String, Object> fishes =
        (Map<String, Object>) callData(CHUNK_DATA, chunk, "getFishes", world.getTotalWorldTime());
    Object population = fishes.get(fishId);
    if (population == null || quantity(population) == 0) {
      fishes.put(fishId, newInstance(POPULATION, fishId, 10, 0, 0L));
    }
    callData(FISHING_DATA, fishing, "setFishCaughtData", caught);
    callData(FISHING_DATA, fishing, "setFishing", true);
  }

  private static int quantity(Object population) {
    return (Integer) callData(POPULATION, population, "getQuantity");
  }

  /** The catch of the mod's first fish, by its id: the fish list is sorted by key. */
  @SuppressWarnings("unchecked")
  private static Object caught() {
    Map<String, ?> fishList =
        (Map<String, ?>) Reflect.get(Reflect.field(Reflect.type(FISH_CONFIG), "fishDataMap"), null);
    if (fishList == null || fishList.isEmpty()) {
      throw new IllegalStateException("the mod has no fish");
    }
    Object fishData = new TreeMap<>(fishList).firstEntry().getValue();
    return Reflect.call(Reflect.type(CAUGHT), null, "fromFishData", fishData, new Random());
  }

  private static Capability<?> capability(String className, String field) {
    return (Capability<?>) Reflect.get(Reflect.field(Reflect.type(className), field), null);
  }

  private static Object callData(String type, Object target, String name, Object... args) {
    return Reflect.call(Reflect.type(type), target, name, args);
  }

  private static Object newInstance(String className, Object... args) {
    try {
      for (Constructor<?> constructor : Reflect.type(className).getConstructors()) {
        if (constructor.getParameterCount() == args.length) {
          return constructor.newInstance(args);
        }
      }
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
    throw new IllegalStateException("no constructor of " + className + " for " + args.length);
  }
}
