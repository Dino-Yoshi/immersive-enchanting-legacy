package com.dinoyoshi.immersiveenchanting.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BookshelfCheckerTest {

  @BeforeAll
  static void registerShelfFixture() {
    Bootstrap.register();
    ForgeRegistries.BLOCKS.register(
        new Block(Material.WOOD).setRegistryName("inspirations", "bookshelf"));
  }

  @Test
  void sixSlotShelfUnlocksOnlyAncientBooksWithStoredEnchantments() {
    ItemStack ancient = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(ancient, Enchantments.SHARPNESS);
    ItemStack vanilla = new ItemStack(Items.ENCHANTED_BOOK);
    EnchantmentUtil.setStoredEnchantment(vanilla, Enchantments.MENDING);

    assertEquals(
        Arrays.asList("minecraft:sharpness"),
        BookshelfChecker.enchantmentsIn(
            Arrays.asList(
                ItemStack.EMPTY,
                new ItemStack(Items.BOOK),
                ancient,
                vanilla,
                new ItemStack(ModItems.ANCIENT_BOOK),
                new ItemStack(Items.DIAMOND))));
  }

  @Test
  void fourteenSlotShelfUnlocksBothRowsAndKeepsDuplicateEnchantments() throws IOException {
    List<ItemStack> stacks = recordedInspirationsShelf();
    stacks.set(0, ancientBook(Enchantments.SHARPNESS));
    stacks.set(6, ancientBook(Enchantments.MENDING));
    stacks.set(7, new ItemStack(Items.BOOK));
    stacks.set(12, new ItemStack(ModItems.ANCIENT_BOOK));
    stacks.set(13, ancientBook(Enchantments.SHARPNESS));

    assertEquals(
        Arrays.asList("minecraft:sharpness", "minecraft:mending", "minecraft:sharpness"),
        BookshelfChecker.enchantmentsIn(stacks));
  }

  @Test
  void removingAnAncientBookRemovesItsUnlockOnTheNextScan() throws IOException {
    List<ItemStack> stacks = recordedInspirationsShelf();
    stacks.set(13, ancientBook(Enchantments.MENDING));
    assertEquals(Arrays.asList("minecraft:mending"), BookshelfChecker.enchantmentsIn(stacks));

    stacks.set(13, ItemStack.EMPTY);

    assertEquals(Collections.emptyList(), BookshelfChecker.enchantmentsIn(stacks));
  }

  @Test
  void emptyShelvesUnlockNothing() throws IOException {
    assertEquals(
        Collections.emptyList(),
        BookshelfChecker.enchantmentsIn(Collections.nCopies(6, ItemStack.EMPTY)));
    assertEquals(
        Collections.emptyList(), BookshelfChecker.enchantmentsIn(recordedInspirationsShelf()));
  }

  private static ItemStack ancientBook(Enchantment enchantment) {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, enchantment);
    return book;
  }

  private static List<ItemStack> recordedInspirationsShelf() throws IOException {
    try (Reader reader =
        new InputStreamReader(
            BookshelfCheckerTest.class.getResourceAsStream("/fixtures/inspirations-bookshelf.json"),
            StandardCharsets.UTF_8)) {
      JsonArray rows = new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("rows");
      List<ItemStack> stacks = new ArrayList<>();
      for (int row = 0; row < rows.size(); row++) {
        for (int column = 0; column < rows.get(row).getAsJsonArray().size(); column++) {
          assertEquals(stacks.size(), rows.get(row).getAsJsonArray().get(column).getAsInt());
          stacks.add(ItemStack.EMPTY);
        }
      }
      assertEquals(14, stacks.size());
      return stacks;
    }
  }

  @Test
  void inspirationsInventoryInTheRingUnlocksItsAncientBooks() throws IOException {
    List<ItemStack> stacks = recordedInspirationsShelf();
    stacks.set(13, ancientBook(Enchantments.MENDING));
    World world = new ShelfWorld(new BlockPos(2, 0, 0), new InventoryShelf(stacks));

    assertEquals(
        Arrays.asList("minecraft:mending"),
        BookshelfChecker.enchantmentsNear(BlockPos.ORIGIN, world));
  }

  @Test
  void disablingCompatSkipsInspirationsButStillReadsChiseledShelves() throws IOException {
    List<ItemStack> stacks = recordedInspirationsShelf();
    stacks.set(13, ancientBook(Enchantments.MENDING));
    ChiseledBookshelfBlockEntity chiseled = new ChiseledBookshelfBlockEntity();
    chiseled.stock(5, ancientBook(Enchantments.SHARPNESS));
    ShelfWorld world = new ShelfWorld(new BlockPos(2, 0, 0), new InventoryShelf(stacks));
    world.place(new BlockPos(-2, 0, 0), ModBlocks.CHISELED_BOOKSHELF, chiseled);
    assertEquals(
        Arrays.asList("minecraft:sharpness", "minecraft:mending"),
        BookshelfChecker.enchantmentsNear(BlockPos.ORIGIN, world));
    boolean previous = ServerConfig.bookshelves.enableInspirationsBookshelves;
    try {
      ServerConfig.bookshelves.enableInspirationsBookshelves = false;

      assertEquals(
          Arrays.asList("minecraft:sharpness"),
          BookshelfChecker.enchantmentsNear(BlockPos.ORIGIN, world));
    } finally {
      ServerConfig.bookshelves.enableInspirationsBookshelves = previous;
    }
  }

  @Test
  void shelfOutsideTheRingOrInsideTheExcludedColumnUnlocksNothing() throws IOException {
    List<ItemStack> stacks = recordedInspirationsShelf();
    stacks.set(13, ancientBook(Enchantments.MENDING));
    for (BlockPos pos :
        Arrays.asList(
            new BlockPos(3, 0, 0),
            new BlockPos(2, 4, 0),
            new BlockPos(2, -1, 0),
            BlockPos.ORIGIN,
            new BlockPos(1, 3, 1))) {
      assertEquals(
          Collections.emptyList(),
          BookshelfChecker.enchantmentsNear(
              BlockPos.ORIGIN, new ShelfWorld(pos, new InventoryShelf(stacks))),
          pos.toString());
    }
  }

  @Test
  void missingOrNonInventoryShelfTilesUnlockNothing() {
    assertEquals(
        Collections.emptyList(),
        BookshelfChecker.enchantmentsNear(
            BlockPos.ORIGIN, new ShelfWorld(new BlockPos(2, 0, 0), null)));
    assertEquals(
        Collections.emptyList(),
        BookshelfChecker.enchantmentsNear(
            BlockPos.ORIGIN, new ShelfWorld(new BlockPos(2, 0, 0), new TileEntitySign())));
  }

  @Test
  void unrelatedInventoriesNeverUnlockTheirAncientBooks() throws IOException {
    List<ItemStack> stacks = recordedInspirationsShelf();
    stacks.set(13, ancientBook(Enchantments.MENDING));
    BlockPos pos = new BlockPos(2, 0, 0);
    ShelfWorld world = new ShelfWorld(pos, null);
    world.place(pos, Blocks.CHEST, new InventoryShelf(stacks));

    assertEquals(
        Collections.emptyList(), BookshelfChecker.enchantmentsNear(BlockPos.ORIGIN, world));
  }

  @Test
  void creativeShelfStillUnlocksEveryEnchantmentWithCompatDisabled() {
    BlockPos pos = new BlockPos(2, 0, 0);
    ShelfWorld world = new ShelfWorld(pos, null);
    world.place(pos, ModBlocks.CREATIVE_BOOKSHELF, null);
    boolean previous = ServerConfig.bookshelves.enableInspirationsBookshelves;
    try {
      ServerConfig.bookshelves.enableInspirationsBookshelves = false;

      assertEquals(
          new HashSet<>(EnchantmentUtil.registeredIds()),
          new HashSet<>(BookshelfChecker.enchantmentsNear(BlockPos.ORIGIN, world)));
    } finally {
      ServerConfig.bookshelves.enableInspirationsBookshelves = previous;
    }
  }

  @Test
  void disablingAncientBookRequirementStillUnlocksEveryEnchantment() {
    boolean previous = ServerConfig.enchantingtable.disableAncientBookRequirement;
    try {
      ServerConfig.enchantingtable.disableAncientBookRequirement = true;

      assertEquals(
          new HashSet<>(EnchantmentUtil.registeredIds()),
          new HashSet<>(
              BookshelfChecker.enchantmentsNear(
                  BlockPos.ORIGIN, new ShelfWorld(new BlockPos(2, 0, 0), null))));
    } finally {
      ServerConfig.enchantingtable.disableAncientBookRequirement = previous;
    }
  }

  private static final class InventoryShelf extends TileEntityChest {
    private final List<ItemStack> stacks;

    InventoryShelf(List<ItemStack> stacks) {
      this.stacks = stacks;
    }

    @Override
    public int getSizeInventory() {
      return stacks.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
      return stacks.get(slot);
    }
  }

  private static final class ShelfWorld extends World {
    private final Map<BlockPos, IBlockState> blocks = new HashMap<>();
    private final Map<BlockPos, TileEntity> tiles = new HashMap<>();

    ShelfWorld(BlockPos shelfPos, TileEntity shelf) {
      super(null, null, new WorldProviderSurface(), new Profiler(), false);
      place(
          shelfPos,
          ForgeRegistries.BLOCKS.getValue(new ResourceLocation("inspirations:bookshelf")),
          shelf);
    }

    void place(BlockPos pos, Block block, TileEntity tile) {
      blocks.put(pos, block.getDefaultState());
      tiles.put(pos, tile);
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
      return blocks.getOrDefault(pos, Blocks.AIR.getDefaultState());
    }

    @Override
    public TileEntity getTileEntity(BlockPos pos) {
      return tiles.get(pos);
    }

    @Override
    protected IChunkProvider createChunkProvider() {
      throw new UnsupportedOperationException();
    }

    @Override
    protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) {
      return true;
    }
  }

  @Test
  void defaultRadiusVisitsSixteenRingCellsInEachOfFourLayers() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2);

    assertEquals(64, ring.size());
  }

  @Test
  void ringNeverVisitsTheInnerThreeByThreeColumn() {
    for (BlockPos pos : BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2)) {
      assertFalse(Math.abs(pos.getX()) < 2 && Math.abs(pos.getZ()) < 2, pos.toString());
    }
  }

  @Test
  void defaultRingReachesTwoBlocksOutAndUpToTheTopLayerOnly() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2);

    assertTrue(ring.contains(new BlockPos(2, 0, 0)));
    assertTrue(ring.contains(new BlockPos(0, 3, -2)));
    assertFalse(ring.contains(new BlockPos(3, 0, 0)));
    assertFalse(ring.contains(new BlockPos(0, 4, 0)));
    assertFalse(ring.contains(new BlockPos(0, -1, 2)));
  }

  @Test
  void ringNeverVisitsTheCentreOrTheBlocksBesideIt() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 2, 3, 2);

    assertFalse(ring.contains(BlockPos.ORIGIN));
    assertFalse(ring.contains(new BlockPos(1, 0, 0)));
    assertFalse(ring.contains(new BlockPos(1, 0, 1)));
  }

  @Test
  void largerXRadiusWidensTheRingOnlyInX() {
    List<BlockPos> ring = BookshelfChecker.ringAround(BlockPos.ORIGIN, 3, 3, 2);

    assertEquals(104, ring.size());
    assertTrue(ring.contains(new BlockPos(3, 0, 0)));
    assertFalse(ring.contains(new BlockPos(4, 0, 0)));
  }

  @Test
  void ringIsCentredOnTheTablePosition() {
    BlockPos table = new BlockPos(100, 4, -7);
    List<BlockPos> ring = BookshelfChecker.ringAround(table, 2, 0, 2);

    assertTrue(ring.contains(new BlockPos(102, 4, -7)));
    assertEquals(16, ring.size());
  }

  @Test
  void creativeRingLeavesOutTheTopLayer() {
    List<BlockPos> ring = BookshelfChecker.creativeRingAround(BlockPos.ORIGIN, 2, 3, 2);

    assertEquals(48, ring.size());
    assertTrue(ring.contains(new BlockPos(2, 2, 0)));
    assertFalse(ring.contains(new BlockPos(2, 3, 0)));
  }

  @Test
  void creativeRingWithTheSmallestHeightIsTheTableLayerOnly() {
    List<BlockPos> ring = BookshelfChecker.creativeRingAround(BlockPos.ORIGIN, 2, 1, 2);

    assertEquals(16, ring.size());
    assertFalse(ring.contains(new BlockPos(2, 1, 0)));
  }
}
