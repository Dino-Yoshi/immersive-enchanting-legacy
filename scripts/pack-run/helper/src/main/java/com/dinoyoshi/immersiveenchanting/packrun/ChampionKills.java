package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;

/**
 * Spawns zombies that Champions makes champions of a requested tier, kills each one with the player
 * under every loot source, config case and Immersive Enchanting book mode, and records the tier
 * each one spawned at and every stack it dropped. Both mods' settings are changed through
 * reflection, so this does not depend on their code, and they are put back when the run ends.
 */
final class ChampionKills {

  private static final int TIERS = 5;
  private static final int TABLE_KILLS = 10;
  private static final int CONFIG_KILLS = 5;
  private static final String CAPABILITY = "champions:championship";
  private static final String CHAMPIONS_CONFIG = "c4.champions.common.config.ConfigHandler";
  private static final String CHAMPIONS_HELPER = "c4.champions.common.util.ChampionHelper";
  private static final String BOOK_CONFIG = "com.dinoyoshi.immersiveenchanting.config.ServerConfig";
  private static final String BOOK_LOOT_CONFIG =
      "com.dinoyoshi.immersiveenchanting.config.ServerConfig$Loot";
  private static final String[] BOOK_MODES = {"REPLACE", "REMOVE", "KEEP"};
  private static final String BOOK = "minecraft:book";
  private static final String ENCHANTED_BOOK = "minecraft:enchanted_book";
  private static final String UNKNOWN_ITEM = "packrun:missing_item";

  private ChampionKills() {}

  /** Must run on the server thread. */
  static List<String> run(MinecraftServer server, WorldServer world, EntityPlayer player) {
    server.setDifficultyForAllWorlds(EnumDifficulty.HARD);
    Object loot = get(field(BOOK_CONFIG, "loot"), null);
    Field bookMode = field(BOOK_LOOT_CONFIG, "enchantedBookLootMode");
    Field lootSource = field(CHAMPIONS_CONFIG, "lootSource");
    Field lootDrops = field(CHAMPIONS_CONFIG, "lootDrops");
    Field parsedDrops = field(CHAMPIONS_HELPER, "drops");
    Object savedMode = get(bookMode, loot);
    Object savedSource = get(lootSource, null);
    Object savedDrops = get(lootDrops, null);
    List<String> rows = new ArrayList<>();
    try {
      for (String mode : BOOK_MODES) {
        set(bookMode, loot, constant(bookMode.getType(), mode));
        for (Setup setup : setups()) {
          set(lootSource, null, constant(lootSource.getType(), setup.source));
          set(lootDrops, null, setup.lootDrops);
          parseDrops(parsedDrops);
          rows.addAll(killTiers(world, player, mode, setup));
        }
      }
    } finally {
      set(lootSource, null, savedSource);
      set(lootDrops, null, savedDrops);
      parseDrops(parsedDrops);
      set(bookMode, loot, savedMode);
    }
    return rows;
  }

  private static List<Setup> setups() {
    List<Setup> setups = new ArrayList<>();
    setups.add(new Setup("LOOT_TABLE", "table", TABLE_KILLS, new String[0]));
    for (String source : new String[] {"CONFIG", "BOTH"}) {
      setups.add(new Setup(source, "plain", CONFIG_KILLS, entriesPerTier(BOOK, true)));
      setups.add(new Setup(source, "stored", CONFIG_KILLS, entriesPerTier(ENCHANTED_BOOK, false)));
      setups.add(new Setup(source, "empty", CONFIG_KILLS, new String[0]));
      setups.add(new Setup(source, "unknown", CONFIG_KILLS, entriesPerTier(UNKNOWN_ITEM, false)));
    }
    return setups;
  }

  /** One weight-1 entry per tier, in Champions' config format. */
  private static String[] entriesPerTier(String item, boolean enchant) {
    String[] entries = new String[TIERS];
    for (int tier = 1; tier <= TIERS; tier++) {
      entries[tier - 1] = tier + ";" + item + ";0;1;" + enchant + ";1";
    }
    return entries;
  }

  private static List<String> killTiers(
      WorldServer world, EntityPlayer player, String mode, Setup setup) {
    String label = String.join("\t", mode, setup.source, setup.name);
    List<String> rows = new ArrayList<>();
    for (int tier = 1; tier <= TIERS; tier++) {
      Map<String, Integer> drops = new TreeMap<>();
      for (int kill = 0; kill < setup.kills; kill++) {
        EntityZombie zombie = spawn(world, player, tier, kill);
        Set<Integer> itemsBefore = itemIds(world);
        zombie.attackEntityFrom(DamageSource.causePlayerDamage(player), Float.MAX_VALUE);
        rows.add("champion\t" + label + "\t" + tier + "\t" + actualTier(zombie));
        collectDrops(world, itemsBefore, drops);
      }
      for (Map.Entry<String, Integer> entry : drops.entrySet()) {
        rows.add("drop\t" + label + "\t" + tier + "\t" + entry.getKey() + "\t" + entry.getValue());
      }
    }
    return rows;
  }

  private static EntityZombie spawn(WorldServer world, EntityPlayer player, int tier, int kill) {
    BlockPos ground =
        world.getTopSolidOrLiquidBlock(
            new BlockPos(player.posX + kill * 2 - 9, 0, player.posZ + 8));
    EntityZombie zombie = new EntityZombie(world);
    zombie.readFromNBT(championNbt(tier));
    zombie.setLocationAndAngles(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0F, 0F);
    world.spawnEntity(zombie);
    return zombie;
  }

  private static NBTTagCompound championNbt(int tier) {
    NBTTagCompound championship = new NBTTagCompound();
    championship.setInteger("tier", tier);
    NBTTagCompound caps = new NBTTagCompound();
    caps.setTag(CAPABILITY, championship);
    NBTTagCompound nbt = new NBTTagCompound();
    nbt.setTag("ForgeCaps", caps);
    return nbt;
  }

  private static int actualTier(EntityZombie zombie) {
    NBTTagCompound nbt = new NBTTagCompound();
    zombie.writeToNBT(nbt);
    return nbt.getCompoundTag("ForgeCaps").getCompoundTag(CAPABILITY).getInteger("tier");
  }

  private static Set<Integer> itemIds(WorldServer world) {
    Set<Integer> ids = new HashSet<>();
    for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
      ids.add(item.getEntityId());
    }
    return ids;
  }

  /** Counts the stacks of the items a kill dropped, then removes them from the world. */
  private static void collectDrops(
      WorldServer world, Set<Integer> itemsBefore, Map<String, Integer> drops) {
    for (EntityItem item : world.getEntities(EntityItem.class, item -> true)) {
      if (itemsBefore.contains(item.getEntityId()) || item.isDead) {
        continue;
      }
      ItemStack stack = item.getItem();
      if (!stack.isEmpty()) {
        drops.merge(LootRolls.key(stack), stack.getCount(), Integer::sum);
      }
      world.removeEntity(item);
    }
  }

  /** Champions only adds to its drop map when it parses the list, so the map is cleared first. */
  private static void parseDrops(Field parsedDrops) {
    ((Map<?, ?>) get(parsedDrops, null)).clear();
    try {
      Class.forName(CHAMPIONS_HELPER).getMethod("parseConfigs").invoke(null);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Field field(String className, String name) {
    try {
      Field field = Class.forName(className).getDeclaredField(name);
      field.setAccessible(true);
      return field;
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Object get(Field field, Object target) {
    try {
      return field.get(target);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void set(Field field, Object target, Object value) {
    try {
      field.set(target, value);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Object constant(Class<?> type, String name) {
    for (Object value : type.getEnumConstants()) {
      if (((Enum<?>) value).name().equals(name)) {
        return value;
      }
    }
    throw new IllegalArgumentException("no " + name + " in " + type.getName());
  }

  /** One loot setup: its source, the case name the record gives it, its kills and its list. */
  private static final class Setup {
    private final String source;
    private final String name;
    private final int kills;
    private final String[] lootDrops;

    Setup(String source, String name, int kills, String[] lootDrops) {
      this.source = source;
      this.name = name;
      this.kills = kills;
      this.lootDrops = lootDrops;
    }
  }
}
