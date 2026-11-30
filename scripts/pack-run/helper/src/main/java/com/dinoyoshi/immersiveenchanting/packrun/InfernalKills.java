package com.dinoyoshi.immersiveenchanting.packrun;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.world.WorldServer;

/**
 * Kills zombies that Infernal Mobs makes elite, ultra and infernal, under each Immersive Enchanting
 * book mode and three states of Infernal Mobs' drop lists: the pack's own lists, a list of one
 * enchanted book, and the pack's lists without their enchanted books. Each kill records the tier it
 * applied, its champion tier, which must be none, and every stack it dropped. In the book case a
 * carried book, a dropped book and a tossed book stay beside the mob, and each one's NBT is
 * recorded before and after the kill. The lists and the mode are put back when the run ends.
 */
final class InfernalKills {

  private static final String CORE = "atomicstryker.infernalmobs.common.InfernalMobsCore";
  private static final String MOB_MODIFIER = "atomicstryker.infernalmobs.common.MobModifier";
  private static final String[] LISTS = {
    "dropIdListElite", "dropIdListUltra", "dropIdListInfernal"
  };
  private static final int[] TIER_MODIFIERS = {4, 7, 12};

  /** Plain modifiers that neither kill, teleport, explode nor revive. */
  private static final String[] PLAIN_MODIFIERS = {
    "Regen",
    "Sprint",
    "Gravity",
    "Bulwark",
    "Exhaust",
    "Weakness",
    "Poisonous",
    "Rust",
    "Sticky",
    "Webber",
    "Darkness",
    "Cloaking"
  };

  private static final String BOOKS = "books";
  private static final String NO_BOOKS = "nobooks";
  private static final String PACK = "pack";
  private static final String[] CASES = {BOOKS, NO_BOOKS, PACK};
  private static final int KILLS = 10;
  private static final String CARRIED_NAME = "packrun carried book";

  private InfernalKills() {}

  /** Every unit of the run: each mode, case and tier, in the order the record lists them. */
  static List<Unit> units() {
    List<Unit> units = new ArrayList<>();
    for (String mode : BookMode.MODES) {
      for (String caseName : CASES) {
        for (int tier = 1; tier <= LISTS.length; tier++) {
          units.add(new Unit(mode, caseName, tier));
        }
      }
    }
    return units;
  }

  /**
   * Runs one unit on the server thread: its mode and list are set for the kills, and both are put
   * back before it returns, so the server can tick between units.
   */
  static List<String> run(Unit unit, WorldServer world, EntityPlayer player) {
    Object core = Reflect.call(Reflect.type(CORE), null, "instance");
    Field list = Reflect.field(Reflect.type(CORE), LISTS[unit.tier - 1]);
    Object savedList = Reflect.get(list, core);
    Object savedMode = BookMode.save();
    try {
      BookMode.set(unit.mode);
      Reflect.set(list, core, listFor(unit.caseName, savedList));
      return killTier(world, player, core, unit);
    } finally {
      Reflect.set(list, core, savedList);
      BookMode.restore(savedMode);
    }
  }

  /** One mode, drop list case and tier: the pack's, a list of one book, or no books. */
  static final class Unit {
    final String mode;
    final String caseName;
    final int tier;

    Unit(String mode, String caseName, int tier) {
      this.mode = mode;
      this.caseName = caseName;
      this.tier = tier;
    }

    @Override
    public String toString() {
      return mode + " " + caseName + " tier " + tier;
    }
  }

  @SuppressWarnings("unchecked")
  private static Object listFor(String caseName, Object saved) {
    switch (caseName) {
      case BOOKS:
        List<ItemStack> book = new ArrayList<>();
        book.add(new ItemStack(Items.ENCHANTED_BOOK));
        return book;
      case NO_BOOKS:
        return ((List<ItemStack>) saved)
            .stream()
                .filter(stack -> stack.getItem() != Items.ENCHANTED_BOOK)
                .collect(Collectors.toCollection(ArrayList::new));
      default:
        return saved;
    }
  }

  private static List<String> killTier(
      WorldServer world, EntityPlayer player, Object core, Unit unit) {
    String label = String.join("\t", unit.mode, unit.caseName, String.valueOf(unit.tier));
    Map<String, Integer> drops = new TreeMap<>();
    List<String> rows = new ArrayList<>();
    for (int kill = 0; kill < KILLS; kill++) {
      EntityZombie zombie = Zombies.at(world, player, kill);
      ChampionKills.setTier(zombie, 0);
      world.spawnEntity(zombie);
      int modifiers = makeElite(core, zombie, unit.tier);
      rows.add("infernal\t" + label + "\t" + modifiers + "\t" + ChampionKills.actualTier(zombie));
      Books books = unit.caseName.equals(BOOKS) ? Books.place(world, player, zombie) : null;
      Set<Integer> itemsBefore = Drops.itemIds(world);
      Zombies.kill(zombie, player);
      List<ItemStack> stacks = Drops.since(world, itemsBefore);
      if (books != null) {
        rows.addAll(books.check(unit.mode, unit.tier, stacks));
      }
      for (ItemStack stack : stacks) {
        drops.merge(LootRolls.key(stack), stack.getCount(), Integer::sum);
      }
    }
    for (Map.Entry<String, Integer> entry : drops.entrySet()) {
      rows.add("infernaldrop\t" + label + "\t" + entry.getKey() + "\t" + entry.getValue());
    }
    return rows;
  }

  /** Gives the zombie the tier's modifiers, and returns how many it got. */
  private static int makeElite(Object core, EntityZombie zombie, int tier) {
    Class<?> coreType = Reflect.type(CORE);
    // Infernal Mobs may have made the zombie rare when it joined the world.
    Reflect.call(coreType, null, "removeEntFromElites", zombie);
    String names = String.join(" ", Arrays.copyOf(PLAIN_MODIFIERS, TIER_MODIFIERS[tier - 1]));
    Reflect.call(coreType, core, "addEntityModifiersByString", zombie, names);
    Object modifiers = Reflect.call(coreType, null, "getMobModifiers", zombie);
    if (modifiers == null) {
      throw new IllegalStateException("Infernal Mobs made no modifiers for tier " + tier);
    }
    return (Integer) Reflect.call(Reflect.type(MOB_MODIFIER), modifiers, "getModSize");
  }

  /** The book the mob carries, and the two books on the ground beside it, with their NBT. */
  private static final class Books {

    private final WorldServer world;
    private final String carriedNbt;
    private final EntityItem dropped;
    private final String droppedNbt;
    private final EntityItem tossed;
    private final String tossedNbt;

    private Books(WorldServer world, ItemStack carried, EntityItem dropped, EntityItem tossed) {
      this.world = world;
      this.carriedNbt = BookDeaths.nbt(carried);
      this.dropped = dropped;
      this.droppedNbt = BookDeaths.nbt(dropped.getItem());
      this.tossed = tossed;
      this.tossedNbt = BookDeaths.nbt(tossed.getItem());
    }

    /** Places the books. The mob carries its book to a sure drop. */
    static Books place(WorldServer world, EntityPlayer player, EntityZombie zombie) {
      ItemStack carried = BookDeaths.enchantedBook();
      carried.setStackDisplayName(CARRIED_NAME);
      zombie.setHeldItem(EnumHand.MAIN_HAND, carried);
      zombie.setDropChance(EntityEquipmentSlot.MAINHAND, 2F);
      EntityItem dropped =
          new EntityItem(world, zombie.posX, zombie.posY, zombie.posZ, BookDeaths.enchantedBook());
      world.spawnEntity(dropped);
      EntityItem tossed =
          new EntityItem(
              world, zombie.posX + 1, zombie.posY, zombie.posZ, BookDeaths.enchantedBook());
      tossed.setThrower(player.getName());
      tossed.setPickupDelay(40);
      world.spawnEntity(tossed);
      return new Books(world, carried, dropped, tossed);
    }

    /**
     * Records the NBT of each book after the kill and removes the two on the ground. The carried
     * book is taken out of the drops, so it is not counted as a drop.
     */
    List<String> check(String mode, int tier, List<ItemStack> stacks) {
      List<String> rows = new ArrayList<>();
      rows.add(
          String.join(
              "\t", "carried", mode, String.valueOf(tier), carriedNbt, takeCarried(stacks)));
      rows.add(
          String.join(
              "\t",
              "dropped",
              mode,
              String.valueOf(tier),
              droppedNbt,
              BookDeaths.nbt(dropped.getItem())));
      rows.add(
          String.join(
              "\t",
              "tossed",
              mode,
              String.valueOf(tier),
              tossedNbt,
              BookDeaths.nbt(tossed.getItem())));
      world.removeEntity(dropped);
      world.removeEntity(tossed);
      return rows;
    }

    private static String takeCarried(List<ItemStack> stacks) {
      for (Iterator<ItemStack> it = stacks.iterator(); it.hasNext(); ) {
        ItemStack stack = it.next();
        if (stack.hasDisplayName() && CARRIED_NAME.equals(stack.getDisplayName())) {
          it.remove();
          return BookDeaths.nbt(stack);
        }
      }
      return "";
    }
  }
}
