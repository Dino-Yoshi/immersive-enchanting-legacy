# Generated books follow the mode; other existing books stay unchanged

A vanilla enchanted book that a loot table or a mob's death creates follows `enchantedBookLootMode`. Loot tables are covered by the loot wrapper (ADR 0001). This ADR is the rule for mob drops. Books already in storage or carried by entities remain unchanged, except for the specific generated-container path in ADR 0006: vanilla books placed in eligible containers during chunk population follow the mode when `worldGenBooksFollowMode` is enabled.

On a mob's `LivingDropsEvent`, the drops present when the event starts are noted (by identity, and by a copy of each stack). When the event ends, only the books added since are converted. A book is added when it is a new entity that was not there at the start and whose stack equals none of the noted stacks.

A book spawned into the world follows the mode only when all of these hold:
- it is an entity spawned while the mob's own drop event is being posted on this thread;
- it is in the mob's world and was spawned at the mob's exact x and z;
- it was not added to a chunk, so it is new and not loaded;
- it is not one of the drops noted at the start, and its stack equals none of them;
- it was not tossed by a player;
- no other mob or player has died since the event started;
- `ForgeHooks.onLivingDrops` is on the call stack. A handler that threw leaves its note behind for the rest of the tick, but it is no longer on the stack, so its books are left.

Player deaths are skipped. Their drops are the player's own items, and `PlayerDropsEvent` is a subclass of the living drops event.

Rejected:
- Per-mod handlers. One rule covers every mod that adds or spawns a book, so no mod is named in the code and no mod's config is read.
- Scanning all item entities in the world. That would also catch books the player dropped or a chest spilled, which must stay as they are.
- Any position other than the mob's exact spot. Spawned books from a mob's death appear there, and anything elsewhere is not from this death.

Consequences:
- A mod that posts `LivingDropsEvent` itself, without `ForgeHooks`, gets its spawned books left. This is conservative and the fidelity notes say so.
- A book spawned away from the mob's spot is left.
- After another death during the event, spawned books are left. Added drops still follow the mode.
- A book whose stack equals one the mob carried is left, since it may be the carried book again.
- Listeners at the same priority that run outside the snapshot are not covered by it. The limits are listed in `docs/fidelity.md`.
