package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Development-only server command for the spawned book scenarios. The listener acts on the one mob
 * that the command kills, while its drop event runs, and the reply lists what appeared:
 *
 * <pre>
 * /ietestspawn listener &lt;kind&gt;   the listener acts on the next target while its drops are made
 * /ietestspawn mob &lt;entity&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt; [carried] [rider] [after]   kills a target there
 * /ietestspawn attack &lt;x&gt; &lt;y&gt; &lt;z&gt;   a player kills a nearly dead zombie there, from the task queue
 * /ietestspawn tick &lt;x&gt; &lt;y&gt; &lt;z&gt;   in one tick: a throwing listener's drop event, then a book spawned there
 *     by hand, a carried book and a book from a listener, all at the spot
 * /ietestspawn place &lt;book|spill|toss&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt;   spawns outside any drop event
 * </pre>
 */
final class SpawnedDropCommand extends CommandBase {

  static final String REPLY = "ietest spawn: ";

  /** The message of the exception the throwing listener raises once. */
  static final String THROWN = "the test listener throws once";

  private static final String NAME = "ietestspawn";
  private static final double AREA_GROW = 4.0;
  private static final int CHEST_SLOT = 0;

  /** What the listener does to the target's drops. */
  enum Kind {
    NONE,
    SPAWN,
    SPAWN_ONE,
    ANCIENT,
    CANCEL,
    RESPAWN,
    NESTED,
    TOSS,
    CHEST,
    FRAME,
    CHUNK,
    NETHER,
    THREAD,
    THROW_ONCE
  }

  private static DropListener listener;
  private static EntityLivingBase target;

  /** Entities the listener made outside the target's area, whose stacks the reply reads. */
  private static final List<EntityItem> RECORDED = new ArrayList<>();

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestspawn listener <kind> | mob <entity> <x> <y> <z> [carried] [rider] [after]"
        + " | attack <x> <y> <z> | place <book|spill|toss> <x> <y> <z>";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 2 && "listener".equals(args[0])) {
      setListener(parseKind(args[1]));
      reply(sender, REPLY + "listener " + args[1]);
    } else if (args.length >= 5 && "mob".equals(args[0])) {
      reply(sender, describe(mob(server, args)));
    } else if (args.length == 4 && "tick".equals(args[0])) {
      reply(sender, describe(sameTick(server, spot(args, 1))));
    } else if (args.length == 4 && "attack".equals(args[0])) {
      attack(server, spot(args, 1));
      reply(sender, REPLY + "attack scheduled");
    } else if (args.length == 5 && "place".equals(args[0])) {
      reply(sender, describe(place(server, args[1], spot(args, 2))));
    } else {
      throw new WrongUsageException(getUsage(sender));
    }
  }

  private static Kind parseKind(String name) throws WrongUsageException {
    for (Kind kind : Kind.values()) {
      if (kind.name().equalsIgnoreCase(name)) {
        return kind;
      }
    }
    throw new WrongUsageException("/ietestspawn listener <kind>");
  }

  /** Registers the listener for the kind on the event bus, and removes any other. */
  private static void setListener(Kind kind) {
    if (listener != null) {
      MinecraftForge.EVENT_BUS.unregister(listener);
      listener = null;
    }
    if (kind != Kind.NONE) {
      listener = new DropListener(kind);
      MinecraftForge.EVENT_BUS.register(listener);
    }
  }

  private static List<ItemStack> mob(MinecraftServer server, String[] args)
      throws CommandException {
    WorldServer world = server.getWorld(0);
    List<String> flags = Arrays.asList(args).subList(5, args.length);
    EntityLiving mob = MobDropCommand.living(world, args[1]);
    mob.setPosition(number(args, 2), number(args, 3), number(args, 4));
    if (flags.contains("carried")) {
      carry(mob);
    }
    target = mob;
    world.spawnEntity(mob);
    EntityZombie rider = null;
    if (flags.contains("rider")) {
      rider = new EntityZombie(world);
      rider.setPosition(mob.posX, mob.posY, mob.posZ);
      carry(rider);
      world.spawnEntity(rider);
      rider.startRiding(mob);
    }
    MobDropCommand.kill(mob);
    if (flags.contains("after")) {
      spawnBook(world, mob, MobDropCommand.vanillaBook());
    }
    List<ItemStack> stacks = collect(world, mob.getEntityBoundingBox().grow(AREA_GROW));
    if (rider != null) {
      rider.setDead();
    }
    target = null;
    return stacks;
  }

  /**
   * Within one tick: a zombie's drop event throws, and the command checks the exception reached it.
   * Then a book is spawned at the spot by hand, a zombie carrying a book dies there with no
   * listener, and a zombie whose listener spawns a book dies there. The reply lists what appeared.
   */
  private static List<ItemStack> sameTick(MinecraftServer server, double[] spot)
      throws CommandException {
    WorldServer world = server.getWorld(0);
    EntityZombie thrower = zombie(world, spot);
    target = thrower;
    world.spawnEntity(thrower);
    boolean thrown = false;
    try {
      MobDropCommand.kill(thrower);
    } catch (IllegalStateException e) {
      if (!THROWN.equals(e.getMessage())) {
        throw e;
      }
      thrown = true;
    }
    if (!thrown) {
      throw new CommandException("the listener did not throw");
    }
    spawnBook(world, spot, MobDropCommand.vanillaBook());
    target = null;
    EntityZombie carrier = zombie(world, spot);
    carry(carrier);
    world.spawnEntity(carrier);
    MobDropCommand.kill(carrier);
    EntityZombie spawner = zombie(world, spot);
    target = spawner;
    world.spawnEntity(spawner);
    MobDropCommand.kill(spawner);
    target = null;
    return collect(world, around(spot));
  }

  private static EntityZombie zombie(WorldServer world, double[] spot) {
    EntityZombie zombie = new EntityZombie(world);
    zombie.setPosition(spot[0], spot[1], spot[2]);
    return zombie;
  }

  private static AxisAlignedBB around(double[] spot) {
    return new AxisAlignedBB(spot[0], spot[1], spot[2], spot[0], spot[1], spot[2]).grow(AREA_GROW);
  }

  private static void attack(MinecraftServer server, double[] spot) {
    WorldServer world = server.getWorld(0);
    EntityZombie zombie = zombie(world, spot);
    zombie.setHealth(0.1F);
    world.spawnEntity(zombie);
    target = zombie;
    EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
    server.addScheduledTask(() -> player.attackTargetEntityWithCurrentItem(zombie));
  }

  private static List<ItemStack> place(MinecraftServer server, String kind, double[] spot)
      throws CommandException {
    WorldServer world = server.getWorld(0);
    BlockPos pos = new BlockPos(spot[0], spot[1], spot[2]);
    switch (kind) {
      case "book":
        spawnBook(world, spot, MobDropCommand.vanillaBook());
        break;
      case "spill":
        spillChest(world, pos, MobDropCommand.vanillaBook());
        break;
      case "toss":
        toss(server.getPlayerList().getPlayers().get(0), MobDropCommand.vanillaBook());
        break;
      default:
        throw new WrongUsageException("/ietestspawn place <book|spill|toss> <x> <y> <z>");
    }
    return collect(world, around(spot));
  }

  private static double[] spot(String[] args, int from) {
    return new double[] {number(args, from), number(args, from + 1), number(args, from + 2)};
  }

  private static double number(String[] args, int index) {
    return Double.parseDouble(args[index]);
  }

  /** Reads and removes the recorded entities, then the items in the area. */
  private static List<ItemStack> collect(WorldServer world, AxisAlignedBB area) {
    List<ItemStack> stacks = new ArrayList<>();
    for (EntityItem item : RECORDED) {
      takeItem(item, stacks);
    }
    RECORDED.clear();
    for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, area)) {
      takeItem(item, stacks);
    }
    return stacks;
  }

  private static void takeItem(EntityItem item, List<ItemStack> stacks) {
    if (!item.isDead) {
      stacks.add(item.getItem());
      item.setDead();
    }
  }

  private static void carry(EntityLiving mob) {
    mob.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, MobDropCommand.carriedBook());
    mob.setDropChance(EntityEquipmentSlot.MAINHAND, 2.0F);
  }

  private static void spawnBook(WorldServer world, EntityLivingBase mob, ItemStack book) {
    spawnBook(world, new double[] {mob.posX, mob.posY, mob.posZ}, book);
  }

  private static void spawnBook(WorldServer world, double[] spot, ItemStack book) {
    world.spawnEntity(new EntityItem(world, spot[0], spot[1], spot[2], book));
  }

  private static void toss(EntityPlayerMP player, ItemStack book) {
    EntityItem item = ForgeHooks.onPlayerTossEvent(player, book, false);
    if (item != null) {
      RECORDED.add(item);
    }
  }

  /** Breaks a chest holding the book, so its contents spill at random places in the block. */
  private static void spillChest(WorldServer world, BlockPos pos, ItemStack book) {
    world.setBlockState(pos, Blocks.CHEST.getDefaultState());
    TileEntityChest chest = (TileEntityChest) world.getTileEntity(pos);
    chest.setInventorySlotContents(CHEST_SLOT, book);
    world.destroyBlock(pos, true);
  }

  private static ItemStack vanillaBookWithSharpness() {
    Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    enchantments.put(Enchantments.SHARPNESS, 2);
    ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
    EnchantmentUtil.setEnchantments(book, enchantments);
    return book;
  }

  static String describe(List<ItemStack> stacks) {
    return REPLY + LootCommand.describe(stacks);
  }

  private static void reply(ICommandSender sender, String text) {
    sender.sendMessage(new TextComponentString(text));
  }

  /** Acts on the target's drop event while it is registered. */
  static final class DropListener {

    private final Kind kind;
    private boolean thrown;

    DropListener(Kind kind) {
      this.kind = kind;
    }

    @SubscribeEvent
    public void act(LivingDropsEvent event) {
      if (event instanceof PlayerDropsEvent || event.getEntityLiving() != target) {
        return;
      }
      WorldServer world = (WorldServer) event.getEntityLiving().world;
      EntityLivingBase mob = event.getEntityLiving();
      switch (kind) {
        case NONE:
          break;
        case SPAWN:
          spawnBook(world, mob, MobDropCommand.vanillaBook());
          break;
        case SPAWN_ONE:
          spawnBook(world, mob, vanillaBookWithSharpness());
          break;
        case ANCIENT:
          spawnBook(world, mob, ancientBook());
          break;
        case CANCEL:
          spawnBook(world, mob, MobDropCommand.vanillaBook());
          event.setCanceled(true);
          break;
        case RESPAWN:
          event.setCanceled(true);
          for (EntityItem drop : event.getDrops()) {
            spawnBook(world, mob, drop.getItem().copy());
          }
          break;
        case NESTED:
          nested(world, mob);
          break;
        case TOSS:
          toss(
              world.getMinecraftServer().getPlayerList().getPlayers().get(0),
              MobDropCommand.vanillaBook());
          break;
        case CHEST:
          BlockPos pos = new BlockPos(mob.posX, mob.posY, mob.posZ);
          spillChest(world, pos, MobDropCommand.vanillaBook());
          spillChest(world, pos.east(), MobDropCommand.vanillaBook());
          break;
        case FRAME:
          breakFrame(
              world,
              new BlockPos(mob.posX, mob.posY, mob.posZ).east(),
              MobDropCommand.vanillaBook());
          break;
        case CHUNK:
          loadGroundBook(world, mob);
          break;
        case NETHER:
          inNether(world, mob);
          break;
        case THREAD:
          onOtherThread(world, mob);
          break;
        case THROW_ONCE:
          if (!thrown) {
            thrown = true;
            throw new IllegalStateException(THROWN);
          }
          spawnBook(world, mob, MobDropCommand.vanillaBook());
          break;
        default:
          throw new IllegalStateException("unknown kind " + kind);
      }
    }

    /**
     * A book spawned before the nested deaths, two nested mobs with books, a rider, and a book
     * after.
     */
    private static void nested(WorldServer world, EntityLivingBase mob) {
      spawnBook(world, mob, MobDropCommand.vanillaBook());
      EntityZombie zombie = new EntityZombie(world);
      zombie.setPosition(mob.posX, mob.posY, mob.posZ);
      carry(zombie);
      world.spawnEntity(zombie);
      MobDropCommand.kill(zombie);
      EntityDonkey donkey = new EntityDonkey(world);
      MobDropCommand.spawnWithBookInChest(world, donkey, mob.posX, mob.posY, mob.posZ);
      MobDropCommand.kill(donkey);
      for (Entity passenger : new ArrayList<>(mob.getPassengers())) {
        if (passenger instanceof EntityLivingBase) {
          MobDropCommand.kill((EntityLivingBase) passenger);
        }
      }
      spawnBook(world, mob, MobDropCommand.vanillaBook());
    }

    private static void breakFrame(WorldServer world, BlockPos pos, ItemStack book) {
      EntityItemFrame frame = new EntityItemFrame(world, pos, EnumFacing.NORTH);
      frame.setDisplayedItem(book);
      world.spawnEntity(frame);
      frame.onBroken(null);
    }

    /** Adds the book to a chunk and loads it, as a chunk load does for entities it stored. */
    private static void loadGroundBook(WorldServer world, EntityLivingBase mob) {
      EntityItem item =
          new EntityItem(world, mob.posX, mob.posY, mob.posZ, MobDropCommand.vanillaBook());
      Chunk chunk = world.getChunk(new BlockPos(mob.posX, mob.posY, mob.posZ));
      chunk.addEntity(item);
      world.loadEntities(Collections.<Entity>singletonList(item));
      RECORDED.add(item);
    }

    private static void inNether(WorldServer world, EntityLivingBase mob) {
      WorldServer nether = world.getMinecraftServer().getWorld(-1);
      EntityItem item =
          new EntityItem(nether, mob.posX, mob.posY, mob.posZ, MobDropCommand.vanillaBook());
      nether.spawnEntity(item);
      RECORDED.add(item);
    }

    /** Posts the spawn event from another thread, which must leave the book alone. */
    private static void onOtherThread(WorldServer world, EntityLivingBase mob) {
      EntityItem item =
          new EntityItem(world, mob.posX, mob.posY, mob.posZ, MobDropCommand.vanillaBook());
      Thread thread =
          new Thread(
              () -> MinecraftForge.EVENT_BUS.post(new EntityJoinWorldEvent(item, world)),
              "ietest-spawn-thread");
      thread.start();
      try {
        thread.join();
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException(e);
      }
      RECORDED.add(item);
    }

    private static ItemStack ancientBook() {
      ItemStack book = new ItemStack(ModItems.ANCIENT_BOOK);
      EnchantmentUtil.setStoredEnchantment(book, Enchantments.SHARPNESS);
      return book;
    }
  }
}
