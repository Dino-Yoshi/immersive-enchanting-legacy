package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableMenu;
import com.dinoyoshi.immersiveenchanting.gui.EnchantingTableScreen;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.Node;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node.NodeState;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.networking.ModPackets;
import com.dinoyoshi.immersiveenchanting.networking.TransmutePacket;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Scenarios for transmuting an Ancient Book at the table: a success, and two refusals. */
final class TransmuteScenarios {

  private static final String TRANSMUTE = "immersiveenchanting:transmute";
  private static final String SHARPNESS_BOOK = "{StoredEnchantments:[{id:16s,lvl:1s}]}";
  private static final String REPLICATED_SHARPNESS_BOOK =
      "{StoredEnchantments:[{id:16s,lvl:1s}],\"immersiveenchanting:replicated\":1b}";
  private static final String LOOTING_BOOK = "{StoredEnchantments:[{id:21s,lvl:1s}]}";
  private static final String ACTION_BAR_PREFIX = "Transmuted to ";
  private static final String FORMATTING = "§[0-9a-fk-or]";
  private static final int XP_LEVELS = 10;
  private static final int TOOL_SLOT = 0;
  private static final int FUEL_SLOT = 1;
  private static final int SETTLE_TICKS = 40;
  private static final double DROP_REACH = 3.0;

  private TransmuteScenarios() {}

  static List<Scenario> all() {
    return Arrays.asList(
        new Scenario("transmute", TransmuteScenarios::transmute),
        new Scenario("transmute-replicated-refused", TransmuteScenarios::replicatedRefused),
        new Scenario("transmute-not-on-shelf", TransmuteScenarios::notOnShelf));
  }

  /**
   * A Sharpness book that is on the shelves: the node takes the book, drops one book storing an
   * enchantment that is neither Sharpness nor Unbreaking, shows the action bar and closes the
   * table.
   */
  private static String transmute(Harness h) throws Exception {
    BlockPos table = setUp(h, 880, SHARPNESS_BOOK);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.awaitClientNode(h, TRANSMUTE, 1);

    NodeScenarios.Snapshot shown = NodeScenarios.hover(h, TRANSMUTE);
    h.check(
        TRANSMUTE.equals(shown.tooltipBranch) && "Transmute".equals(clean(shown.title)),
        "the transmute tooltip shows " + shown.tooltipBranch + " " + shown.title);
    h.check(
        String.join(" ", shown.lines).contains("Change the enchantment for this Ancient Book."),
        "the transmute description is " + shown.lines);
    NodeScenarios.screenshotWithHover(h, "transmute-node", shown.mouseX, shown.mouseY);

    SoundRecorder.clear();
    EnchantScenarios.clickNode(h, TRANSMUTE, 1);
    awaitScreenClosed(h);
    h.awaitUntil(
        "the Ancient Book to drop",
        true,
        () -> droppedEntities(table).size() == 1,
        SETTLE_TICKS * 5);
    checkTransmuteSounds(h);

    List<ItemStack> dropped = h.onServer(() -> droppedStacks(table));
    h.check(dropped.size() == 1, "there are " + dropped.size() + " dropped stacks, not 1");
    ItemStack book = dropped.get(0);
    h.check(book.getItem() == ModItems.ANCIENT_BOOK, "the dropped stack is not an Ancient Book");
    h.check(book.getCount() == 1, "the dropped stack has " + book.getCount() + " books");
    h.check(!EnchantmentUtil.isReplicated(book), "the dropped book is marked replicated");
    Enchantment transmuted = EnchantmentUtil.getStoredEnchantment(book);
    h.check(
        transmuted != null
            && transmuted != Enchantments.SHARPNESS
            && transmuted != Enchantments.UNBREAKING,
        "the dropped book stores " + transmuted + ", not a new enchantment");
    String id = transmuted.getRegistryName().toString();
    h.check(
        h.onServer(() -> CostRegistry.server().enabledEnchantments().contains(id)),
        id + " is not an enabled enchantment");

    String message = awaitActionBar(h);
    String expected = ACTION_BAR_PREFIX + I18n.format(transmuted.getName());
    h.check(
        message.equals(expected), "the action bar says '" + message + "', not '" + expected + "'");

    h.check(experience(h) == 0, "experience is " + experience(h) + ", not 0");
    ItemStack fuel = tableStack(h, table, FUEL_SLOT);
    h.check(
        fuel.getItem() == Items.DYE && fuel.getCount() == 9,
        "the table holds " + fuel.getCount() + " lapis, not 9");
    h.check(tableStack(h, table, TOOL_SLOT).isEmpty(), "the tool slot still holds an item");
    return "transmute drops one book storing "
        + id
        + ", takes 10 levels and a lapis, shows the action bar, plays its four sounds and closes"
        + " the table";
  }

  /** The four transmute sounds at the volumes and pitches the table asks for. */
  private static void checkTransmuteSounds(Harness h) throws Exception {
    String[] names = {
      "minecraft:block.enderchest.open",
      "minecraft:entity.firework.large_blast",
      "minecraft:entity.evocation_illager.cast_spell",
      "minecraft:entity.evocation_illager.prepare_summon"
    };
    float[] volumes = {0.4F, 0.8F, 0.8F, 0.1F};
    float[] pitches = {1.0F, 0.8F, 1.0F, 1.2F};
    h.awaitUntil(
        "the transmute sounds to play",
        false,
        () -> {
          int heard = 0;
          for (SoundRecorder.Played played : SoundRecorder.heard()) {
            for (String name : names) {
              if (played.name.equals(name)) {
                heard++;
              }
            }
          }
          return heard >= names.length;
        },
        SETTLE_TICKS * 5);
    for (int i = 0; i < names.length; i++) {
      SoundRecorder.Played found = null;
      for (SoundRecorder.Played played : SoundRecorder.heard()) {
        if (played.name.equals(names[i])) {
          found = played;
        }
      }
      h.check(found != null, "the transmute did not play " + names[i]);
      h.check(
          found.volume == volumes[i] && found.pitch == pitches[i],
          names[i] + " played at volume " + found.volume + " and pitch " + found.pitch);
    }
  }

  /** A replicated book is in ALERT: the node says so and a direct packet changes nothing. */
  private static String replicatedRefused(Harness h) throws Exception {
    BlockPos table = setUp(h, 900, REPLICATED_SHARPNESS_BOOK);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.awaitClientNode(h, TRANSMUTE, 1);

    NodeScenarios.Snapshot shown = NodeScenarios.hover(h, TRANSMUTE);
    h.check(
        h.onClient(() -> transmuteNodeState()) == NodeState.ALERT,
        "the transmute node is not in ALERT");
    h.check(
        String.join(" ", shown.lines).contains("Replicated books cannot be transmuted!"),
        "the transmute description is " + shown.lines);

    sendTransmute(h);
    h.awaitTicks(SETTLE_TICKS);

    assertNothingChanged(h, table, "refused");
    return "a replicated book's transmute node is in ALERT and a direct packet is refused";
  }

  /** The book's enchantment is not on the shelves: the node is LOCKED and a packet is refused. */
  private static String notOnShelf(Harness h) throws Exception {
    BlockPos table = setUp(h, 920, LOOTING_BOOK);
    EnchantingScenarios.openTable(h, table);
    EnchantScenarios.load(h, ModItems.ANCIENT_BOOK, 0, EnchantScenarios::tool);
    EnchantScenarios.loadLapis(h);
    EnchantScenarios.awaitClientNode(h, TRANSMUTE, 1);

    NodeScenarios.Snapshot shown = NodeScenarios.hover(h, TRANSMUTE);
    h.check(
        h.onClient(() -> transmuteNodeState()) == NodeState.LOCKED,
        "the transmute node is not LOCKED");
    h.check(
        String.join(" ", shown.lines)
            .contains(
                "You must first add an Ancient Book of the same enchantment to the bookshelf."),
        "the transmute hint is " + shown.lines);

    sendTransmute(h);
    h.awaitTicks(SETTLE_TICKS);

    assertNothingChanged(h, table, "refused");
    return "a transmute of a book whose enchantment is not on the shelves is refused";
  }

  /** Builds the reference table at x, then gives the player the book, XP and lapis. */
  private static BlockPos setUp(Harness h, int x, String bookNbt) throws Exception {
    BlockPos table = NodeScenarios.setUpReference(h, x);
    String player = h.clientPlayerName();
    h.runServerCommand("clear " + player);
    h.onServer(
        () -> {
          h.serverPlayer().experienceLevel = 0;
          h.serverPlayer().addExperienceLevel(XP_LEVELS);
          return null;
        });
    EnchantScenarios.give(h, "minecraft:dye", Items.DYE, 4, 10);
    h.runServerCommand("give " + player + " immersiveenchanting:ancient_book 1 0 " + bookNbt);
    h.awaitUntil(
        "the Ancient Book to reach the client",
        false,
        () ->
            Minecraft.getMinecraft()
                .player
                .inventory
                .hasItemStack(new ItemStack(ModItems.ANCIENT_BOOK)),
        200);
    return table;
  }

  private static void sendTransmute(Harness h) throws Exception {
    h.onClient(
        () -> {
          ModPackets.sendToServer(new TransmutePacket());
          return null;
        });
  }

  /** Nothing dropped, the book still in the tool slot, 10 levels, 10 lapis, the table open. */
  private static void assertNothingChanged(Harness h, BlockPos table, String verb)
      throws Exception {
    h.check(
        h.onClient(() -> Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        "the table closed although transmute was " + verb);
    h.check(
        h.onServer(() -> droppedEntities(table).isEmpty()),
        "a book dropped although transmute was " + verb);
    h.check(
        tableStack(h, table, TOOL_SLOT).getItem() == ModItems.ANCIENT_BOOK,
        "the Ancient Book left the tool slot");
    h.check(experience(h) == XP_LEVELS, "experience is " + experience(h) + ", not 10");
    h.check(
        h.onServer(() -> serverMenu(h).getFuelSlot().getStack().getCount()) == 10,
        "lapis was consumed");
    EnchantingScenarios.closeScreen(h);
  }

  private static NodeState transmuteNodeState() {
    for (Node node : screen().enchantingTab().branchManager().getAllNodes()) {
      if (node.branchId().equals(TRANSMUTE)) {
        return node.getState();
      }
    }
    return null;
  }

  private static EnchantingTableScreen screen() {
    return (EnchantingTableScreen) Minecraft.getMinecraft().currentScreen;
  }

  /** The action bar text last shown by the client, without its formatting codes. */
  private static String awaitActionBar(Harness h) throws Exception {
    h.awaitUntil(
        "the action bar message",
        false,
        () -> actionBar().startsWith(ACTION_BAR_PREFIX),
        SETTLE_TICKS * 5);
    return actionBar();
  }

  private static String actionBar() {
    String message =
        (String)
            ReflectionHelper.getPrivateValue(
                GuiIngame.class, Minecraft.getMinecraft().ingameGUI, "overlayMessage");
    return clean(message);
  }

  private static void awaitScreenClosed(Harness h) throws Exception {
    h.awaitUntil(
        "the table screen to close",
        false,
        () -> !(Minecraft.getMinecraft().currentScreen instanceof EnchantingTableScreen),
        200);
  }

  private static List<EntityItem> droppedEntities(BlockPos table) {
    WorldServer world = Harness.world();
    AxisAlignedBB box = new AxisAlignedBB(table).grow(DROP_REACH);
    return new ArrayList<>(world.getEntitiesWithinAABB(EntityItem.class, box));
  }

  private static List<ItemStack> droppedStacks(BlockPos table) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem entity : droppedEntities(table)) {
      stacks.add(entity.getItem());
    }
    return stacks;
  }

  /** A copy of what the table holds in a slot, read from the server's table inventory. */
  private static ItemStack tableStack(Harness h, BlockPos table, int slot) throws Exception {
    return h.onServer(
        () ->
            TableInventoryCapability.get(Harness.world().getTileEntity(table))
                .getStack(slot)
                .copy());
  }

  private static int experience(Harness h) throws Exception {
    return h.onServer(() -> h.serverPlayer().experienceLevel);
  }

  private static EnchantingTableMenu serverMenu(Harness h) {
    return (EnchantingTableMenu) h.serverPlayer().openContainer;
  }

  private static String clean(String text) {
    return text == null ? "" : text.replaceAll(FORMATTING, "");
  }
}
