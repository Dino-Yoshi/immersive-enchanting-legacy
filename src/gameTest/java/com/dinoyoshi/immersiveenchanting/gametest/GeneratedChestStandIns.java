package com.dinoyoshi.immersiveenchanting.gametest;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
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
 * Stand-ins for other mods' generation. Each fills a chest with two vanilla enchanted books at its
 * point of a chunk's population, when the scenario has planned that chunk. A chunk with no plan is
 * left alone. Registered only when the server runs with the generated-chest property.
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
    final Map<Point, Integer> calls = new EnumMap<>(Point.class);
    final Map<Point, BlockPos> chests = new EnumMap<>(Point.class);

    Plan(Point fill) {
      this.fill = fill;
    }
  }

  static void register() {
    MinecraftForge.EVENT_BUS.register(new Listener());
    MinecraftForge.TERRAIN_GEN_BUS.register(new PopulateListener());
    GameRegistry.registerWorldGenerator(new Generator(Point.LOW), LOW_WEIGHT);
    GameRegistry.registerWorldGenerator(new Generator(Point.HIGH), HIGH_WEIGHT);
  }

  static void plan(World world, int chunkX, int chunkZ, Point fill) {
    PLANS.put(key(world, chunkX, chunkZ), new Plan(fill));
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
    BlockPos pos = new BlockPos(chunkX * 16 + point.offset, CHEST_Y, chunkZ * 16 + 2);
    IBlockState state = Blocks.CHEST.getDefaultState();
    world.setBlockState(pos, state, 2);
    TileEntity tile = Blocks.CHEST.createTileEntity(world, state);
    world.setTileEntity(pos, tile);
    ((IInventory) tile).setInventorySlotContents(0, twoEnchantedBooks());
    plan.chests.put(point, pos);
  }

  /** A vanilla enchanted book with sharpness and protection stored in it. */
  private static ItemStack twoEnchantedBooks() {
    ItemStack book =
        ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(Enchantments.SHARPNESS, 1));
    ItemEnchantedBook.addEnchantment(book, new EnchantmentData(Enchantments.PROTECTION, 1));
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
