import loottweaker.LootTweaker;

// Each table gets one pool that always gives a prismarine crystal, which neither table gives on its own.
val dungeon = LootTweaker.getTable("minecraft:chests/simple_dungeon");
val dungeonMarker = dungeon.addPool("ietest_marker", 1, 1, 0, 0);
dungeonMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);

// A vanilla enchanted book in a new pool, which must come out as an Ancient Book.
val dungeonBook = dungeon.addPool("ietest_book", 1, 1, 0, 0);
dungeonBook.addItemEntry(<minecraft:enchanted_book>.withTag({StoredEnchantments: [{id: "minecraft:protection", lvl: 1 as short}]}), 1, 0, [], []);

// The vanilla pool named main, which Forge names for the first pool without a name, gets an emerald
// that always rolls.
dungeon.getPool("main").addItemEntry(<minecraft:emerald>, 1000000, 0, [], []);

val fishing = LootTweaker.getTable("minecraft:gameplay/fishing");
val fishingMarker = fishing.addPool("ietest_marker", 1, 1, 0, 0);
fishingMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);

// The stronghold chests the flat world generates get the same marker and book as the dungeon.
val strongholdCorridor = LootTweaker.getTable("minecraft:chests/stronghold_corridor");
val strongholdCorridorMarker = strongholdCorridor.addPool("ietest_marker", 1, 1, 0, 0);
strongholdCorridorMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);
val strongholdCorridorBook = strongholdCorridor.addPool("ietest_book", 1, 1, 0, 0);
strongholdCorridorBook.addItemEntry(<minecraft:enchanted_book>.withTag({StoredEnchantments: [{id: "minecraft:protection", lvl: 1 as short}]}), 1, 0, [], []);

val strongholdLibrary = LootTweaker.getTable("minecraft:chests/stronghold_library");
val strongholdLibraryMarker = strongholdLibrary.addPool("ietest_marker", 1, 1, 0, 0);
strongholdLibraryMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);
val strongholdLibraryBook = strongholdLibrary.addPool("ietest_book", 1, 1, 0, 0);
strongholdLibraryBook.addItemEntry(<minecraft:enchanted_book>.withTag({StoredEnchantments: [{id: "minecraft:protection", lvl: 1 as short}]}), 1, 0, [], []);

val strongholdCrossing = LootTweaker.getTable("minecraft:chests/stronghold_crossing");
val strongholdCrossingMarker = strongholdCrossing.addPool("ietest_marker", 1, 1, 0, 0);
strongholdCrossingMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);
val strongholdCrossingBook = strongholdCrossing.addPool("ietest_book", 1, 1, 0, 0);
strongholdCrossingBook.addItemEntry(<minecraft:enchanted_book>.withTag({StoredEnchantments: [{id: "minecraft:protection", lvl: 1 as short}]}), 1, 0, [], []);
