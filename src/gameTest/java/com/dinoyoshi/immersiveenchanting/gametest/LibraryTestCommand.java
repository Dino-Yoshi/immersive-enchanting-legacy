package com.dinoyoshi.immersiveenchanting.gametest;

import com.dinoyoshi.immersiveenchanting.block.ChiseledBookshelfBlock;
import com.dinoyoshi.immersiveenchanting.block.ModBlocks;
import com.dinoyoshi.immersiveenchanting.block.entity.ChiseledBookshelfBlockEntity;
import com.dinoyoshi.immersiveenchanting.command.ImmersiveEnchantingCommand;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.structure.LibraryBuilder;
import com.dinoyoshi.immersiveenchanting.structure.LibraryCells;
import com.dinoyoshi.immersiveenchanting.structure.LibraryGrid;
import com.dinoyoshi.immersiveenchanting.structure.LibraryRecord;
import com.dinoyoshi.immersiveenchanting.structure.LibraryRecords;
import com.dinoyoshi.immersiveenchanting.structure.LibrarySite;
import com.dinoyoshi.immersiveenchanting.structure.LibraryType;
import com.dinoyoshi.immersiveenchanting.structure.SiteFacts;
import com.dinoyoshi.immersiveenchanting.structure.SiteFactsReader;
import com.dinoyoshi.immersiveenchanting.structure.SiteRules;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

/**
 * Development-only server command for the library scenarios. It reports what the server holds, so a
 * scenario can check a build without trusting the client's view of it:
 *
 * <pre>
 * /ietestlibrary records                      each record as type:x,y,z:degrees:STATE
 * /ietestlibrary disk                         the records the overworld data file holds, after a save
 * /ietestlibrary pending &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;type&gt; &lt;degrees&gt;  adds a pending record
 * /ietestlibrary census &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;dx&gt; &lt;dy&gt; &lt;dz&gt;  shelves, spawners, air, items in a box
 * /ietestlibrary floor &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;dx&gt; &lt;dz&gt;     columns with no solid block under y
 * /ietestlibrary surface &lt;x&gt; &lt;z&gt;               the height the build would take
 * /ietestlibrary chunk &lt;cx&gt; &lt;cz&gt;               whether a chunk is loaded, populated or generated
 * /ietestlibrary set &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;block&gt;      sets a block
 * /ietestlibrary shelf &lt;x&gt; &lt;y&gt; &lt;z&gt;          a chiseled bookshelf holding one book in slot 0
 * /ietestlibrary contents &lt;x&gt; &lt;y&gt; &lt;z&gt;        the item in slot 0 of the block there
 * /ietestlibrary block &lt;x&gt; &lt;y&gt; &lt;z&gt;           the registry name of a block
 * /ietestlibrary templateshelf &lt;type&gt;          an unrotated template shelf off the centre column
 * /ietestlibrary refuse [place|list]            the command run by a sender without op
 * /ietestlibrary shelves &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;dx&gt; &lt;dy&gt; &lt;dz&gt;  each shelf in a box, with its slots
 * /ietestlibrary rebuild &lt;type&gt; &lt;x&gt; &lt;z&gt;     builds the recorded library at that origin again
 * /ietestlibrary natural &lt;type&gt; &lt;cx&gt; &lt;cz&gt;      each candidate of a cell: chunk, degrees, biome
 * /ietestlibrary scan &lt;type&gt; &lt;radius&gt;          cells near the origin with a usable candidate
 * /ietestlibrary verdicts &lt;type&gt; &lt;cx&gt; &lt;cz&gt; [dim]  each candidate's verdict, resolved index, record
 * /ietestlibrary facts &lt;type&gt; &lt;cx&gt; &lt;cz&gt; &lt;degrees&gt;  the site facts of a loaded candidate
 * /ietestlibrary village &lt;x&gt; &lt;z&gt;              the village position the world holds nearest
 * /ietestlibrary dimension &lt;dim&gt; &lt;x&gt; &lt;z&gt;     moves the player into a dimension, flying
 * /ietestlibrary hover                        makes the sender creative and flying
 * /ietestlibrary where                        the sender's position and dimension
 * </pre>
 */
final class LibraryTestCommand extends CommandBase {

  static final String REPLY = "ietest library: ";

  private static final String NAME = "ietestlibrary";

  /** The height a player is moved to, above the ground of every dimension the tests visit. */
  private static final double MOVE_Y = 128;

  private static final String SHELF = "immersiveenchanting:chiseled_bookshelf";

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public String getUsage(ICommandSender sender) {
    return "/ietestlibrary records | pending <x> <y> <z> <type> <degrees> | census <x> <y> <z> <dx>"
        + " <dy> <dz> | floor <x> <y> <z> <dx> <dz> | surface <x> <z> | chunk <cx> <cz>"
        + " | set <x> <y> <z> <block> | shelf <x> <y> <z> | contents <x> <y> <z>"
        + " | block <x> <y> <z> | templateshelf <type> | disk | refuse [place|list]"
        + " | shelves <x> <y> <z> <dx> <dy> <dz> | rebuild <type> <x> <z>";
  }

  @Override
  public int getRequiredPermissionLevel() {
    return 2;
  }

  @Override
  public void execute(MinecraftServer server, ICommandSender sender, String[] args)
      throws CommandException {
    if (args.length == 0) {
      throw new WrongUsageException(getUsage(sender));
    }
    // Queries read the dimension the sender stands in, so a check in the End reads the End.
    WorldServer world =
        sender.getEntityWorld() instanceof WorldServer
            ? (WorldServer) sender.getEntityWorld()
            : server.getWorld(0);
    switch (args[0]) {
      case "records":
        if (args.length > 2) {
          throw new WrongUsageException(getUsage(sender));
        }
        WorldServer recordWorld = args.length == 2 ? server.getWorld(parseInt(args[1])) : world;
        reply(sender, "records", describe(LibraryRecords.of(recordWorld).all()));
        return;
      case "disk":
        requireArgs(sender, args, 1);
        reply(sender, "disk", savedRecords(world));
        return;
      case "pending":
        requireArgs(sender, args, 6);
        LibraryRecords.of(world)
            .add(
                new LibraryRecord(
                    type(args[4]), parseBlockPos(sender, args, 1, false), rotation(args[5])));
        reply(sender, "pending", "ok");
        return;
      case "census":
        requireArgs(sender, args, 7);
        reply(sender, "census", census(world, sender, args));
        return;
      case "floor":
        requireArgs(sender, args, 6);
        reply(sender, "floor", "gaps=" + floorGaps(world, sender, args));
        return;
      case "surface":
        requireArgs(sender, args, 3);
        int x = parseInt(args[1]);
        int z = parseInt(args[2]);
        reply(sender, "surface", String.valueOf(LibraryBuilder.surfaceY(world, x, z)));
        return;
      case "chunk":
        requireArgs(sender, args, 3);
        reply(sender, "chunk", chunk(world, parseInt(args[1]), parseInt(args[2])));
        return;
      case "set":
        requireArgs(sender, args, 5);
        Block block = getBlockByText(sender, args[4]);
        world.setBlockState(parseBlockPos(sender, args, 1, false), block.getDefaultState(), 2);
        reply(sender, "set", "ok");
        return;
      case "shelf":
        requireArgs(sender, args, 4);
        shelf(world, parseBlockPos(sender, args, 1, false));
        reply(sender, "shelf", "ok");
        return;
      case "contents":
        requireArgs(sender, args, 4);
        reply(sender, "contents", contents(world, parseBlockPos(sender, args, 1, false)));
        return;
      case "block":
        requireArgs(sender, args, 4);
        BlockPos at = parseBlockPos(sender, args, 1, false);
        reply(
            sender,
            "block",
            Block.REGISTRY.getNameForObject(world.getBlockState(at).getBlock()).toString());
        return;
      case "refuse":
        if (args.length > 2) {
          throw new WrongUsageException(getUsage(sender));
        }
        reply(sender, "refuse", refuse(server, args.length == 2 ? args[1] : "place"));
        return;
      case "templateshelf":
        requireArgs(sender, args, 2);
        reply(sender, "templateshelf", templateShelf(type(args[1])));
        return;
      case "shelves":
        requireArgs(sender, args, 7);
        reply(sender, "shelves", shelves(world, sender, args));
        return;
      case "rebuild":
        requireArgs(sender, args, 4);
        LibraryRecord existing =
            LibraryRecords.of(world)
                .find(type(args[1]), new BlockPos(parseInt(args[2]), 0, parseInt(args[3])));
        if (existing == null) {
          reply(sender, "rebuild", "none");
          return;
        }
        LibraryBuilder.build(world, existing);
        reply(sender, "rebuild", "ok");
        return;
      case "natural":
        requireArgs(sender, args, 4);
        reply(
            sender, "natural", natural(world, type(args[1]), parseInt(args[2]), parseInt(args[3])));
        return;
      case "scan":
        requireArgs(sender, args, 3);
        reply(sender, "scan", scan(world, type(args[1]), parseInt(args[2])));
        return;
      case "verdicts":
        if (args.length != 4 && args.length != 5) {
          throw new WrongUsageException(getUsage(sender));
        }
        WorldServer cellWorld = args.length == 5 ? server.getWorld(parseInt(args[4])) : world;
        reply(
            sender,
            "verdicts",
            verdicts(cellWorld, type(args[1]), parseInt(args[2]), parseInt(args[3])));
        return;
      case "facts":
        requireArgs(sender, args, 5);
        reply(
            sender,
            "facts",
            facts(world, type(args[1]), parseInt(args[2]), parseInt(args[3]), rotation(args[4])));
        return;
      case "village":
        requireArgs(sender, args, 3);
        BlockPos village =
            world
                .getChunkProvider()
                .getNearestStructurePos(
                    world,
                    "Village",
                    new BlockPos(parseInt(args[1]), 64, parseInt(args[2])),
                    false);
        reply(sender, "village", village == null ? "none" : village.getX() + " " + village.getZ());
        return;
      case "dimension":
        requireArgs(sender, args, 4);
        moveToDimension(sender, parseInt(args[1]), parseInt(args[2]), parseInt(args[3]));
        reply(sender, "dimension", "ok");
        return;
      case "where":
        requireArgs(sender, args, 1);
        EntityPlayerMP here = getCommandSenderAsPlayer(sender);
        reply(
            sender,
            "where",
            String.format(
                "%.1f %.1f %.1f dim=%d", here.posX, here.posY, here.posZ, here.dimension));
        return;
      case "hover":
        requireArgs(sender, args, 1);
        hover(getCommandSenderAsPlayer(sender));
        reply(sender, "hover", "ok");
        return;
      default:
        throw new WrongUsageException(getUsage(sender));
    }
  }

  private static void requireArgs(ICommandSender sender, String[] args, int count)
      throws WrongUsageException {
    if (args.length != count) {
      throw new WrongUsageException("/ietestlibrary " + args[0]);
    }
  }

  private static void reply(ICommandSender sender, String subcommand, String text) {
    sender.sendMessage(new TextComponentString(REPLY + subcommand + ": " + text));
  }

  /**
   * Saves the overworld's data, then reads its file into a new store, so a scenario sees the
   * records a restart would load.
   */
  private static String savedRecords(WorldServer world) throws CommandException {
    world.getPerWorldStorage().saveAllData();
    File file = world.getSaveHandler().getMapFileFromName(LibraryRecords.NAME);
    try (InputStream in = new FileInputStream(file)) {
      NBTTagCompound root = CompressedStreamTools.readCompressed(in);
      LibraryRecords loaded = new LibraryRecords(LibraryRecords.NAME);
      loaded.readFromNBT(root.getCompoundTag("data"));
      return describe(loaded.all());
    } catch (IOException e) {
      throw new CommandException("could not read " + file);
    }
  }

  private static String describe(List<LibraryRecord> records) {
    List<String> tokens = new ArrayList<>();
    for (LibraryRecord record : records) {
      BlockPos origin = record.origin();
      tokens.add(
          String.format(
              "%s:%d,%d,%d:%d:%s",
              record.type().id(),
              origin.getX(),
              origin.getY(),
              origin.getZ(),
              degrees(record.rotation()),
              record.state()));
    }
    return tokens.isEmpty() ? "none" : String.join(" ", tokens);
  }

  private static String census(WorldServer world, ICommandSender sender, String[] args)
      throws CommandException {
    BlockPos min = parseBlockPos(sender, args, 1, false);
    int sizeX = parseInt(args[4]);
    int sizeY = parseInt(args[5]);
    int sizeZ = parseInt(args[6]);
    int shelves = 0;
    int spawners = 0;
    int air = 0;
    for (int x = min.getX(); x < min.getX() + sizeX; x++) {
      for (int y = min.getY(); y < min.getY() + sizeY; y++) {
        for (int z = min.getZ(); z < min.getZ() + sizeZ; z++) {
          IBlockState state = world.getBlockState(new BlockPos(x, y, z));
          String name = Block.REGISTRY.getNameForObject(state.getBlock()).toString();
          if (SHELF.equals(name)) {
            shelves++;
          } else if ("minecraft:mob_spawner".equals(name)) {
            spawners++;
          } else if (state.getBlock() == Blocks.AIR) {
            air++;
          }
        }
      }
    }
    AxisAlignedBB box =
        new AxisAlignedBB(
            min.getX(),
            min.getY(),
            min.getZ(),
            min.getX() + sizeX,
            min.getY() + sizeY,
            min.getZ() + sizeZ);
    List<EntityItem> dropped = world.getEntitiesWithinAABB(EntityItem.class, box);
    List<String> listed = new ArrayList<>();
    for (EntityItem item : dropped) {
      BlockPos at = item.getPosition();
      listed.add(
          item.getItem().getItem().getRegistryName()
              + "@"
              + at.getX()
              + ","
              + at.getY()
              + ","
              + at.getZ());
    }
    return "shelves="
        + shelves
        + " spawners="
        + spawners
        + " air="
        + air
        + " items="
        + dropped.size()
        + " list="
        + (listed.isEmpty() ? "none" : String.join(";", listed));
  }

  private static String floorGaps(WorldServer world, ICommandSender sender, String[] args)
      throws CommandException {
    BlockPos min = parseBlockPos(sender, args, 1, false);
    int dx = parseInt(args[4]);
    int dz = parseInt(args[5]);
    int gaps = 0;
    for (int x = min.getX(); x < min.getX() + dx; x++) {
      for (int z = min.getZ(); z < min.getZ() + dz; z++) {
        BlockPos below = new BlockPos(x, min.getY() - 1, z);
        if (!world.getBlockState(below).getMaterial().isSolid()) {
          gaps++;
        }
      }
    }
    return String.valueOf(gaps);
  }

  /**
   * Every chiseled bookshelf in a box, in x, y, z order. Each shelf's six slots are listed as "-"
   * when empty, the item's registry name, or "item/enchantment" for an Ancient Book. A slot whose
   * occupied state disagrees with its item counts as a mismatch.
   */
  private static String shelves(WorldServer world, ICommandSender sender, String[] args)
      throws CommandException {
    BlockPos min = parseBlockPos(sender, args, 1, false);
    int sizeX = parseInt(args[4]);
    int sizeY = parseInt(args[5]);
    int sizeZ = parseInt(args[6]);
    int count = 0;
    int mismatches = 0;
    List<String> shelves = new ArrayList<>();
    for (int x = min.getX(); x < min.getX() + sizeX; x++) {
      for (int y = min.getY(); y < min.getY() + sizeY; y++) {
        for (int z = min.getZ(); z < min.getZ() + sizeZ; z++) {
          BlockPos at = new BlockPos(x, y, z);
          if (world.getBlockState(at).getBlock() != ModBlocks.CHISELED_BOOKSHELF) {
            continue;
          }
          count++;
          IBlockState state = world.getBlockState(at).getActualState(world, at);
          TileEntity tile = world.getTileEntity(at);
          List<String> slots = new ArrayList<>();
          for (int slot = 0; slot < ChiseledBookshelfBlockEntity.SLOTS; slot++) {
            ItemStack stack =
                tile instanceof ChiseledBookshelfBlockEntity
                    ? ((ChiseledBookshelfBlockEntity) tile).getStack(slot)
                    : ItemStack.EMPTY;
            if (state.getValue(ChiseledBookshelfBlock.slotOccupied(slot)) == stack.isEmpty()) {
              mismatches++;
            }
            slots.add(encodeSlot(stack));
          }
          shelves.add(String.join(",", slots));
        }
      }
    }
    return "shelves="
        + count
        + " mismatch="
        + mismatches
        + " enc="
        + (shelves.isEmpty() ? "none" : String.join("|", shelves));
  }

  private static String encodeSlot(ItemStack stack) {
    if (stack.isEmpty()) {
      return "-";
    }
    if (stack.getItem() == ModItems.ANCIENT_BOOK) {
      Enchantment enchantment = EnchantmentUtil.getStoredEnchantment(stack);
      return stack.getItem().getRegistryName()
          + "/"
          + (enchantment == null ? "none" : Enchantment.REGISTRY.getNameForObject(enchantment));
    }
    return String.valueOf(stack.getItem().getRegistryName());
  }

  private static String chunk(WorldServer world, int cx, int cz) {
    Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
    boolean loaded = chunk != null;
    boolean populated = loaded && chunk.isTerrainPopulated();
    return "loaded="
        + loaded
        + " populated="
        + populated
        + " generated="
        + world.isChunkGeneratedAt(cx, cz);
  }

  private static void shelf(WorldServer world, BlockPos pos) {
    world.setBlockState(pos, ModBlocks.CHISELED_BOOKSHELF.getDefaultState(), 2);
    TileEntity tile = world.getTileEntity(pos);
    if (tile instanceof ChiseledBookshelfBlockEntity) {
      ((ChiseledBookshelfBlockEntity) tile).insert(0, new ItemStack(Items.BOOK));
    }
  }

  private static String contents(WorldServer world, BlockPos pos) {
    TileEntity tile = world.getTileEntity(pos);
    if (!(tile instanceof ChiseledBookshelfBlockEntity)) {
      return "none";
    }
    ItemStack stack = ((ChiseledBookshelfBlockEntity) tile).getStack(0);
    if (stack.isEmpty()) {
      return "slot0=empty";
    }
    return "slot0=" + stack.getItem().getRegistryName() + "x" + stack.getCount();
  }

  /** The first shelf in the unrotated template that is off the footprint's centre column. */
  private static String templateShelf(LibraryType type) throws CommandException {
    String path = "/assets/immersiveenchanting/structures/ancient_library_" + type.id() + ".nbt";
    try (InputStream in = LibraryTestCommand.class.getResourceAsStream(path)) {
      if (in == null) {
        throw new CommandException("no template at " + path);
      }
      NBTTagCompound template = CompressedStreamTools.readCompressed(in);
      NBTTagList palette = template.getTagList("palette", 10);
      NBTTagList blocks = template.getTagList("blocks", 10);
      for (int i = 0; i < blocks.tagCount(); i++) {
        NBTTagCompound block = blocks.getCompoundTagAt(i);
        String name = palette.getCompoundTagAt(block.getInteger("state")).getString("Name");
        NBTTagList pos = block.getTagList("pos", 3);
        int x = pos.getIntAt(0);
        int z = pos.getIntAt(2);
        if (SHELF.equals(name) && !(x == 9 && z == 10)) {
          return x + " " + pos.getIntAt(1) + " " + z;
        }
      }
    } catch (IOException e) {
      throw new CommandException("could not read " + path);
    }
    throw new CommandException("no shelf in " + path);
  }

  /**
   * Runs the place command as a sender without the op level, and names the error it gets. The real
   * player keeps their op level.
   */
  private static String refuse(MinecraftServer server, String subcommand) {
    ICommandSender nonOp =
        new ICommandSender() {
          @Override
          public String getName() {
            return "library-test-non-op";
          }

          @Override
          public boolean canUseCommand(int permLevel, String commandName) {
            return false;
          }

          @Override
          public World getEntityWorld() {
            return server.getWorld(0);
          }

          @Override
          public MinecraftServer getServer() {
            return server;
          }
        };
    try {
      String[] args =
          "list".equals(subcommand)
              ? new String[] {"list"}
              : new String[] {"place", LibraryType.DESERT.id(), "0"};
      new ImmersiveEnchantingCommand().execute(server, nonOp, args);
      return "allowed";
    } catch (CommandException e) {
      return e.getMessage();
    }
  }

  private static LibraryType type(String id) throws CommandException {
    LibraryType type = LibraryType.byId(id);
    if (type == null) {
      throw new CommandException("no library type " + id);
    }
    return type;
  }

  private static Rotation rotation(String degrees) throws CommandException {
    switch (degrees) {
      case "0":
        return Rotation.NONE;
      case "90":
        return Rotation.CLOCKWISE_90;
      case "180":
        return Rotation.CLOCKWISE_180;
      case "270":
        return Rotation.COUNTERCLOCKWISE_90;
      default:
        throw new CommandException("no rotation " + degrees);
    }
  }

  private static int degrees(Rotation rotation) {
    switch (rotation) {
      case CLOCKWISE_90:
        return 90;
      case CLOCKWISE_180:
        return 180;
      case COUNTERCLOCKWISE_90:
        return 270;
      default:
        return 0;
    }
  }

  /** The candidates of a cell with the biome the biome provider gives each centre. */
  private static String natural(WorldServer world, LibraryType type, int cellX, int cellZ) {
    List<String> tokens = new ArrayList<>();
    for (LibrarySite site : LibraryGrid.candidates(world.getSeed(), type, cellX, cellZ)) {
      tokens.add(
          site.chunkX()
              + ","
              + site.chunkZ()
              + ":"
              + degrees(site.rotation())
              + ":"
              + biomeAt(world, site));
    }
    return String.join(" ", tokens);
  }

  /**
   * The cells within a radius of the origin, in cells, that have a candidate centre the type may
   * use by biome (by distance for the End). Each cell lists its first such candidate.
   */
  private static String scan(WorldServer world, LibraryType type, int radius) {
    List<String> tokens = new ArrayList<>();
    for (int cellX = -radius; cellX <= radius; cellX++) {
      for (int cellZ = -radius; cellZ <= radius; cellZ++) {
        List<LibrarySite> sites = LibraryGrid.candidates(world.getSeed(), type, cellX, cellZ);
        for (int k = 0; k < sites.size(); k++) {
          LibrarySite site = sites.get(k);
          if (usable(world, type, site)) {
            tokens.add(
                cellX
                    + ","
                    + cellZ
                    + ":"
                    + k
                    + ":"
                    + site.chunkX()
                    + ","
                    + site.chunkZ()
                    + ":"
                    + degrees(site.rotation()));
            break;
          }
        }
      }
    }
    return tokens.isEmpty() ? "none" : String.join(" ", tokens);
  }

  private static boolean usable(WorldServer world, LibraryType type, LibrarySite site) {
    if (type == LibraryType.END) {
      return Math.hypot(site.centreX(), site.centreZ()) >= 1024;
    }
    return SiteRules.allowsBiome(type, biomeAt(world, site));
  }

  private static String biomeAt(WorldServer world, LibrarySite site) {
    BlockPos centre = new BlockPos(site.centreX(), 64, site.centreZ());
    return world.getBiomeProvider().getBiome(centre, Biomes.PLAINS).getRegistryName().toString();
  }

  /** Each candidate's verdict, then the resolved index and the record state at the cell. */
  private static String verdicts(WorldServer world, LibraryType type, int cellX, int cellZ) {
    SiteRules.Verdict[] verdicts = LibraryCells.of(world).verdicts(type, cellX, cellZ);
    List<LibrarySite> sites = LibraryGrid.candidates(world.getSeed(), type, cellX, cellZ);
    List<String> tokens = new ArrayList<>();
    for (int k = 0; k < verdicts.length; k++) {
      tokens.add(k + "=" + (verdicts[k] == null ? "unknown" : verdicts[k].name()));
    }
    OptionalInt winner = LibraryCells.firstPassing(verdicts);
    String record = "none";
    if (winner.isPresent()) {
      LibrarySite site = sites.get(winner.getAsInt());
      LibraryRecord found =
          LibraryRecords.of(world)
              .find(type, new BlockPos(site.chunkX() * 16, 0, site.chunkZ() * 16));
      if (found != null) {
        record = found.state().name();
      }
    }
    String resolved = winner.isPresent() ? String.valueOf(winner.getAsInt()) : "none";
    return String.join(" ", tokens) + " resolved=" + resolved + " record=" + record;
  }

  /** The facts read for a candidate whose centre chunk is loaded and populated. */
  private static String facts(
      WorldServer world, LibraryType type, int chunkX, int chunkZ, Rotation rotation) {
    LibrarySite site = new LibrarySite(chunkX, chunkZ, rotation);
    Chunk chunk =
        world
            .getChunkProvider()
            .getLoadedChunk(Math.floorDiv(site.centreX(), 16), Math.floorDiv(site.centreZ(), 16));
    if (chunk == null || !chunk.isTerrainPopulated()) {
      return "unloaded";
    }
    SiteFacts facts = SiteFactsReader.read(world, site, type);
    return "biome="
        + facts.centreBiome()
        + " water="
        + facts.waterOrLava()
        + " structure="
        + facts.structureOverlap()
        + " endstone="
        + facts.endStoneUnderCentre();
  }

  /** Moves the sender, a player, into a dimension and to a column above the ground. */
  private static void moveToDimension(ICommandSender sender, int dimension, int x, int z)
      throws CommandException {
    EntityPlayerMP player = getCommandSenderAsPlayer(sender);
    double targetX = x + 0.5;
    double targetZ = z + 0.5;
    if (player.dimension != dimension) {
      // Places the player at the target column, without the vanilla portal search or portal build.
      player.changeDimension(
          dimension, (target, entity, yaw) -> entity.setPosition(targetX, MOVE_Y, targetZ));
    }
    player.setPositionAndUpdate(targetX, MOVE_Y, targetZ);
    hover(player);
  }

  /**
   * Creative and flying. Void damage reaches a creative player who is not flying, and a dimension
   * change clears the flying flag, so this runs after every move.
   */
  private static void hover(EntityPlayerMP player) {
    player.setGameType(GameType.CREATIVE);
    player.capabilities.allowFlying = true;
    player.capabilities.isFlying = true;
    player.sendPlayerAbilities();
  }
}
