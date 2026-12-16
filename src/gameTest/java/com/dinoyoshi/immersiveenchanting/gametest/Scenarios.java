package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.block.ChiseledBookshelfBlock;
import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.config.ClientConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import com.dinoyoshi.immersiveenchanting.config.ServerSettings;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.ItemLookup;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.Cost;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.CostHolder;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.codec.ItemCost;
import com.dinoyoshi.immersiveenchanting.item.AncientBookTooltip;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.Loader;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

/** The scenario list. */
final class Scenarios {

  /** The registry namespace of So Many Enchantments, which the test runs load from libs/test. */
  static final String SME_PREFIX = "somanyenchantments:";

  /** The mod id of So Many Enchantments. */
  private static final String SME_MODID = "somanyenchantments";

  /** Whether the id belongs to So Many Enchantments, the test-only mod. */
  static boolean isTestMod(String id) {
    return id.startsWith(SME_PREFIX);
  }

  private static final String ANCIENT_BOOK = "immersiveenchanting:ancient_book";
  private static final String SHARPNESS_BOOK = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final String REPLICATED_UNBREAKING_BOOK =
      "{StoredEnchantments:[{id:34s,lvl:1s}],\"immersiveenchanting:replicated\":1b}";

  private Scenarios() {}

  static List<Scenario> all() {
    List<Scenario> scenarios =
        new ArrayList<>(
            Arrays.asList(
                new Scenario("smoke", Scenarios::smoke),
                new Scenario(
                    "sme-enchantments-registered",
                    Scenario.Launch.SME_STABLE,
                    Scenarios::smeEnchantmentsRegistered),
                new Scenario(
                    "sme-default-smoke", Scenario.Launch.SME_DEFAULT, Scenarios::smeDefaultSmoke),
                new Scenario("window-sizing", Scenarios::windowSizing),
                new Scenario("ancient-book-tooltip", Scenarios::ancientBookTooltip),
                new Scenario("cost-override", Scenarios::costOverride),
                new Scenario("shelf-insert-remove", Scenarios::shelfInsertRemove),
                new Scenario("shelf-break-drops", Scenarios::shelfBreakDrops),
                new Scenario("shelf-reset", Scenarios::shelfReset),
                new Scenario("shelf-recipe", Scenarios::shelfRecipe),
                new Scenario("shelf-persists", Scenarios::shelfPersists),
                new Scenario("shelf-enchant-power", Scenarios::shelfEnchantPower)));
    scenarios.addAll(TableScenarios.all());
    scenarios.addAll(EnchantingScenarios.all());
    scenarios.addAll(EnchantScenarios.all());
    scenarios.addAll(SlotTooltipScenarios.all());
    scenarios.addAll(ClashPurchaseScenarios.all());
    scenarios.addAll(NodeScenarios.all());
    scenarios.addAll(NodeSoundScenarios.all());
    scenarios.addAll(PackIconScenarios.all());
    scenarios.addAll(BookTabScenarios.all());
    scenarios.addAll(GeneratedChestRuleScenarios.noSme());
    scenarios.addAll(GeneratedChestDeferredScenarios.noSme());
    scenarios.addAll(ControlsHintScenarios.all());
    scenarios.addAll(ReplicateScenarios.all());
    scenarios.addAll(RemovalScenarios.all());
    scenarios.addAll(TransmuteScenarios.all());
    scenarios.addAll(FidelityScenarios.all());
    scenarios.addAll(EnchantmentMatrixScenarios.all());
    scenarios.addAll(CreativeBookshelfScenarios.all());
    scenarios.addAll(InspirationsBookshelfScenarios.all());
    scenarios.addAll(DiscScenarios.all());
    scenarios.addAll(ModFilterScenarios.all());
    scenarios.addAll(ModFilterTooltipScenarios.all());
    scenarios.addAll(ModFilterClickScenarios.all());
    scenarios.addAll(SmeRecipeScenarios.all());
    scenarios.addAll(UpgradeScenarios.all());
    scenarios.addAll(UpgradeOnlyScenarios.all());
    scenarios.addAll(UpgradeRemovalScenarios.all());
    scenarios.addAll(UpgradeVariantScenarios.all());
    scenarios.addAll(UpgradeDefaultScenarios.all());
    scenarios.addAll(UpgradeBetaScenarios.all());
    scenarios.addAll(ModIconScenarios.all());
    scenarios.addAll(NodeApiScenarios.all());
    scenarios.addAll(TooltipApiScenarios.all());
    scenarios.addAll(ConfigScreenScenarios.all());
    scenarios.addAll(MobDropScenarios.noSme());
    return scenarios;
  }

  /** Books go in and come out by the slot the player aims at, and the shelf shows them. */
  private static String shelfInsertRemove(Harness h) throws Exception {
    BlockPos shelf = new BlockPos(0, 4, -10);
    placeShelf(h, shelf);

    h.holdOnServer(new ItemStack(ModItems.ANCIENT_BOOK, 2));
    h.check(useSlot(h, shelf, 0) == EnumActionResult.SUCCESS, "the shelf refused an Ancient Book");
    awaitHeldCount(h, 1);
    checkContents(h, shelf, "A.....");

    h.holdOnServer(new ItemStack(Items.BOOK, 2));
    h.check(useSlot(h, shelf, 4) == EnumActionResult.SUCCESS, "the shelf refused a book");
    awaitHeldCount(h, 1);
    checkContents(h, shelf, "A...B.");
    h.screenshot("shelf-inserted");

    h.holdOnServer(ItemStack.EMPTY);
    h.check(useSlot(h, shelf, 0) == EnumActionResult.SUCCESS, "the shelf kept its book");
    h.awaitUntil(
        "the empty hand to get the Ancient Book",
        true,
        () -> isAncientBook(h.serverPlayer().getHeldItemMainhand()),
        200);
    h.check(
        heldOnServer(h).getCount() == 1,
        "the empty hand did not get one Ancient Book, got " + heldOnServer(h));
    checkContents(h, shelf, "....B.");
    h.awaitUntil(
        "the Ancient Book to reach the client",
        false,
        () ->
            Minecraft.getMinecraft().player.getHeldItemMainhand().getItem()
                == ModItems.ANCIENT_BOOK,
        200);
    h.check(!clientSlotOccupied(h, shelf, 0), "slot 0 still looks full on the client");
    h.check(clientSlotOccupied(h, shelf, 4), "slot 4 does not look full on the client");
    h.screenshot("shelf-filled");
    return "books go in and come out by the slot aimed at, on server and client";
  }

  /** Breaking a shelf drops both of its books and no shelf item. */
  private static String shelfBreakDrops(Harness h) throws Exception {
    BlockPos shelf = new BlockPos(0, 4, -20);
    placeShelf(h, shelf);
    h.holdOnServer(new ItemStack(ModItems.ANCIENT_BOOK, 1));
    h.check(useSlot(h, shelf, 0) == EnumActionResult.SUCCESS, "the shelf refused an Ancient Book");
    awaitHeldCount(h, 0);
    h.holdOnServer(new ItemStack(Items.BOOK, 1));
    h.check(useSlot(h, shelf, 1) == EnumActionResult.SUCCESS, "the shelf refused a book");
    awaitHeldCount(h, 0);
    checkContents(h, shelf, "AB....");

    boolean broken = h.onServer(() -> h.serverPlayer().interactionManager.tryHarvestBlock(shelf));
    h.check(broken, "the survival player could not break the shelf");
    h.check(
        h.onServer(() -> Harness.world().getBlockState(shelf).getBlock() == Blocks.AIR),
        "the shelf is still there after it was broken");

    List<ItemStack> dropped = h.onServer(() -> droppedAround(shelf));
    h.check(containsItem(dropped, ModItems.ANCIENT_BOOK), "no Ancient Book dropped: " + dropped);
    h.check(containsItem(dropped, Items.BOOK), "no book dropped: " + dropped);
    h.check(
        !containsItem(dropped, ModItems.CHISELED_BOOKSHELF),
        "the shelf dropped itself without silk touch: " + dropped);
    h.check(dropped.size() == 2, "unexpected drops: " + dropped);
    h.onServer(
        () -> {
          for (EntityItem item :
              Harness.world()
                  .getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(shelf).grow(3))) {
            item.setDead();
          }
          return null;
        });

    BlockPos silkShelf = shelf.east(3);
    placeShelf(h, silkShelf);
    h.holdOnServer(new ItemStack(Items.BOOK, 1));
    h.check(useSlot(h, silkShelf, 0) == EnumActionResult.SUCCESS, "the shelf refused a book");
    awaitHeldCount(h, 0);
    ItemStack silkAxe = new ItemStack(Items.DIAMOND_AXE);
    silkAxe.addEnchantment(Enchantments.SILK_TOUCH, 1);
    h.holdOnServer(silkAxe);
    h.check(
        h.onServer(() -> h.serverPlayer().interactionManager.tryHarvestBlock(silkShelf)),
        "the survival player could not break the shelf with silk touch");
    List<ItemStack> silkDrops = h.onServer(() -> droppedAround(silkShelf));
    h.check(
        containsItem(silkDrops, ModItems.CHISELED_BOOKSHELF),
        "the shelf did not drop itself with silk touch: " + silkDrops);
    h.check(containsItem(silkDrops, Items.BOOK), "the book did not drop: " + silkDrops);
    h.check(silkDrops.size() == 2, "unexpected silk touch drops: " + silkDrops);
    return "both books drop and the shelf does not, and silk touch drops the shelf too";
  }

  /** Resetting a populated fixture leaves no books for the next insertion to pick up. */
  private static String shelfReset(Harness h) throws Exception {
    BlockPos shelf = new BlockPos(64, 4, -30);
    placeShelf(h, shelf);
    h.holdOnServer(new ItemStack(Items.BOOK, 1));
    h.check(useSlot(h, shelf, 2) == EnumActionResult.SUCCESS, "the shelf refused a book");
    awaitHeldCount(h, 0);
    checkContents(h, shelf, "..B...");

    placeShelf(h, shelf);
    checkContents(h, shelf, "......");
    h.check(
        h.onServer(() -> droppedAround(shelf).isEmpty()),
        "resetting the shelf left dropped books beside the fixture");
    h.check(
        h.onServer(
            () ->
                ((ChiseledBookshelfBlockEntity) Harness.world().getTileEntity(shelf))
                        .getLastInteractedSlot()
                    == -1),
        "resetting the shelf kept its last interacted slot");
    return "the shelf resets without dropped books or an old interacted slot";
  }

  /** Planks over wooden slabs over planks craft a chiseled bookshelf, whatever the wood. */
  private static String shelfRecipe(Harness h) throws Exception {
    h.onServer(
        () -> {
          Item shelf = Item.getItemFromBlock(ModBlocks.CHISELED_BOOKSHELF);
          for (int wood = 0; wood < 6; wood++) {
            InventoryCrafting grid = grid(wood, wood, new ItemStack(Blocks.WOODEN_SLAB, 1, wood));
            IRecipe recipe = CraftingManager.findMatchingRecipe(grid, Harness.world());
            h.check(recipe != null, "wood " + wood + " did not match a recipe");
            ItemStack result = recipe.getCraftingResult(grid);
            h.check(
                result.getItem() == shelf && result.getCount() == 1,
                "wood " + wood + " crafted " + result);
          }
          InventoryCrafting mixed = grid(0, 3, new ItemStack(Blocks.WOODEN_SLAB, 1, 1));
          IRecipe mixedRecipe = CraftingManager.findMatchingRecipe(mixed, Harness.world());
          h.check(
              mixedRecipe != null && mixedRecipe.getCraftingResult(mixed).getItem() == shelf,
              "mixed woods did not craft a shelf");
          InventoryCrafting stone = grid(0, 0, new ItemStack(Blocks.STONE));
          h.check(
              CraftingManager.findMatchingRecipe(stone, Harness.world()) == null,
              "stone in the middle row crafted something");
          return null;
        });
    return "planks over wooden slabs over planks craft one chiseled bookshelf, for every wood";
  }

  private static InventoryCrafting grid(int top, int bottom, ItemStack middle) {
    InventoryCrafting grid =
        new InventoryCrafting(
            new Container() {
              @Override
              public boolean canInteractWith(EntityPlayer player) {
                return true;
              }
            },
            3,
            3);
    for (int i = 0; i < 3; i++) {
      grid.setInventorySlotContents(i, new ItemStack(Blocks.PLANKS, 1, top));
      grid.setInventorySlotContents(3 + i, middle.copy());
      grid.setInventorySlotContents(6 + i, new ItemStack(Blocks.PLANKS, 1, bottom));
    }
    return grid;
  }

  /** Books stay in their slots after the world is saved, quit and opened again. */
  private static String shelfPersists(Harness h) throws Exception {
    BlockPos shelf = new BlockPos(0, 4, -30);
    placeShelf(h, shelf);
    h.holdOnServer(new ItemStack(ModItems.ANCIENT_BOOK, 1));
    h.check(useSlot(h, shelf, 2) == EnumActionResult.SUCCESS, "the shelf refused an Ancient Book");
    awaitHeldCount(h, 0);
    h.holdOnServer(new ItemStack(Items.BOOK, 1));
    h.check(useSlot(h, shelf, 5) == EnumActionResult.SUCCESS, "the shelf refused a book");
    awaitHeldCount(h, 0);
    checkContents(h, shelf, "..A..B");

    h.reloadWorld();
    checkContents(h, shelf, "..A..B");
    return "books are still in slots 2 and 5 after a reload, on server and client";
  }

  /** An empty shelf gives no enchant power to a table, a shelf with a book gives one. */
  private static String shelfEnchantPower(Harness h) throws Exception {
    BlockPos table = new BlockPos(0, 4, -40);
    BlockPos shelf = new BlockPos(0, 4, -38);
    h.teleport(0.5, 4, -35.5, 180F, 0F);
    h.placeBlock(table, Blocks.ENCHANTING_TABLE.getDefaultState());
    h.placeBlock(shelf, shelfState());
    h.check(enchantPower(h, shelf) == 0F, "an empty shelf gives enchant power");

    h.holdOnServer(new ItemStack(ModItems.ANCIENT_BOOK, 1));
    h.check(useSlot(h, shelf, 0) == EnumActionResult.SUCCESS, "the shelf refused an Ancient Book");
    h.awaitUntil(
        "the shelf to give enchant power on the server",
        true,
        () -> ForgeHooks.getEnchantPower(Harness.world(), shelf) == 1F,
        200);
    h.awaitUntil(
        "the book to reach the client",
        false,
        () -> ForgeHooks.getEnchantPower(Minecraft.getMinecraft().world, shelf) == 1F,
        200);
    return "enchant power is 0 when empty and 1 with a book, on server and client";
  }

  private static IBlockState shelfState() {
    return ModBlocks.CHISELED_BOOKSHELF
        .getDefaultState()
        .withProperty(BlockHorizontal.FACING, EnumFacing.SOUTH);
  }

  /** Places an empty shelf without dropping books left by an earlier run. */
  static void placeShelf(Harness h, BlockPos shelf) throws Exception {
    h.teleport(shelf.getX() + 0.5, shelf.getY(), shelf.getZ() + 3.5, 180F, 20F);
    h.placeBlock(shelf, shelfState());
    h.runServerCommand(
        "blockdata "
            + shelf.getX()
            + " "
            + shelf.getY()
            + " "
            + shelf.getZ()
            + " {Items:[],last_interacted_slot:-1}");
    h.awaitUntil(
        "the empty shelf to reach the client",
        false,
        () -> "......".equals(contents(Minecraft.getMinecraft().world, shelf)),
        200);
  }

  /** Right-clicks a slot of a shelf facing south, aiming at the middle of the slot's cell. */
  static EnumActionResult useSlot(Harness h, BlockPos shelf, int slot) throws Exception {
    double hitX = (slot % 3 + 0.5) / 3.0;
    double hitY = slot < 3 ? 0.75 : 0.25;
    return h.rightClick(shelf, EnumFacing.SOUTH, hitX, hitY, 1.0);
  }

  private static ItemStack heldOnServer(Harness h) throws Exception {
    return h.onServer(() -> h.serverPlayer().getHeldItemMainhand().copy());
  }

  private static float enchantPower(Harness h, BlockPos pos) throws Exception {
    return h.onServer(() -> ForgeHooks.getEnchantPower(Harness.world(), pos));
  }

  private static boolean clientSlotOccupied(Harness h, BlockPos shelf, int slot) throws Exception {
    return h.onClient(
        () -> {
          WorldClient world = Minecraft.getMinecraft().world;
          Boolean occupied =
              world
                  .getBlockState(shelf)
                  .getActualState(world, shelf)
                  .getValue(ChiseledBookshelfBlock.slotOccupied(slot));
          return occupied;
        });
  }

  /** Waits until the server has applied the last click, so the held stack is final. */
  static void awaitHeldCount(Harness h, int count) throws Exception {
    h.awaitUntil(
        "the hand to hold " + count,
        true,
        () -> h.serverPlayer().getHeldItemMainhand().getCount() == count,
        200);
  }

  private static boolean isAncientBook(ItemStack stack) {
    return stack.getItem() == ModItems.ANCIENT_BOOK;
  }

  /** Waits until the server shows the expected slots, then until the client does too. */
  private static void checkContents(Harness h, BlockPos shelf, String expected) throws Exception {
    h.awaitUntil(
        "the server to show " + expected,
        true,
        () -> expected.equals(contents(Harness.world(), shelf)),
        200);
    h.awaitUntil(
        "the client to show " + expected,
        false,
        () -> expected.equals(contents(Minecraft.getMinecraft().world, shelf)),
        200);
  }

  /** One symbol per slot: '.' empty, 'A' Ancient Book, 'B' book, '?' anything else. */
  private static String contents(World world, BlockPos shelf) {
    TileEntity tile = world.getTileEntity(shelf);
    StringBuilder symbols = new StringBuilder();
    for (int slot = 0; slot < ChiseledBookshelfBlockEntity.SLOTS; slot++) {
      ItemStack stack =
          tile instanceof ChiseledBookshelfBlockEntity
              ? ((ChiseledBookshelfBlockEntity) tile).getStack(slot)
              : ItemStack.EMPTY;
      symbols.append(symbol(stack));
    }
    return symbols.toString();
  }

  private static char symbol(ItemStack stack) {
    if (stack.isEmpty()) {
      return '.';
    }
    if (stack.getItem() == ModItems.ANCIENT_BOOK) {
      return 'A';
    }
    if (stack.getItem() == Items.BOOK) {
      return 'B';
    }
    return '?';
  }

  private static List<ItemStack> droppedAround(BlockPos shelf) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem item :
        Harness.world()
            .getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(shelf).grow(2.0))) {
      stacks.add(item.getItem().copy());
    }
    return stacks;
  }

  private static boolean containsItem(List<ItemStack> stacks, net.minecraft.item.Item item) {
    for (ItemStack stack : stacks) {
      if (stack.getItem() == item) {
        return true;
      }
    }
    return false;
  }

  /** A capture recovers after the window and renderer have been resized. */
  private static String windowSizing(Harness h) throws Exception {
    h.onClient(
        () -> {
          Display.setDisplayMode(new DisplayMode(Harness.FRAME_WIDTH, 1011));
          Minecraft.getMinecraft().resize(Harness.FRAME_WIDTH, 1011);
          return null;
        });
    h.screenshot("window-sizing");
    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          h.check(
              mc.getFramebuffer().framebufferWidth == Harness.FRAME_WIDTH
                  && mc.getFramebuffer().framebufferHeight == Harness.FRAME_HEIGHT,
              "the framebuffer did not return to the capture size");
          h.check(mc.gameSettings.guiScale == 2, "the GUI scale changed");
          return null;
        });
    return "the window and framebuffer recover to 940x498 at GUI scale 2";
  }

  /** The world loads, the player is in survival, and the mod is present. */
  private static String smoke(Harness h) throws Exception {
    h.check(Loader.isModLoaded(ImmersiveEnchanting.MODID), "the mod is not loaded");
    h.check(!h.clientInCreativeMode(), "the client player is in creative mode");
    GameType type = h.serverGameType();
    h.check(type == GameType.SURVIVAL, "the server game type is " + type);
    h.screenshot("smoke");
    return "survival world with " + ImmersiveEnchanting.MODID + " loaded";
  }

  /** So Many Enchantments is loaded beside the mod, so its enchantments are in the registry. */
  private static String smeEnchantmentsRegistered(Harness h) throws Exception {
    List<String> ids = EnchantmentUtil.registeredIds();
    long count = ids.stream().filter(id -> id.startsWith(SME_PREFIX)).count();
    h.check(count > 0, "no " + SME_PREFIX + " enchantment is registered, out of " + ids.size());
    return count + " " + SME_PREFIX + " enchantments are registered";
  }

  /**
   * The world loads with So Many Enchantments on its default config, and its enchantments exist.
   */
  private static String smeDefaultSmoke(Harness h) throws Exception {
    h.check(Loader.isModLoaded(SME_MODID), "So Many Enchantments is not loaded");
    return smoke(h) + "; " + smeEnchantmentsRegistered(h);
  }

  /** Books from /give show upstream's tooltip lines, and the added-by line follows the config. */
  private static String ancientBookTooltip(Harness h) throws Exception {
    String player = h.clientPlayerName();
    h.runServerCommand("give " + player + " " + ANCIENT_BOOK + " 1 0 " + SHARPNESS_BOOK);
    h.runServerCommand(
        "give " + player + " " + ANCIENT_BOOK + " 1 0 " + REPLICATED_UNBREAKING_BOOK);

    h.check(
        h.onServer(() -> serverBooks(h.serverPlayer().inventory.mainInventory)).size() >= 2,
        "the server did not give two Ancient Books");
    h.awaitUntil(
        "the books to reach the client",
        false,
        () -> clientBookSlot(false) >= 0 && clientBookSlot(true) >= 0,
        200);

    int sharpnessSlot = h.onClient(() -> clientBookSlot(false));
    h.check(
        sharpnessSlot < 9, "the Sharpness book is in slot " + sharpnessSlot + ", not the hotbar");
    int replicatedSlot = h.onClient(() -> clientBookSlot(true));

    List<String> sharpness =
        h.onClient(
            () -> tooltip(Minecraft.getMinecraft().player.inventory.getStackInSlot(sharpnessSlot)));
    List<String> replicated =
        h.onClient(
            () ->
                tooltip(Minecraft.getMinecraft().player.inventory.getStackInSlot(replicatedSlot)));

    h.check(
        hasLine(sharpness, TextFormatting.GOLD, "Knowledge of Sharpness"),
        "no gold Knowledge of Sharpness line in " + sharpness);
    h.check(!hasText(sharpness, "Sharpness I"), "a vanilla Sharpness line is shown: " + sharpness);
    h.check(!hasText(sharpness, "Replicated"), "a plain book is marked Replicated: " + sharpness);
    h.check(
        hasLine(replicated, TextFormatting.GOLD, "Knowledge of Unbreaking"),
        "no gold Knowledge of Unbreaking line in " + replicated);
    h.check(
        hasLine(replicated, TextFormatting.GRAY, "Replicated"),
        "no gray Replicated line in " + replicated);
    h.check(!hasText(sharpness, "Added by"), "an added-by line shows with the config off");

    h.onClient(
        () -> {
          ClientConfig.showAddedByTooltip = true;
          return null;
        });
    List<String> withAddedBy;
    try {
      withAddedBy =
          h.onClient(
              () ->
                  tooltip(Minecraft.getMinecraft().player.inventory.getStackInSlot(sharpnessSlot)));
    } finally {
      h.onClient(
          () -> {
            ClientConfig.showAddedByTooltip = false;
            return null;
          });
    }
    h.check(
        hasLine(withAddedBy, TextFormatting.BLUE, "Added by Minecraft"),
        "no blue Added by Minecraft line in " + withAddedBy);

    ItemStack sharpnessStack =
        h.onClient(() -> Minecraft.getMinecraft().player.inventory.getStackInSlot(sharpnessSlot));
    ItemStack replicatedStack =
        h.onClient(() -> Minecraft.getMinecraft().player.inventory.getStackInSlot(replicatedSlot));
    CostRegistry savedCosts = h.onClient(CostRegistry::client);
    ServerSettings savedSettings = h.onClient(ServerSettings::client);
    CostRegistry noTransmute =
        CostRegistry.load(
            Collections.singletonMap(
                "immersiveenchanting/transmute",
                "{\"enabled\": false, \"levels\": {\"1\": [{\"item_cost\": {\"item\": \"minecraft:cactus\"}}]}}"),
            null,
            new ItemLookup() {
              @Override
              public boolean hasItem(String id) {
                return true;
              }

              @Override
              public boolean hasOreName(String name) {
                return true;
              }
            },
            Collections.<String>emptyList());
    BiFunction<List<String>, Integer, List<String>> lastLines =
        (lines, count) -> {
          List<String> texts = new ArrayList<>();
          for (String line : lines) {
            texts.add(stripped(line));
          }
          return texts.subList(texts.size() - count, texts.size());
        };
    try {
      h.onClient(
          () -> {
            AncientBookTooltip.setShiftKeyReader(() -> false);
            return null;
          });
      List<String> sharpPlain = h.onClient(() -> tooltip(sharpnessStack));
      List<String> replicatedPlain = h.onClient(() -> tooltip(replicatedStack));
      h.check(
          hasLine(sharpPlain, TextFormatting.DARK_GRAY, "Hold Shift for uses")
              && lastLines.apply(sharpPlain, 1).equals(Arrays.asList("Hold Shift for uses"))
              && hasLine(replicatedPlain, TextFormatting.DARK_GRAY, "Hold Shift for uses")
              && lastLines.apply(replicatedPlain, 1).equals(Arrays.asList("Hold Shift for uses")),
          "no Hold Shift for uses prompt without Shift: " + sharpPlain + " " + replicatedPlain);
      h.check(
          !hasText(sharpPlain, "Use in Chiseled Bookshelf")
              && !hasText(replicatedPlain, "Use in Chiseled Bookshelf"),
          "uses shown without Shift: " + sharpPlain + " " + replicatedPlain);

      h.onClient(
          () -> {
            AncientBookTooltip.setShiftKeyReader(() -> true);
            return null;
          });
      List<String> sharpShift = h.onClient(() -> tooltip(sharpnessStack));
      List<String> replicatedShift = h.onClient(() -> tooltip(replicatedStack));
      h.check(
          lastLines
                  .apply(sharpShift, 2)
                  .equals(Arrays.asList("Use in Chiseled Bookshelf", "Transmutable in Table"))
              && hasLine(sharpShift, TextFormatting.GRAY, "Use in Chiseled Bookshelf")
              && hasLine(sharpShift, TextFormatting.GRAY, "Transmutable in Table"),
          "Sharpness uses with Shift are wrong: " + sharpShift);
      h.check(
          lastLines
                  .apply(replicatedShift, 3)
                  .equals(
                      Arrays.asList(
                          "Replicated", "Use in Chiseled Bookshelf", "Cannot be Transmuted"))
              && hasLine(replicatedShift, TextFormatting.GRAY, "Cannot be Transmuted"),
          "replicated uses with Shift are wrong: " + replicatedShift);
      h.check(
          !hasText(sharpShift, "Hold Shift for uses")
              && !hasText(replicatedShift, "Hold Shift for uses"),
          "the prompt shows with Shift: " + sharpShift + " " + replicatedShift);

      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = true;
            return null;
          });
      h.onClient(
          () -> {
            ServerSettings.setClient(ServerSettings.current());
            return null;
          });
      List<String> noRequirement = h.onClient(() -> tooltip(sharpnessStack));
      h.check(
          !hasText(noRequirement, "Use in Chiseled Bookshelf")
              && lastLines.apply(noRequirement, 1).equals(Arrays.asList("Transmutable in Table")),
          "requirement off still shows the bookshelf line: " + noRequirement);
      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = false;
            return null;
          });
      h.onClient(
          () -> {
            ServerSettings.setClient(savedSettings);
            return null;
          });

      h.onClient(
          () -> {
            CostRegistry.setClient(noTransmute);
            return null;
          });
      List<String> noTransmuteShift = h.onClient(() -> tooltip(sharpnessStack));
      List<String> replicatedNoTransmute = h.onClient(() -> tooltip(replicatedStack));
      h.check(
          lastLines.apply(noTransmuteShift, 1).equals(Arrays.asList("Use in Chiseled Bookshelf"))
              && !hasText(noTransmuteShift, "Transmutable"),
          "transmute off still shows a transmute line: " + noTransmuteShift);
      h.check(
          !hasText(replicatedNoTransmute, "Cannot be Transmuted"),
          "transmute off still shows Cannot be Transmuted: " + replicatedNoTransmute);

      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = true;
            return null;
          });
      h.onClient(
          () -> {
            ServerSettings.setClient(ServerSettings.current());
            return null;
          });
      List<String> noUses = h.onClient(() -> tooltip(sharpnessStack));
      h.onClient(
          () -> {
            AncientBookTooltip.setShiftKeyReader(() -> false);
            return null;
          });
      List<String> noUsesPlain = h.onClient(() -> tooltip(sharpnessStack));
      h.check(
          !hasText(noUses, "Use in Chiseled Bookshelf")
              && !hasText(noUses, "Transmutable")
              && !hasText(noUses, "Cannot be Transmuted")
              && !hasText(noUses, "Hold Shift for uses"),
          "both off still shows a use line with Shift: " + noUses);
      h.check(
          !hasText(noUsesPlain, "Hold Shift for uses"),
          "both off still shows the prompt: " + noUsesPlain);
    } finally {
      h.onClient(
          () -> {
            AncientBookTooltip.setShiftKeyReader(null);
            CostRegistry.setClient(savedCosts);
            ServerSettings.setClient(savedSettings);
            return null;
          });
      h.onServer(
          () -> {
            ServerConfig.enchantingtable.disableAncientBookRequirement = false;
            return null;
          });
    }

    h.onClient(
        () -> {
          Minecraft mc = Minecraft.getMinecraft();
          mc.displayGuiScreen(new GuiInventory(mc.player));
          return null;
        });
    h.screenshot("ancient-book-tooltip");
    h.onClient(
        () -> {
          Minecraft.getMinecraft().displayGuiScreen(null);
          return null;
        });
    return "Knowledge of Sharpness, Replicated, Added by and Shift uses lines";
  }

  /** Slot of the first client-side Ancient Book that is, or is not, replicated; -1 if none. */
  private static int clientBookSlot(boolean replicated) {
    NonNullList<ItemStack> inventory = Minecraft.getMinecraft().player.inventory.mainInventory;
    for (int slot = 0; slot < inventory.size(); slot++) {
      ItemStack stack = inventory.get(slot);
      if (stack.getItem() == ModItems.ANCIENT_BOOK
          && EnchantmentUtil.isReplicated(stack) == replicated) {
        return slot;
      }
    }
    return -1;
  }

  private static List<ItemStack> serverBooks(NonNullList<ItemStack> inventory) {
    List<ItemStack> books = new ArrayList<>();
    for (ItemStack stack : inventory) {
      if (stack.getItem() == ModItems.ANCIENT_BOOK) {
        books.add(stack);
      }
    }
    return books;
  }

  static List<String> tooltip(ItemStack stack) {
    return stack.getTooltip(Minecraft.getMinecraft().player, ITooltipFlag.TooltipFlags.NORMAL);
  }

  /** A line whose text is exactly the given text and whose colour is the given code. */
  private static boolean hasLine(List<String> lines, TextFormatting color, String text) {
    for (String line : lines) {
      if (line.startsWith(color.toString()) && stripped(line).equals(text)) {
        return true;
      }
    }
    return false;
  }

  static boolean hasText(List<String> lines, String text) {
    for (String line : lines) {
      if (stripped(line).equals(text) || stripped(line).contains(text)) {
        return true;
      }
    }
    return false;
  }

  private static String stripped(String line) {
    return TextFormatting.getTextWithoutFormattingCodes(line);
  }

  /** The config override replaces knockback level 1, and the other defaults stay as shipped. */
  private static String costOverride(Harness h) throws Exception {
    List<String> problems = h.onServer(() -> CostRegistry.server().problems());
    h.check(problems.isEmpty(), "cost files have problems: " + problems);
    String knockback =
        h.onServer(() -> describeLevelOne(CostRegistry.server(), "minecraft:knockback"));
    h.check(
        knockback.equals("minecraft:clay_ball x3"),
        "knockback level 1 costs " + knockback + ", not the override");
    String sharpness =
        h.onServer(() -> describeLevelOne(CostRegistry.server(), "minecraft:sharpness"));
    h.check(sharpness.equals("minecraft:cactus x1"), "sharpness level 1 costs " + sharpness);
    return "knockback level 1 is the config override and sharpness level 1 is the default";
  }

  static String describeLevelOne(CostRegistry registry, String enchantment) {
    CostHolder holder = registry.get(enchantment).levelCosts().getLevel(1);
    StringBuilder text = new StringBuilder();
    for (Cost cost : holder.costs()) {
      ItemCost itemCost = cost.itemCost();
      for (String item : itemCost.items()) {
        if (text.length() > 0) {
          text.append(", ");
        }
        text.append(item).append(" x").append(itemCost.count());
      }
    }
    return text.toString();
  }
}
