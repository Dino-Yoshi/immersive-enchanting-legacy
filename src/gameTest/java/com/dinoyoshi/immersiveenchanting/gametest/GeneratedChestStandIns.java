package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.event.GeneratedChestHandler;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockHorizontal;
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
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Stand-ins for other mods' generation, enabled only by the generated-chest test property. */
final class GeneratedChestStandIns {

  static final String PROPERTY = "immersiveenchanting.generatedChestStandIns";
  static final int LOW_WEIGHT = -10;
  static final int HIGH_WEIGHT = 1000;
  static final int CHEST_Y = 64;

  private static final String LOOT_TABLE = "minecraft:chests/stronghold_library";
  private static final long LOOT_SEED = 20261130L;
  private static final Map<String, Plan> PLANS = new HashMap<>();

  private GeneratedChestStandIns() {}

  /** Where a stand-in fills, with the offset of its chest inside the chunk. */
  enum Point {
    PRE(2),
    POPULATE(6),
    LOW(10),
    HIGH(14),
    SPILL(-2),
    /** Fills on the chunk's load event, before the load step, outside any population scope. */
    GENERATED(0),
    /** Fills after the chunk has loaded and populated, outside any population scope. */
    LATE(12),
    /** Fills on the populate post event, after the closer, outside any population scope. */
    POST(8);

    final int offset;

    Point(int offset) {
      this.offset = offset;
    }
  }

  /** What a stand-in does at its fill point. */
  enum Action {
    /** Places a chest holding a vanilla enchanted book. */
    BOOKS,
    /** Places a chest with a vanilla loot table and no items. */
    LOOT,
    /** Places a vanilla book beside the table before assigning a deterministic test loot table. */
    MIXED_LOOT,
    /** Places a book beside a table that fills every remaining ordinary chest slot. */
    MIXED_FULL,
    /** Places a chest with a book, then a second one with a book at the spill point. */
    SPILL,
    /** Places a chest with a book, then requests the target chunk, which populates inside. */
    NEST,
    /** Requests a throwing inner chunk and catches its failure in the outer stand-in. */
    NEST_CATCH,
    /** Opens and fills an inner generated chest while the outer scope remains open. */
    NEST_ACCESS,
    /** Places a chest with a book, then loads the target chunk, which the scenario unloaded. */
    LOAD,
    /** Places a chest with a book, then throws. */
    THROW,
    /** Calls the production closer off-thread while this population scope is open. */
    OFF_THREAD
  }

  /** What one planned chunk does, and what each stand-in saw. */
  static final class Plan {
    final Point fill;
    final boolean mixed;
    final Action action;
    final int targetX;
    final int targetZ;
    final Map<Point, Integer> calls = new EnumMap<>(Point.class);
    final Map<Point, BlockPos> chests = new EnumMap<>(Point.class);
    final Map<Point, BlockPos> fullChests = new EnumMap<>(Point.class);
    boolean fired;
    String nestedFailure = "none";
    String baselineSnapshot = "none";
    String offThreadSnapshot = "none";
    String chestAboveBefore = "unknown";
    boolean chestBlockedBefore;
    boolean nestedLoadedInOuterScope;
    int nestedLateBookSlot = -1;

    Plan(Point fill, Action action, int targetX, int targetZ, boolean mixed) {
      this.fill = fill;
      this.action = action;
      this.targetX = targetX;
      this.targetZ = targetZ;
      this.mixed = mixed;
    }
  }

  static void register() {
    MinecraftForge.EVENT_BUS.register(new Listener());
    MinecraftForge.TERRAIN_GEN_BUS.register(new PopulateListener());
    MinecraftForge.EVENT_BUS.register(new LoadListener());
    MinecraftForge.EVENT_BUS.register(new PostListener());
    GameRegistry.registerWorldGenerator(new Generator(Point.LOW), LOW_WEIGHT);
    GameRegistry.registerWorldGenerator(new Generator(Point.HIGH), HIGH_WEIGHT);
  }

  static void plan(
      World world, int chunkX, int chunkZ, Point fill, Action action, int targetX, int targetZ) {
    PLANS.put(key(world, chunkX, chunkZ), new Plan(fill, action, targetX, targetZ, false));
  }

  static void plan(World world, int chunkX, int chunkZ, Point fill, boolean mixed) {
    PLANS.put(key(world, chunkX, chunkZ), new Plan(fill, Action.BOOKS, chunkX, chunkZ, mixed));
  }

  static Plan plan(World world, int chunkX, int chunkZ) {
    return PLANS.get(key(world, chunkX, chunkZ));
  }

  /**
   * Reads the table and test roll count at provider return, then removes the comparator fixture.
   */
  static String observeDeferredReturn(
      World world, int chunkX, int chunkZ, boolean removeComparator) {
    Plan plan = plan(world, chunkX, chunkZ);
    if (plan == null || plan.action != Action.MIXED_LOOT) {
      return "";
    }
    BlockPos pos = plan.chests.get(plan.fill);
    TileEntity tile = world.getTileEntity(pos);
    String table = LootCommand.lootTableName(tile);
    int rolls = LootRig.deferredRolls();
    if (removeComparator) {
      world.setBlockState(pos.east(), Blocks.AIR.getDefaultState(), 2);
    }
    return "deferredTable="
        + (table.isEmpty() ? "none" : table)
        + " deferredRolls="
        + rolls
        + (rolls == 0 ? "" : " deferredTrace=" + LootRig.deferredTrace());
  }

  static String key(World world, int chunkX, int chunkZ) {
    return world.provider.getDimension() + ":" + chunkX + ":" + chunkZ;
  }

  /** Requests a chunk and the three neighbours that populating it needs, as the command does. */
  static void requestChunks(World world, int chunkX, int chunkZ) {
    for (int dx = 0; dx <= 1; dx++) {
      for (int dz = 0; dz <= 1; dz++) {
        world.getChunkProvider().provideChunk(chunkX + dx, chunkZ + dz);
      }
    }
  }

  /** Acts for the late point, once the requested chunks have loaded and populated. */
  static void late(World world, int chunkX, int chunkZ) {
    stand(world, chunkX, chunkZ, Point.LATE);
  }

  /** Records one call of a point, and acts once when the plan's fill point is reached. */
  private static void stand(World world, int chunkX, int chunkZ, Point point) {
    Plan plan = plan(world, chunkX, chunkZ);
    if (plan == null) {
      return;
    }
    plan.calls.merge(point, 1, Integer::sum);
    if (plan.fill != point || plan.fired) {
      return;
    }
    plan.fired = true;
    switch (plan.action) {
      case BOOKS:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        break;
      case LOOT:
        placeLootChest(world, plan, chunkX, chunkZ, point);
        break;
      case MIXED_LOOT:
        placeMixedLootChest(world, plan, chunkX, chunkZ, point);
        break;
      case MIXED_FULL:
        placeMixedFullChest(world, plan, chunkX, chunkZ, point);
        break;
      case SPILL:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        placeBookChest(world, plan, chunkX, chunkZ, Point.SPILL);
        break;
      case NEST:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        requestChunks(world, plan.targetX, plan.targetZ);
        break;
      case NEST_ACCESS:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        requestChunks(world, plan.targetX, plan.targetZ);
        Plan inner = plan(world, plan.targetX, plan.targetZ);
        if (inner == null || inner.action != Action.MIXED_LOOT) {
          throw new IllegalStateException("the nested mixed-chest plan is missing");
        }
        BlockPos innerPos = inner.chests.get(inner.fill);
        TileEntity innerTile = world.getTileEntity(innerPos);
        if (!(innerTile instanceof TileEntityChest)) {
          throw new IllegalStateException("the nested mixed chest was not placed");
        }
        TileEntityChest innerChest = (TileEntityChest) innerTile;
        innerChest.getStackInSlot(0);
        int lateBookSlot = 8;
        while (lateBookSlot < innerChest.getSizeInventory()
            && !innerChest.getStackInSlot(lateBookSlot).isEmpty()) {
          lateBookSlot++;
        }
        if (lateBookSlot == innerChest.getSizeInventory()) {
          throw new IllegalStateException("the nested chest has no room for the player book");
        }
        innerChest.setInventorySlotContents(lateBookSlot, vanillaBook());
        inner.baselineSnapshot = snapshot(innerChest);
        inner.nestedLateBookSlot = lateBookSlot;
        inner.nestedLoadedInOuterScope = world.loadedTileEntityList.contains(innerChest);
        break;
      case NEST_CATCH:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        try {
          requestChunks(world, plan.targetX, plan.targetZ);
        } catch (RuntimeException e) {
          plan.nestedFailure = e.getClass().getSimpleName();
        }
        break;
      case LOAD:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        world.getChunkProvider().provideChunk(plan.targetX, plan.targetZ);
        break;
      case THROW:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        throw new IllegalStateException("the stand-in throws on purpose");
      case OFF_THREAD:
        placeBookChest(world, plan, chunkX, chunkZ, point);
        Thread thread =
            new Thread(
                () ->
                    new GeneratedChestHandler.Closer()
                        .generate(null, chunkX, chunkZ, world, null, null));
        thread.start();
        try {
          thread.join();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
          throw new IllegalStateException("off-thread closer was interrupted", e);
        }
        plan.offThreadSnapshot = snapshot(world.getTileEntity(plan.chests.get(point)));
        break;
    }
  }

  private static void placeBookChest(World world, Plan plan, int chunkX, int chunkZ, Point point) {
    BlockPos pos = pointPos(chunkX, chunkZ, point);
    if (plan.mixed) {
      fillRoomy(placeChest(world, pos));
      BlockPos fullPos = fullChestPos(chunkX, chunkZ, point);
      fillFull(placeChest(world, fullPos));
      plan.fullChests.put(point, fullPos);
    } else {
      placeBookChest(world, pos);
    }
    plan.chests.put(point, pos);
    plan.baselineSnapshot = snapshot(world.getTileEntity(pos));
  }

  /** Places a chest holding a vanilla enchanted book, as a player would. */
  static void placeBookChest(World world, BlockPos pos) {
    TileEntityChest chest = placeChest(world, pos);
    chest.setInventorySlotContents(0, vanillaBook());
  }

  private static void placeLootChest(World world, Plan plan, int chunkX, int chunkZ, Point point) {
    BlockPos pos = pointPos(chunkX, chunkZ, point);
    TileEntityChest chest = placeChest(world, pos);
    chest.setLootTable(new ResourceLocation(LOOT_TABLE), LOOT_SEED);
    plan.chests.put(point, pos);
  }

  private static void placeMixedLootChest(
      World world, Plan plan, int chunkX, int chunkZ, Point point) {
    BlockPos pos = pointPos(chunkX, chunkZ, point);
    TileEntityChest chest = placeChest(world, pos);
    plan.chestAboveBefore = world.getBlockState(pos.up()).toString();
    plan.chestBlockedBefore = ((BlockChest) Blocks.CHEST).getLockableContainer(world, pos) == null;
    world.setBlockState(pos.up(), Blocks.AIR.getDefaultState(), 2);
    BlockPos comparator = pos.east();
    world.setBlockState(comparator.down(), Blocks.STONE.getDefaultState(), 2);
    world.setBlockState(
        comparator,
        Blocks.UNPOWERED_COMPARATOR
            .getDefaultState()
            .withProperty(BlockHorizontal.FACING, EnumFacing.WEST),
        2);
    chest.setInventorySlotContents(0, vanillaBook());
    chest.setInventorySlotContents(3, new ItemStack(Items.ENCHANTED_BOOK));
    chest.setInventorySlotContents(2, ancientBook(Enchantments.MENDING));
    chest.setInventorySlotContents(4, new ItemStack(Items.DIAMOND));
    plan.baselineSnapshot = snapshot(chest);
    chest.setLootTable(new ResourceLocation(LootRig.DEFERRED), LOOT_SEED);
    plan.chests.put(point, pos);
  }

  private static void placeMixedFullChest(
      World world, Plan plan, int chunkX, int chunkZ, Point point) {
    BlockPos pos = pointPos(chunkX, chunkZ, point);
    TileEntityChest chest = placeChest(world, pos);
    chest.setInventorySlotContents(0, vanillaBook());
    plan.baselineSnapshot = snapshot(chest);
    chest.setLootTable(new ResourceLocation("immersiveenchanting:deferred_full"), LOOT_SEED);
    plan.chests.put(point, pos);
  }

  private static TileEntityChest placeChest(World world, BlockPos pos) {
    IBlockState state = Blocks.CHEST.getDefaultState();
    world.setBlockState(pos, state, 2);
    TileEntity tile = Blocks.CHEST.createTileEntity(world, state);
    world.setTileEntity(pos, tile);
    return (TileEntityChest) tile;
  }

  private static String snapshot(TileEntity tile) {
    if (!(tile instanceof IInventory)) {
      return "none";
    }
    IInventory inventory = (IInventory) tile;
    java.util.List<String> stacks = new ArrayList<>();
    for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
      ItemStack stack = inventory.getStackInSlot(slot);
      if (!stack.isEmpty()) {
        stacks.add(slot + ":" + stack.serializeNBT());
      }
    }
    return String.join(";", stacks);
  }

  private static void fillRoomy(IInventory chest) {
    chest.setInventorySlotContents(
        0, enchantedBook(Enchantments.SHARPNESS, Enchantments.PROTECTION, Enchantments.UNBREAKING));
    chest.setInventorySlotContents(1, enchantedBook(Enchantments.EFFICIENCY));
    chest.setInventorySlotContents(2, ancientBook(Enchantments.MENDING));
    chest.setInventorySlotContents(3, new ItemStack(Items.ENCHANTED_BOOK));
    chest.setInventorySlotContents(4, new ItemStack(Items.DIAMOND));
  }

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

  private static BlockPos pointPos(int chunkX, int chunkZ, Point point) {
    return new BlockPos(chunkX * 16 + point.offset, CHEST_Y, chunkZ * 16 + 2);
  }

  /** A vanilla enchanted book with sharpness and protection stored in it. */
  static ItemStack vanillaBook() {
    ItemStack book =
        ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(Enchantments.SHARPNESS, 1));
    ItemEnchantedBook.addEnchantment(book, new EnchantmentData(Enchantments.PROTECTION, 1));
    return book;
  }

  private static BlockPos fullChestPos(int chunkX, int chunkZ, Point point) {
    return new BlockPos(chunkX * 16 + point.offset, CHEST_Y, chunkZ * 16 + 4);
  }

  /** The stand-in for the populate pre event, on the event bus. */
  public static final class Listener {

    @SubscribeEvent
    public void onPopulatePre(PopulateChunkEvent.Pre event) {
      stand(event.getWorld(), event.getChunkX(), event.getChunkZ(), Point.PRE);
    }
  }

  /**
   * The stand-in for a chunk load. It runs before the mod's own load step, which is what a
   * structure built during chunk generation looks like to the mod.
   */
  public static final class LoadListener {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onChunkLoad(ChunkEvent.Load event) {
      Chunk chunk = event.getChunk();
      stand(chunk.getWorld(), chunk.x, chunk.z, Point.GENERATED);
    }
  }

  /** The stand-in for the end of the populate step, which runs after every world generator. */
  public static final class PostListener {

    @SubscribeEvent
    public void onPopulatePost(PopulateChunkEvent.Post event) {
      stand(event.getWorld(), event.getChunkX(), event.getChunkZ(), Point.POST);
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
