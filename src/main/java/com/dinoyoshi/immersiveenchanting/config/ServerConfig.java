package com.dinoyoshi.immersiveenchanting.config;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(
    modid = ImmersiveEnchanting.MODID,
    name = ImmersiveEnchanting.MODID + "/server",
    category = "")
@Config.LangKey("immersiveenchanting.config.server")
@Mod.EventBusSubscriber(modid = ImmersiveEnchanting.MODID)
public final class ServerConfig {

  @Config.LangKey("immersiveenchanting.config.category.bookshelves")
  public static final Bookshelves bookshelves = new Bookshelves();

  @Config.LangKey("immersiveenchanting.config.category.enchantingtable")
  public static final EnchantingTable enchantingtable = new EnchantingTable();

  @Config.LangKey("immersiveenchanting.config.category.loot")
  public static final Loot loot = new Loot();

  @Config.LangKey("immersiveenchanting.config.category.villagers")
  public static final Villagers villagers = new Villagers();

  private ServerConfig() {}

  public static final class Bookshelves {

    @Config.Comment("Allow Ancient Books in Inspirations bookshelves to unlock enchantments.")
    @Config.LangKey("immersiveenchanting.config.enable_inspirations_bookshelves")
    public boolean enableInspirationsBookshelves = true;

    @Config.Comment(
        "The number of blocks in the X-position that the enchanting table can detect chiseled bookshelves. Each 'row' can hold up to 96 books. If you have many enchantments, you may need to increase this value to provide more space.")
    @Config.LangKey("immersiveenchanting.config.bookshelf_search_x")
    @Config.RangeInt(min = 2, max = 8)
    public int bookshelfSearchX = 2;

    @Config.Comment(
        "The number of blocks in the Y-position that the enchanting table can detect chiseled bookshelves. Each 'row' can hold up to 96 books. If you have many enchantments, you may need to increase this value to provide more space.")
    @Config.LangKey("immersiveenchanting.config.bookshelf_search_y")
    @Config.RangeInt(min = 1, max = 8)
    public int bookshelfSearchY = 3;

    @Config.Comment(
        "The number of blocks in the Z-position that the enchanting table can detect chiseled bookshelves. Each 'row' can hold up to 96 books. If you have many enchantments, you may need to increase this value to provide more space.")
    @Config.LangKey("immersiveenchanting.config.bookshelf_search_z")
    @Config.RangeInt(min = 2, max = 8)
    public int bookshelfSearchZ = 2;
  }

  public static final class EnchantingTable {

    @Config.Comment("Allow enchantments to be removed in the enchanting table.")
    @Config.LangKey("immersiveenchanting.config.allow_enchantment_removal")
    public boolean allowEnchantmentRemoval = true;

    @Config.Comment(
        "If enabled, enchantments that have not been found will be obfuscated in the enchanting table.")
    @Config.LangKey("immersiveenchanting.config.obfuscate_locked_enchantments")
    public boolean obfuscateLockedEnchantments = true;

    @Config.Comment(
        "If enabled, Ancient Books are no longer required to unlock enchantments at the enchanting table. Enchantments still cost experience and materials as usual.")
    @Config.LangKey("immersiveenchanting.config.disable_ancient_book_requirement")
    public boolean disableAncientBookRequirement = false;
  }

  public static final class Loot {

    @Config.Comment({
      "What happens to vanilla enchanted books from loot and mob drops.",
      "REPLACE makes one Ancient Book per enchantment; REMOVE deletes the book.",
      "KEEP leaves it vanilla. Eligible books placed during chunk generation",
      "also follow this mode when worldGenBooksFollowMode is enabled."
    })
    @Config.LangKey("immersiveenchanting.config.enchanted_book_loot_mode")
    public EnchantedBookLootMode enchantedBookLootMode = EnchantedBookLootMode.REPLACE;

    @Config.Comment({
      "If enabled, eligible vanilla books placed during chunk generation follow",
      "enchantedBookLootMode. Unopened eligible chests are remembered only in memory",
      "until first fill; a reload forgets them. Existing containers are not scanned."
    })
    @Config.LangKey("immersiveenchanting.config.world_gen_books_follow_mode")
    public boolean worldGenBooksFollowMode = true;
  }

  public static final class Villagers {

    @Config.Comment(
        "If enabled, librarians no longer offer enchanted books, neither when they are first given trades nor when they level up. Offers they already have are kept.")
    @Config.LangKey("immersiveenchanting.config.disable_enchanted_book_trades")
    public boolean disableEnchantedBookTrades = true;
  }

  public enum EnchantedBookLootMode {
    REPLACE,
    REMOVE,
    KEEP
  }

  public static boolean areAncientBooksRequired() {
    return !enchantingtable.disableAncientBookRequirement;
  }

  /** The search radius as a vector: x and z out from the table, y up from its block. */
  public static BlockPos getBookshelfSearchRadius() {
    return new BlockPos(
        bookshelves.bookshelfSearchX, bookshelves.bookshelfSearchY, bookshelves.bookshelfSearchZ);
  }

  @SubscribeEvent
  public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
    if (ImmersiveEnchanting.MODID.equals(event.getModID())) {
      ConfigManager.sync(ImmersiveEnchanting.MODID, Config.Type.INSTANCE);
    }
  }
}
