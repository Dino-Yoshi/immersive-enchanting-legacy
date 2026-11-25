package com.dinoyoshi.immersiveenchanting.structure;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;

/**
 * Pastes a pending library in one go. The height is the ground at the footprint's centre, and the
 * terrain under and around the footprint is filled as a beard. Chiseled bookshelves that already
 * stand in the footprint are left alone, so their books stay where they are. The shelves the paste
 * places are stocked, as {@link ShelfFill} rolls them.
 */
public final class LibraryBuilder {

  /** Deepest the beard fills under the footprint, in blocks. */
  static final int FILL_DEPTH = 16;

  /** Width of the skirt around the footprint. Its fill depth tapers from the footprint outwards. */
  static final int SKIRT = 4;

  private static final int CHUNK_RING = 1;

  private LibraryBuilder() {}

  /**
   * Whether every chunk under the footprint, and the ring of chunks around it, is loaded and
   * terrain-populated. Never loads or generates a chunk.
   */
  public static boolean ready(WorldServer world, LibraryRecord record) {
    BlockPos origin = record.origin();
    Rotation rotation = record.rotation();
    int minX = Math.floorDiv(origin.getX(), 16) - CHUNK_RING;
    int maxX = Math.floorDiv(origin.getX() + LibrarySite.sizeX(rotation) - 1, 16) + CHUNK_RING;
    int minZ = Math.floorDiv(origin.getZ(), 16) - CHUNK_RING;
    int maxZ = Math.floorDiv(origin.getZ() + LibrarySite.sizeZ(rotation) - 1, 16) + CHUNK_RING;
    ChunkProviderServer chunks = world.getChunkProvider();
    for (int cx = minX; cx <= maxX; cx++) {
      for (int cz = minZ; cz <= maxZ; cz++) {
        Chunk chunk = chunks.getLoadedChunk(cx, cz);
        if (chunk == null || !chunk.isTerrainPopulated()) {
          return false;
        }
      }
    }
    return true;
  }

  /**
   * Pastes the record's library and marks the record built. The caller checks {@link #ready} first.
   * Running it again on a built library writes the same blocks, and it skips the shelves it finds.
   */
  public static void build(WorldServer world, LibraryRecord record) {
    BlockPos origin = record.origin();
    Rotation rotation = record.rotation();
    int centreX = origin.getX() + LibrarySite.sizeX(rotation) / 2;
    int centreZ = origin.getZ() + LibrarySite.sizeZ(rotation) / 2;
    BlockPos floor = new BlockPos(origin.getX(), surfaceY(world, centreX, centreZ), origin.getZ());

    fillBeard(world, record.type(), floor, rotation);

    Template template = template(world, record.type());
    BlockPos pastePos = template.getZeroPositionWithTransform(floor, Mirror.NONE, rotation);
    PlacementSettings settings =
        new PlacementSettings().setRotation(rotation).setIgnoreEntities(true);
    List<BlockPos> shelves = new ArrayList<>();
    template.addBlocksToWorld(
        world,
        pastePos,
        (level, pos, info) -> {
          if (level.getBlockState(pos).getBlock() == ModBlocks.CHISELED_BOOKSHELF) {
            return null;
          }
          if (info.blockState.getBlock() == ModBlocks.CHISELED_BOOKSHELF) {
            shelves.add(pos.toImmutable());
          }
          return info;
        },
        settings,
        2);
    stockShelves(world, shelves);

    LibraryRecords.of(world).markBuilt(record, floor);
  }

  /**
   * Stocks the shelves the paste placed, and no others. Each shelf rolls its six slots from a
   * random source seeded by the world and the shelf's position, so a rebuild gives the same books.
   */
  private static void stockShelves(WorldServer world, List<BlockPos> shelves) {
    for (BlockPos pos : shelves) {
      TileEntity tile = world.getTileEntity(pos);
      if (!(tile instanceof ChiseledBookshelfBlockEntity)) {
        continue;
      }
      ChiseledBookshelfBlockEntity shelf = (ChiseledBookshelfBlockEntity) tile;
      Random random = ShelfFill.random(world.getSeed(), pos);
      for (int slot = 0; slot < ChiseledBookshelfBlockEntity.SLOTS; slot++) {
        switch (ShelfFill.rollSlot(random)) {
          case ANCIENT_BOOK:
            ItemStack book = ancientBook(random);
            if (!book.isEmpty()) {
              shelf.stock(slot, book);
            }
            break;
          case BOOK:
            shelf.stock(slot, new ItemStack(Items.BOOK));
            break;
          case ARCANE_MEMORIES:
            shelf.stock(slot, new ItemStack(ModItems.MUSIC_DISC_ARCANE_MEMORIES));
            break;
          case BIBLIOCLASM:
            shelf.stock(slot, new ItemStack(ModItems.MUSIC_DISC_BIBLIOCLASM));
            break;
          default:
            break;
        }
      }
    }
  }

  /** An Ancient Book holding a random Enabled enchantment, or empty when none is Enabled. */
  private static ItemStack ancientBook(Random random) {
    String id = CostRegistry.server().randomEnabledEnchantment(random);
    if (id == null) {
      return ItemStack.EMPTY;
    }
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK, 1);
    EnchantmentUtil.setStoredEnchantment(book, Enchantment.getEnchantmentByLocation(id));
    return book;
  }

  /**
   * The height of the first block above the top of the ground at a column. Leaves and wood do not
   * count as ground, so a library is not raised onto a tree.
   */
  public static int surfaceY(World world, int x, int z) {
    for (int y = 255; y >= 0; y--) {
      Material material = world.getBlockState(new BlockPos(x, y, z)).getMaterial();
      if (material.isSolid() && material != Material.LEAVES && material != Material.WOOD) {
        return y + 1;
      }
    }
    return 0;
  }

  /**
   * Fills the ground under the footprint, and under the skirt around it, down to solid ground. A
   * column fills at most FILL_DEPTH blocks in the footprint and less towards the skirt's edge.
   */
  private static void fillBeard(WorldServer world, LibraryType type, BlockPos floor, Rotation rot) {
    IBlockState filler = filler(type);
    int minX = floor.getX();
    int maxX = floor.getX() + LibrarySite.sizeX(rot) - 1;
    int minZ = floor.getZ();
    int maxZ = floor.getZ() + LibrarySite.sizeZ(rot) - 1;
    for (int x = minX - SKIRT; x <= maxX + SKIRT; x++) {
      for (int z = minZ - SKIRT; z <= maxZ + SKIRT; z++) {
        int distance = Math.max(outside(x, minX, maxX), outside(z, minZ, maxZ));
        if (distance > SKIRT) {
          continue;
        }
        int depth = distance == 0 ? FILL_DEPTH : FILL_DEPTH * (SKIRT + 1 - distance) / (SKIRT + 1);
        for (int y = floor.getY() - 1; y >= floor.getY() - depth; y--) {
          BlockPos pos = new BlockPos(x, y, z);
          if (world.getBlockState(pos).getMaterial().isSolid()) {
            break;
          }
          world.setBlockState(pos, filler, 2);
        }
      }
    }
  }

  /** How many blocks a coordinate lies outside [min, max], or 0 when it is inside. */
  private static int outside(int value, int min, int max) {
    if (value < min) {
      return min - value;
    }
    return value > max ? value - max : 0;
  }

  private static IBlockState filler(LibraryType type) {
    switch (type) {
      case DESERT:
        return Blocks.SANDSTONE.getDefaultState();
      case JUNGLE:
        return Blocks.DIRT.getDefaultState();
      default:
        return Blocks.END_STONE.getDefaultState();
    }
  }

  private static Template template(WorldServer world, LibraryType type) {
    ResourceLocation id =
        new ResourceLocation(ImmersiveEnchanting.MODID, "ancient_library_" + type.id());
    Template template = world.getStructureTemplateManager().get(world.getMinecraftServer(), id);
    if (template == null) {
      throw new IllegalStateException("missing library template " + id);
    }
    return template;
  }
}
