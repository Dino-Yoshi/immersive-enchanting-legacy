# Generated-container books follow the loot mode

This decision amends ADR 0001 and ADR 0005 for vanilla enchanted books placed directly into containers during chunk population. Some generators fill containers themselves, outside the loot-table wrapper, and upstream has no equivalent world-generation rule. The option is on by default and applies only to newly populated chunks; it does not add loot injection.

Containers that can be read without rolling a loot table are handled during generation. An ordinary Minecraft chest with an unrolled table waits for its first normal fill: loot is rolled first, then unchanged pre-placed books follow the option and mode at that time. This covers common chest interactions while leaving other loot behavior unchanged.

The mod remembers eligible unopened chests in memory only. A reload loses that eligibility, and vanilla may omit pre-placed items when it saves a chest with an unrolled table. Existing containers are not scanned, and the feature cannot distinguish a generator's intentional hand-placed book from another pre-placed book.

## Consequences

The option is limited to safely readable generated containers and ordinary Minecraft chests whose first fill uses the loot wrapper. Other containers and unwrapped tables are outside the delayed path; direct inventory rewrites or bypasses of normal fill are unsupported. Accepted limits and pack observations are listed in `docs/fidelity.md`.

## Amendment: the chunk-load hook (1.2.0)

Populate alone missed some structures. A structure built while its chunk generates, before the populate step runs, adds its containers to the world's tile entity list outside any generation scope, which opens at the first populate event and closes at the last world generator. Recurrent Complex's village library is one such structure. It fills each chest as it places it and has no later step that a handler could convert, so the chests never reached the scope and their vanilla books stayed.

A second hook runs when a chunk loads. The mod notes each chunk read from disk before its load event. A load with no such note is a fresh chunk, which was generated. The mod takes the tile entities from that chunk's own map and gives each container to the same conversion as the populate path, including the deferred marking for an unrolled chest. A note is forgotten once a load uses it, so a chunk loaded again after unloading is read from disk and is not treated as fresh.

A structure can also add its containers to a chunk after the chunk's load event, once the chunk is already in the world, and outside any generation scope. Recurrent Complex's village library does so, which a trace of its chests showed: the chunks loaded with no tile entities at all. A fresh chunk therefore stays recent for 200 ticks, and at the end of each tick the mod converts the containers that recent chunks have gained. A container that appears later than that is outside the rule.

A tile entity is claimed once across all three paths, so no two of them convert the same container. Otherwise the rule is unchanged: the same modes, the same converter, and no change for chunks read from disk. The option now applies to fresh chunks, not only to newly populated ones.
