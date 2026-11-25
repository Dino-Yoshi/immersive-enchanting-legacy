package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.config.ServerConfig;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

/**
 * Development-only server command. It spawns librarian villagers at the sender, uses their trades
 * to level them up, and replies with each one's offer count and enchanted book offers. Subcommands:
 *
 * <pre>
 * /ietesttrade option &lt;true|false&gt;   sets disableEnchantedBookTrades
 * /ietesttrade spawn &lt;count&gt;          replaces the tracked villagers with new ones
 * /ietesttrade givebook                 adds an enchanted book offer to the last tracked villager
 * /ietesttrade levelup                  starts the level-up timer of each tracked villager
 * /ietesttrade report                   replies with offers:books for each tracked villager
 * /ietesttrade clear                    removes the tracked villagers
 * </pre>
 */
final class TradeCommand extends CommandBase {

  static final String OPTION_REPLY = "ietest trade option: ";
  static final String REPORT_REPLY = "ietest trade report: ";
  static final String SPAWN_REPLY = "ietest trade spawned: ";

  private static final String NAME = "ietesttrade";
  private static final int GRID_WIDTH = 8;
  private static final List<EntityVillager> TRACKED = new ArrayList<>();

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietesttrade option <true|false> | spawn <count> | givebook | levelup | report | clear";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 2 && "option".equals(args[0])) {
      ServerConfig.villagers.disableEnchantedBookTrades = parseFlag(args[1]);
      reply(sender, OPTION_REPLY + ServerConfig.villagers.disableEnchantedBookTrades);
    } else if (args.length == 2 && "spawn".equals(args[0])) {
      spawn(sender, parseInt(args[1], 1, 64));
      reply(sender, SPAWN_REPLY + TRACKED.size());
    } else if (args.length == 1 && "givebook".equals(args[0])) {
      try {
        givebook();
      } catch (ReflectiveOperationException e) {
        throw new CommandException(e.toString());
      }
      reply(sender, SPAWN_REPLY + TRACKED.size());
    } else if (args.length == 1 && "levelup".equals(args[0])) {
      try {
        for (EntityVillager villager : TRACKED) {
          startLevelUp(villager);
        }
      } catch (ReflectiveOperationException e) {
        throw new CommandException(e.toString());
      }
      reply(sender, SPAWN_REPLY + TRACKED.size());
    } else if (args.length == 1 && "report".equals(args[0])) {
      reply(sender, REPORT_REPLY + describe());
    } else if (args.length == 1 && "clear".equals(args[0])) {
      clear();
      reply(sender, SPAWN_REPLY + 0);
    } else {
      throw new WrongUsageException(getUsage(sender));
    }
  }

  private static void spawn(ICommandSender sender, int count) throws CommandException {
    clear();
    BlockPos pos = sender.getPosition();
    // A villager in a chunk the server has not loaded is removed on its first tick, so load the
    // chunks around the spot first.
    for (int dx = -1; dx <= 1; dx++) {
      for (int dz = -1; dz <= 1; dz++) {
        sender.getEntityWorld().getChunk(pos.add(dx * 16, 0, dz * 16));
      }
    }
    for (int i = 0; i < count; i++) {
      EntityVillager villager = new EntityVillager(sender.getEntityWorld());
      // A grid one block apart, since villagers packed into one block take cramming damage.
      villager.setPosition(
          pos.getX() + 0.5 + i % GRID_WIDTH, pos.getY(), pos.getZ() + 0.5 + i / GRID_WIDTH);
      villager.enablePersistence();
      villager.setProfession(
          net.minecraftforge.fml.common.registry.ForgeRegistries.VILLAGER_PROFESSIONS.getValue(
              new net.minecraft.util.ResourceLocation("minecraft:librarian")));
      villager.getRecipes(null);
      boolean added = sender.getEntityWorld().spawnEntity(villager);
      if (!added) {
        throw new CommandException("not spawned at " + pos);
      }
      TRACKED.add(villager);
    }
  }

  /** Adds the book offer to the villager's own offer list, as an offer it already had. */
  private static void givebook() throws ReflectiveOperationException {
    if (TRACKED.isEmpty()) {
      return;
    }
    EntityVillager villager = TRACKED.get(TRACKED.size() - 1);
    villager.getRecipes(null);
    ItemStack book =
        ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(Enchantments.SHARPNESS, 1));
    Field field = EntityVillager.class.getDeclaredField("buyingList");
    field.setAccessible(true);
    ((MerchantRecipeList) field.get(villager))
        .add(new MerchantRecipe(new ItemStack(Items.EMERALD, 5), book));
  }

  /**
   * Starts the level-up timer the way a trade does. A real trade starts it only one time in five,
   * and it also drops XP and plays a sound, which swamps the server with forty villagers. So this
   * sets the two fields a trade sets, and the villager levels up once the timer runs out.
   */
  private static void startLevelUp(EntityVillager villager) throws ReflectiveOperationException {
    setField(villager, "timeUntilReset", 40);
    setField(villager, "needsInitilization", true);
  }

  private static void setField(EntityVillager villager, String name, Object value)
      throws ReflectiveOperationException {
    Field field = EntityVillager.class.getDeclaredField(name);
    field.setAccessible(true);
    field.set(villager, value);
  }

  private static void clear() {
    for (EntityVillager villager : TRACKED) {
      villager.setDead();
    }
    TRACKED.clear();
  }

  private static String describe() {
    List<String> tokens = new ArrayList<>();
    for (EntityVillager villager : TRACKED) {
      MerchantRecipeList offers = villager.getRecipes(null);
      int books = 0;
      for (MerchantRecipe offer : offers) {
        if (offer.getItemToSell().getItem() == Items.ENCHANTED_BOOK) {
          books++;
        }
      }
      tokens.add(offers.size() + ":" + books);
    }
    return tokens.isEmpty() ? "none" : String.join(" ", tokens);
  }

  private static boolean parseFlag(String text) throws WrongUsageException {
    if ("true".equals(text) || "false".equals(text)) {
      return Boolean.parseBoolean(text);
    }
    throw new WrongUsageException("/ietesttrade option <true|false>");
  }

  private static void reply(ICommandSender sender, String text) {
    sender.sendMessage(new TextComponentString(text));
  }
}
