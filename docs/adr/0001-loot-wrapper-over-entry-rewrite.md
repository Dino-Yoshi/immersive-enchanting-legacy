# Loot goes through a wrapper table, not rewritten entries

Upstream post-filters the finished loot list of every loot table with global loot modifiers. 1.12.2 has no such modifiers, and a loot function maps one stack to one stack, so it cannot turn one enchanted book into one Ancient Book per enchantment.

On `LootTableLoadEvent` (lowest priority) the mod calls `setTable` with a `LootTable` subclass that delegates to the original and post-filters `generateLootForPools`. `fillInventory` calls that method, so chests, mobs and fishing are all covered. Injection and replace/remove run in the same place, inject first.

Rejected: rewriting `enchant_*` functions in each table (one-to-many is impossible, `LootEntryItem.functions` is protected), and wrapping each pool entry (needs reflection to list entries, and wraps far more objects than needed).

Consequences:
- Books stored directly in container items do not pass through this wrapper, except eligible books placed during chunk population, which use the verified first-fill path in ADR 0006. Books in item frames, mob gear and other existing storage remain untouched.
- Injection tables are hardcoded upstream defaults for now. Upstream targets the same two layers; targets and enchantments that 1.12.2 lacks are dropped, not remapped.
- Villager offers are handled separately: enchanted-book offers are removed only when generated, as upstream does.
- The mod declares an optional load-after on LootTweaker, so its wrapper goes on last. The wrapper shares the wrapped table's pool list, so a table that LootTweaker edits keeps its original pools, and its loot, conversion and injection still apply. This holds on LootTweaker 0.3.1 and 0.5.1. In 0.5.1 the table is rebuilt by its bundled Daomephsta Loot Shared mod, which sorts before LootTweaker and so before this mod.
