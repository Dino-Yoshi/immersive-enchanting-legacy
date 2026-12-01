package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/**
 * Stand-ins for other mods' generation. Each fills a chest at its point of a chunk's population,
 * when the scenario has planned that chunk. A plain plan fills one chest with two vanilla enchanted
 * books. A mixed plan also fills a second chest, full, beside it. A chunk with no plan is left
 * alone. Registered only when the game runs with the generated-chest property.
 */
final class GeneratedChestStandIns {

  static final String PROPERTY = "immersiveenchanting.generatedChestStandIns";
  static final int LOW_WEIGHT = -10;
  static final int HIGH_WEIGHT = 1000;
  static final int CHEST_Y = 64;

  private static final Map<String, Plan> PLANS = new HashMap<>();

  private GeneratedChestStandIns() {}

  /** Where a stand-in fills, with the offset of its chest inside the chunk. */
  enum Point {
    PRE(2),
    POPULATE(6),
    LOW(10),
    HIGH(14);

    final int offset;

    Point(int offset) {
      this.offset = offset;
    }
  }

  /** What one planned chunk does, and what each stand-in saw. */
  static final class Plan {
    final Point fill;
    final boolean mixed;
    final Map<Point, Integer> calls = new EnumMap<>(Point.class);
    final Map<Point, BlockPos> chests = new EnumMap<>(Point.class);
    final Map<Point, BlockPos> fullChests = new EnumMap<>(Point.class);

    Plan(Point fill, boolean mixed) {
      this.fill = fill;
      this.mixed = mixed;
    }
  }

  static void register() {
    MinecraftForge.EVENT_BUS.register(new Listener());
    MinecraftForge.TERRAIN_GEN_BUS.register(new PopulateListener());
    GameRegistry.registerWorldGenerator(new Generator(Point.LOW), LOW_WEIGHT);
    GameRegistry.registerWorldGenerator(new Generator(Point.HIGH), HIGH_WEIGHT);
  }

  static void plan(World world, int chunkX, int chunkZ, Point fill, boolean mixed) {
    PLANS.put(key(world, chunkX, chunkZ), new Plan(fill, mixed));
  }

  static Plan plan(World world, int chunkX, int chunkZ) {
    return PLANS.get(key(world, chunkX, chunkZ));
  }

  static String key(World world, int chunkX, int chunkZ) {
    return world.provider.getDimension() + ":" + chunkX + ":" + chunkZ;
  }

  /** Records one call of a point, and fills the chest when the plan asks for this point. */
  private static void stand(World world, int chunkX, int chunkZ, Point point) {
    Plan plan = plan(world, chunkX, chunkZ);
    if (plan == null) {
      return;
    }
    plan.calls.merge(point, 1, Integer::sum);
    if (plan.fill == point && !plan.chests.containsKey(point)) {
      placeChest(world, plan, chunkX, chunkZ, point);
    }
  }

  private static void placeChest(World world, Plan plan, int chunkX, int chunkZ, Point point) {
    BlockPos pos = chestPos(chunkX, chunkZ, point, 2);
    IInventory chest = setChest(world, pos);
    plan.chests.put(point, pos);
    if (!plan.mixed) {
      chest.setInventorySlotContents(
          0, enchantedBook(Enchantments.SHARPNESS, Enchantments.PROTECTION));
      return;
    }
    fillRoomy(chest);
    BlockPos fullPos = chestPos(chunkX, chunkZ, point, 4);
    fillFull(setChest(world, fullPos));
    plan.fullChests.put(point, fullPos);
  }

  private static BlockPos chestPos(int chunkX, int chunkZ, Point point, int zOffset) {
    return new BlockPos(chunkX * 16 + point.offset, CHEST_Y, chunkZ * 16 + zOffset);
  }

  private static IInventory setChest(World world, BlockPos pos) {
    IBlockState state = Blocks.CHEST.getDefaultState();
    world.setBlockState(pos, state, 2);
    TileEntity tile = Blocks.CHEST.createTileEntity(world, state);
    world.setTileEntity(pos, tile);
    return (IInventory) tile;
  }

  /**
   * Several books, one of them with three enchantments, an Ancient Book, a book with nothing stored
   * and another item, with room to spare.
   */
  private static void fillRoomy(IInventory chest) {
    chest.setInventorySlotContents(
        0, enchantedBook(Enchantments.SHARPNESS, Enchantments.PROTECTION, Enchantments.UNBREAKING));
    chest.setInventorySlotContents(1, enchantedBook(Enchantments.EFFICIENCY));
    chest.setInventorySlotContents(2, ancientBook(Enchantments.MENDING));
    chest.setInventorySlotContents(3, new ItemStack(Items.ENCHANTED_BOOK));
    chest.setInventorySlotContents(4, new ItemStack(Items.DIAMOND));
  }

  /** No empty slot, so a vanilla book in it has no room for its Ancient Books. */
  private static void fillFull(IInventory chest) {
    for (int slot = 0; slot < 26; slot++) {
      chest.setInventorySlotContents(slot, new ItemStack(Blocks.COBBLESTONE));
    }
    chest.setInventorySlotContents(
        26, enchantedBook(Enchantments.SHARPNESS, Enchantments.PROTECTION));
  }

  private static ItemStack enchantedBook(Enchantment... enchantments) {
    ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
    for (Enchantment enchantment : enchantments) {
      ItemEnchantedBook.addEnchantment(book, new EnchantmentData(enchantment, 1));
    }
    return book;
  }

  private static ItemStack ancientBook(Enchantment enchantment) {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    return book;
  }

  /** The stand-in for the populate pre event, on the event bus. */
  public static final class Listener {

    @SubscribeEvent
    public void onPopulatePre(PopulateChunkEvent.Pre event) {
      stand(event.getWorld(), event.getChunkX(), event.getChunkZ(), Point.PRE);
    }
  }

  /**
   * The stand-in for the populate step. Forge posts the populate events on the terrain generation
   * bus, and the overworld posts ANIMALS for every chunk, so only that type counts.
   */
  public static final class PopulateListener {

    @SubscribeEvent
    public void onPopulate(PopulateChunkEvent.Populate event) {
      if (event.getType() == PopulateChunkEvent.Populate.EventType.ANIMALS) {
        stand(event.getWorld(), event.getChunkX(), event.getChunkZ(), Point.POPULATE);
      }
    }
  }

  /** A world generator stand-in at the point given. */
  public static final class Generator implements IWorldGenerator {
    private final Point point;

    Generator(Point point) {
      this.point = point;
    }

    @Override
    public void generate(
        Random random,
        int chunkX,
        int chunkZ,
        World world,
        IChunkGenerator chunkGenerator,
        IChunkProvider chunkProvider) {
      stand(world, chunkX, chunkZ, point);
    }
  }
}
