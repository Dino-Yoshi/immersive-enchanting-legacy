package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.AbstractChestHorse;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Development-only server command for the mob drop scenarios. It sets the test listener that adds
 * drops, and it kills a mob, a player or a chested animal in the tick it is spawned, then replies
 * with the drops that appeared and removes them:
 *
 * <pre>
 * /ietestdrops listener none|book|ancient   the listener adds nothing, a vanilla enchanted book
 *     with three enchantments, or an Ancient Book to every living drop list
 * /ietestdrops mob &lt;entity&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt;   a mob killed where it spawns
 * /ietestdrops carried &lt;entity&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt;   the same, holding a vanilla book that always drops
 * /ietestdrops animal &lt;donkey|llama&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt;   a chested animal holding a vanilla book
 * /ietestdrops player &lt;name&gt;   kills the player, then respawns it
 * </pre>
 */
final class MobDropCommand extends CommandBase {

  static final String REPLY = "ietest drops: ";

  private static final String NAME = "ietestdrops";
  private static final double AREA_GROW = 4.0;
  private static final int CHEST_TOGGLE_SLOT = 499;
  private static final int FIRST_CHEST_SLOT = 2;

  /** What the test listener adds to a living drop list. */
  enum Listener {
    NONE,
    BOOK,
    ANCIENT
  }

  private static DropListener listener;

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestdrops listener <none|book|ancient> | mob <entity> <x> <y> <z>"
        + " | carried <entity> <x> <y> <z> | animal <donkey|llama> <x> <y> <z> | player <name>";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 2 && "listener".equals(args[0])) {
      setListener(parseListener(args[1]));
      reply(sender, REPLY + "listener " + args[1]);
    } else if (args.length == 5 && ("mob".equals(args[0]) || "carried".equals(args[0]))) {
      WorldServer world = server.getWorld(0);
      EntityLiving mob = living(world, args[1]);
      mob.setPosition(parseDouble(args[2]), parseDouble(args[3]), parseDouble(args[4]));
      if ("carried".equals(args[0])) {
        mob.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, carriedBook());
        mob.setDropChance(EntityEquipmentSlot.MAINHAND, 2.0F);
      }
      reply(sender, describe(killSpawned(world, mob)));
    } else if (args.length == 5 && "animal".equals(args[0])) {
      WorldServer world = server.getWorld(0);
      AbstractChestHorse animal = chestedAnimal(world, args[1]);
      spawnWithBookInChest(
          world, animal, parseDouble(args[2]), parseDouble(args[3]), parseDouble(args[4]));
      List<ItemStack> drops = dropsOf(world, animal);
      animal.setDead();
      reply(sender, describe(drops));
    } else if (args.length == 2 && "player".equals(args[0])) {
      EntityPlayerMP player = getPlayer(server, sender, args[1]);
      WorldServer world = server.getWorld(0);
      reply(sender, describe(dropsOf(world, player)));
      server.getPlayerList().recreatePlayerEntity(player, 0, false);
    } else {
      throw new WrongUsageException(getUsage(sender));
    }
  }

  private static Listener parseListener(String name) throws WrongUsageException {
    for (Listener kind : Listener.values()) {
      if (kind.name().equalsIgnoreCase(name)) {
        return kind;
      }
    }
    throw new WrongUsageException("/ietestdrops listener <none|book|ancient>");
  }

  /** Registers the listener for the kind on the event bus, and removes any other. */
  static void setListener(Listener kind) {
    if (listener != null) {
      MinecraftForge.EVENT_BUS.unregister(listener);
      listener = null;
    }
    if (kind != Listener.NONE) {
      listener = new DropListener(kind);
      MinecraftForge.EVENT_BUS.register(listener);
    }
  }

  /** Spawns the chested animal at the spot, with a chest that holds a vanilla book. */
  static void spawnWithBookInChest(
      WorldServer world, AbstractChestHorse animal, double x, double y, double z) {
    animal.setPosition(x, y, z);
    animal.onInitialSpawn(world.getDifficultyForLocation(animal.getPosition()), null);
    world.spawnEntity(animal);
    animal.replaceItemInInventory(CHEST_TOGGLE_SLOT, ItemStack.EMPTY);
    animal.replaceItemInInventory(CHEST_TOGGLE_SLOT, new ItemStack(Blocks.CHEST));
    IInventory chest =
        ObfuscationReflectionHelper.getPrivateValue(
            AbstractHorse.class, animal, "horseChest", "field_110296_bG");
    chest.setInventorySlotContents(FIRST_CHEST_SLOT, carriedBook());
  }

  static EntityLiving living(WorldServer world, String name) throws CommandException {
    Entity entity = EntityList.createEntityByIDFromName(new ResourceLocation(name), world);
    if (!(entity instanceof EntityLiving)) {
      throw new CommandException("no mob " + name);
    }
    return (EntityLiving) entity;
  }

  private static AbstractChestHorse chestedAnimal(WorldServer world, String name)
      throws CommandException {
    if (!("donkey".equals(name) || "llama".equals(name))) {
      throw new CommandException("no chested animal " + name);
    }
    return (AbstractChestHorse) living(world, "minecraft:" + name);
  }

  /**
   * Spawns the mob and kills it in the same tick, so a peaceful world does not despawn it first.
   */
  static List<ItemStack> killSpawned(WorldServer world, EntityLiving mob) {
    world.spawnEntity(mob);
    List<ItemStack> drops = dropsOf(world, mob);
    mob.setDead();
    return drops;
  }

  /** Kills the entity, so its drops are made. */
  static void kill(EntityLivingBase entity) {
    entity.attackEntityFrom(DamageSource.OUT_OF_WORLD, Float.MAX_VALUE);
    // An attack can be refused, leaving the entity alive, so it dies here instead.
    if (entity.getHealth() > 0) {
      entity.onDeath(DamageSource.OUT_OF_WORLD);
    }
  }

  /** Kills the entity and reads and removes the drops that appeared around it. */
  static List<ItemStack> dropsOf(WorldServer world, EntityLivingBase entity) {
    kill(entity);
    AxisAlignedBB area = entity.getEntityBoundingBox().grow(AREA_GROW);
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, area)) {
      stacks.add(item.getItem());
      item.setDead();
    }
    return stacks;
  }

  /** A vanilla book with two enchantments, which a mob carries or a chest holds. */
  static ItemStack carriedBook() {
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    enchantments.put(Enchantments.SHARPNESS, 2);
    enchantments.put(Enchantments.LOOTING, 1);
    ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
    EnchantmentUtil.setEnchantments(book, enchantments);
    return book;
  }

  /** A vanilla book with three enchantments, which the test listener adds to drops. */
  static ItemStack vanillaBook() {
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    enchantments.put(Enchantments.SHARPNESS, 2);
    enchantments.put(Enchantments.LOOTING, 1);
    enchantments.put(Enchantments.UNBREAKING, 3);
    ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
    EnchantmentUtil.setEnchantments(book, enchantments);
    return book;
  }

  private static ItemStack ancientBook() {
    ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
    EnchantmentUtil.setStoredEnchantment(book, Enchantments.SHARPNESS);
    return book;
  }

  static String describe(List<ItemStack> stacks) {
    return REPLY + LootCommand.describe(stacks);
  }

  private static void reply(ICommandSender sender, String text) {
    sender.sendMessage(new TextComponentString(text));
  }

  /** Adds a book or an Ancient Book to each living drop list while it is registered. */
  static final class DropListener {

    private final Listener kind;

    DropListener(Listener kind) {
      this.kind = kind;
    }

    @SubscribeEvent
    public void addDrop(LivingDropsEvent event) {
      if (kind == Listener.NONE) {
        return;
      }
      ItemStack stack = kind == Listener.BOOK ? vanillaBook() : ancientBook();
      EntityLivingBase entity = event.getEntityLiving();
      event
          .getDrops()
          .add(new EntityItem(entity.world, entity.posX, entity.posY, entity.posZ, stack));
    }
  }
}
