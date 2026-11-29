import loottweaker.LootTweaker;

// Each table gets one pool that always gives a prismarine crystal, which neither table gives on its own.
val dungeon = LootTweaker.getTable("minecraft:chests/simple_dungeon");
val dungeonMarker = dungeon.addPool("ietest_marker", 1, 1, 0, 0);
dungeonMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);

val fishing = LootTweaker.getTable("minecraft:gameplay/fishing");
val fishingMarker = fishing.addPool("ietest_marker", 1, 1, 0, 0);
fishingMarker.addItemEntry(<minecraft:prismarine_crystals>, 1, 0, [], []);
