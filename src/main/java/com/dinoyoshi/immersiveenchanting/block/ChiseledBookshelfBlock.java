package com.dinoyoshi.immersiveenchanting.block;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.creativetab.ModCreativeTab;
import com.dinoyoshi.immersiveenchanting.sound.ModSounds;
import java.util.Random;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** A faithful copy of vanilla's chiseled bookshelf. */
public final class ChiseledBookshelfBlock extends BlockHorizontal {

  private static final PropertyBool[] SLOT_OCCUPIED = slotProperties();

  /** The property that tells whether a slot holds a book, as the blockstate uses it. */
  public static PropertyBool slotOccupied(int slot) {
    return SLOT_OCCUPIED[slot];
  }

  public ChiseledBookshelfBlock() {
    super(Material.WOOD);
    setRegistryName(ImmersiveEnchanting.MODID, "chiseled_bookshelf");
    setTranslationKey(ImmersiveEnchanting.MODID + ".chiseled_bookshelf");
    setHardness(1.5F);
    setSoundType(
        new SoundType(
            1.0F,
            1.0F,
            ModSounds.CHISELED_BOOKSHELF_BREAK,
            ModSounds.CHISELED_BOOKSHELF_STEP,
            ModSounds.CHISELED_BOOKSHELF_PLACE,
            ModSounds.CHISELED_BOOKSHELF_HIT,
            ModSounds.CHISELED_BOOKSHELF_FALL));
    setHarvestLevel("axe", 0);
    setCreativeTab(ModCreativeTab.ENCHANTING);
    setDefaultState(
        blockState
            .getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(SLOT_OCCUPIED[0], false)
            .withProperty(SLOT_OCCUPIED[1], false)
            .withProperty(SLOT_OCCUPIED[2], false)
            .withProperty(SLOT_OCCUPIED[3], false)
            .withProperty(SLOT_OCCUPIED[4], false)
            .withProperty(SLOT_OCCUPIED[5], false));
  }

  @Override
  protected BlockStateContainer createBlockState() {
    IProperty<?>[] properties = new IProperty<?>[SLOT_OCCUPIED.length + 1];
    properties[0] = FACING;
    System.arraycopy(SLOT_OCCUPIED, 0, properties, 1, SLOT_OCCUPIED.length);
    return new BlockStateContainer(this, properties);
  }

  @Override
  public IBlockState getStateFromMeta(int meta) {
    return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
  }

  @Override
  public int getMetaFromState(IBlockState state) {
    return state.getValue(FACING).getHorizontalIndex();
  }

  @Override
  public IBlockState getStateForPlacement(
      World world,
      BlockPos pos,
      EnumFacing side,
      float hitX,
      float hitY,
      float hitZ,
      int meta,
      EntityLivingBase placer,
      EnumHand hand) {
    return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
  }

  @Override
  public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
    TileEntity tile = world.getTileEntity(pos);
    if (!(tile instanceof ChiseledBookshelfBlockEntity)) {
      return state;
    }
    ChiseledBookshelfBlockEntity shelf = (ChiseledBookshelfBlockEntity) tile;
    for (int slot = 0; slot < SLOT_OCCUPIED.length; slot++) {
      state = state.withProperty(SLOT_OCCUPIED[slot], !shelf.getStack(slot).isEmpty());
    }
    return state;
  }

  @Override
  public boolean onBlockActivated(
      World world,
      BlockPos pos,
      IBlockState state,
      EntityPlayer player,
      EnumHand hand,
      EnumFacing side,
      float hitX,
      float hitY,
      float hitZ) {
    TileEntity tile = world.getTileEntity(pos);
    if (!(tile instanceof ChiseledBookshelfBlockEntity)) {
      return false;
    }
    int slot = ChiseledBookshelfSlots.slotAt(state.getValue(FACING), side, hitX, hitY, hitZ);
    if (slot < 0) {
      return false;
    }
    if (world.isRemote) {
      return true;
    }
    ChiseledBookshelfBlockEntity shelf = (ChiseledBookshelfBlockEntity) tile;
    ItemStack held = player.getHeldItem(hand);
    if (shelf.getStack(slot).isEmpty()) {
      if (ChiseledBookshelfBlockEntity.acceptsBook(held)) {
        boolean enchanted = held.getItem() == Items.ENCHANTED_BOOK;
        ItemStack book = held.copy();
        book.setCount(1);
        if (!player.capabilities.isCreativeMode) {
          held.shrink(1);
        }
        shelf.insert(slot, book);
        playSound(
            world,
            pos,
            enchanted
                ? ModSounds.CHISELED_BOOKSHELF_INSERT_ENCHANTED
                : ModSounds.CHISELED_BOOKSHELF_INSERT);
      }
      return true;
    }
    ItemStack book = shelf.take(slot);
    playSound(
        world,
        pos,
        book.getItem() == Items.ENCHANTED_BOOK
            ? ModSounds.CHISELED_BOOKSHELF_PICKUP_ENCHANTED
            : ModSounds.CHISELED_BOOKSHELF_PICKUP);
    giveBook(player, book);
    return true;
  }

  @Override
  public void breakBlock(World world, BlockPos pos, IBlockState state) {
    TileEntity tile = world.getTileEntity(pos);
    if (tile instanceof ChiseledBookshelfBlockEntity) {
      for (ItemStack book : ((ChiseledBookshelfBlockEntity) tile).removeAll()) {
        spawnAsEntity(world, pos, book);
      }
    }
    super.breakBlock(world, pos, state);
  }

  @Override
  public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
    return true;
  }

  @Override
  public int quantityDropped(Random random) {
    return 0;
  }

  @Override
  public int quantityDropped(IBlockState state, int fortune, Random random) {
    return 0;
  }

  @Override
  public boolean hasTileEntity(IBlockState state) {
    return true;
  }

  @Override
  public TileEntity createTileEntity(World world, IBlockState state) {
    return new ChiseledBookshelfBlockEntity();
  }

  @Override
  public boolean hasComparatorInputOverride(IBlockState state) {
    return true;
  }

  @Override
  public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
    TileEntity tile = world.getTileEntity(pos);
    if (!(tile instanceof ChiseledBookshelfBlockEntity)) {
      return 0;
    }
    return ((ChiseledBookshelfBlockEntity) tile).getLastInteractedSlot() + 1;
  }

  @Override
  public float getEnchantPowerBonus(World world, BlockPos pos) {
    TileEntity tile = world.getTileEntity(pos);
    boolean holdsBook =
        tile instanceof ChiseledBookshelfBlockEntity
            && ((ChiseledBookshelfBlockEntity) tile).hasBooks();
    return holdsBook ? 1.0F : 0.0F;
  }

  private static void giveBook(EntityPlayer player, ItemStack book) {
    if (!player.inventory.addItemStackToInventory(book)) {
      player.dropItem(book, false);
    }
  }

  private static void playSound(World world, BlockPos pos, SoundEvent sound) {
    world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
  }

  private static PropertyBool[] slotProperties() {
    PropertyBool[] properties = new PropertyBool[ChiseledBookshelfBlockEntity.SLOTS];
    for (int slot = 0; slot < properties.length; slot++) {
      properties[slot] = PropertyBool.create("slot_" + slot + "_occupied");
    }
    return properties;
  }
}
