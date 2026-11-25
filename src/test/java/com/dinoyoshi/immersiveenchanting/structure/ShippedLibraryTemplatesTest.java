package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ShippedLibraryTemplatesTest {

  private static final String SHELF = "immersiveenchanting:chiseled_bookshelf";
  private static final String SPAWNER = "minecraft:mob_spawner";
  private static final int[] SIZE = {19, 26, 21};
  private static final List<String> LIBRARIES = Arrays.asList("desert", "jungle", "end");
  private static final List<String> MOBS =
      Arrays.asList("minecraft:husk", "minecraft:skeleton", "minecraft:endermite");

  @BeforeAll
  static void registerVanillaBlocks() {
    Bootstrap.register();
  }

  @Test
  void everyLibraryIsNineteenByTwentySixByTwentyOne() throws IOException {
    for (String library : LIBRARIES) {
      NBTTagList size = read(library).getTagList("size", 3);
      int[] actual = {size.getIntAt(0), size.getIntAt(1), size.getIntAt(2)};
      assertArrayEquals(SIZE, actual, library);
    }
  }

  @Test
  void everyLibraryHasEightyFiveChiseledBookshelves() throws IOException {
    for (String library : LIBRARIES) {
      assertEquals(85, blocksNamed(read(library), SHELF).size(), library);
    }
  }

  @Test
  void everyLibraryHasThreeSpawnersOfItsAgreedMob() throws IOException {
    for (int i = 0; i < LIBRARIES.size(); i++) {
      NBTTagCompound template = read(LIBRARIES.get(i));
      List<NBTTagCompound> spawners = blocksNamed(template, SPAWNER);
      assertEquals(3, spawners.size(), LIBRARIES.get(i));
      for (NBTTagCompound spawner : spawners) {
        String mob = spawner.getCompoundTag("nbt").getCompoundTag("SpawnData").getString("id");
        assertEquals(MOBS.get(i), mob, LIBRARIES.get(i));
      }
    }
  }

  /**
   * 1.12.2 pops a flower pot off unless the block under it holds the pot: a top-solid state, or a
   * solid face up (a spawner or a slab top). A bottom slab fails here.
   */
  @Test
  void everyFlowerPotStandsOnABlockThatHoldsIt() throws IOException {
    for (String library : LIBRARIES) {
      NBTTagCompound template = read(library);
      NBTTagList palette = template.getTagList("palette", 10);
      NBTTagList blocks = template.getTagList("blocks", 10);
      Map<String, IBlockState> cells = new HashMap<>();
      for (int i = 0; i < blocks.tagCount(); i++) {
        NBTTagCompound block = blocks.getCompoundTagAt(i);
        NBTTagList pos = block.getTagList("pos", 3);
        String key = pos.getIntAt(0) + "," + pos.getIntAt(1) + "," + pos.getIntAt(2);
        cells.put(key, stateOf(palette.getCompoundTagAt(block.getInteger("state"))));
      }
      for (Map.Entry<String, IBlockState> cell : cells.entrySet()) {
        if (cell.getValue().getBlock() != Blocks.FLOWER_POT) {
          continue;
        }
        String[] at = cell.getKey().split(",");
        String below = at[0] + "," + (Integer.parseInt(at[1]) - 1) + "," + at[2];
        IBlockState floor = cells.get(below);
        assertNotNull(floor, library + " pot at " + cell.getKey() + " floats");
        assertTrue(
            supportsPot(floor), library + " pot at " + cell.getKey() + " stands on " + floor);
      }
    }
  }

  @Test
  void noLibraryHasASignBlock() throws IOException {
    for (String library : LIBRARIES) {
      for (String name : paletteNames(read(library))) {
        assertFalse(name.contains("sign"), library + " has " + name);
      }
    }
  }

  @Test
  void everyShelfTileEntityIsEmpty() throws IOException {
    for (String library : LIBRARIES) {
      for (NBTTagCompound shelf : blocksNamed(read(library), SHELF)) {
        if (shelf.hasKey("nbt")) {
          NBTTagList items = shelf.getCompoundTag("nbt").getTagList("Items", 10);
          assertEquals(0, items.tagCount(), library + " shelf holds a book");
        }
      }
    }
  }

  @Test
  void everyPaletteBlockIsRegisteredIn1122() throws IOException {
    for (String library : LIBRARIES) {
      for (String name : paletteNames(read(library))) {
        ResourceLocation id = new ResourceLocation(name);
        boolean vanilla = Block.REGISTRY.containsKey(id);
        boolean mod = id.equals(ModBlocks.CHISELED_BOOKSHELF.getRegistryName());
        assertTrue(vanilla || mod, library + " uses unregistered block " + name);
      }
    }
  }

  @Test
  void everyPaletteStateUsesPropertiesThe1122BlockHas() throws IOException {
    // NBTUtil skips a property it cannot read, so each written property is checked here.
    for (String library : LIBRARIES) {
      NBTTagList palette = read(library).getTagList("palette", 10);
      for (int i = 0; i < palette.tagCount(); i++) {
        NBTTagCompound entry = palette.getCompoundTagAt(i);
        if (!entry.hasKey("Properties")) {
          continue;
        }
        String name = entry.getString("Name");
        NBTTagCompound written = entry.getCompoundTag("Properties");
        BlockStateContainer states = blockFor(name).getBlockState();
        for (String key : written.getKeySet()) {
          IProperty<?> property = states.getProperty(key);
          assertNotNull(property, library + " " + name + " has no property " + key);
          assertTrue(
              property.parseValue(written.getString(key)).isPresent(),
              library + " " + name + " " + key + " = " + written.getString(key));
        }
      }
    }
  }

  private static NBTTagCompound read(String library) throws IOException {
    String path = "/assets/immersiveenchanting/structures/ancient_library_" + library + ".nbt";
    try (InputStream in = ShippedLibraryTemplatesTest.class.getResourceAsStream(path)) {
      assertNotNull(in, path);
      return CompressedStreamTools.readCompressed(in);
    }
  }

  private static List<String> paletteNames(NBTTagCompound template) {
    List<String> names = new ArrayList<>();
    NBTTagList palette = template.getTagList("palette", 10);
    for (int i = 0; i < palette.tagCount(); i++) {
      names.add(palette.getCompoundTagAt(i).getString("Name"));
    }
    return names;
  }

  private static List<NBTTagCompound> blocksNamed(NBTTagCompound template, String name) {
    NBTTagList palette = template.getTagList("palette", 10);
    NBTTagList blocks = template.getTagList("blocks", 10);
    List<NBTTagCompound> found = new ArrayList<>();
    for (int i = 0; i < blocks.tagCount(); i++) {
      NBTTagCompound block = blocks.getCompoundTagAt(i);
      String blockName = palette.getCompoundTagAt(block.getInteger("state")).getString("Name");
      if (blockName.equals(name)) {
        found.add(block);
      }
    }
    return found;
  }

  private static boolean supportsPot(IBlockState state) {
    return state.isTopSolid()
        || state.getBlockFaceShape(null, BlockPos.ORIGIN, EnumFacing.UP) == BlockFaceShape.SOLID;
  }

  private static IBlockState stateOf(NBTTagCompound entry) {
    IBlockState state = blockFor(entry.getString("Name")).getDefaultState();
    if (entry.hasKey("Properties")) {
      NBTTagCompound written = entry.getCompoundTag("Properties");
      for (String key : written.getKeySet()) {
        state = withProperty(state, key, written.getString(key));
      }
    }
    return state;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static IBlockState withProperty(IBlockState state, String key, String value) {
    IProperty property = state.getBlock().getBlockState().getProperty(key);
    return state.withProperty(property, (Comparable) property.parseValue(value).get());
  }

  private static Block blockFor(String name) {
    if (name.equals(SHELF)) {
      return ModBlocks.CHISELED_BOOKSHELF;
    }
    return Block.REGISTRY.getObject(new ResourceLocation(name));
  }
}
