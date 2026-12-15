# Generated-container books follow the loot mode

This decision amends ADR 0001 and ADR 0005 for vanilla enchanted books placed directly into containers during chunk population. Some generators fill containers themselves, outside the loot-table wrapper, and upstream has no equivalent world-generation rule. The option is on by default and applies only to newly populated chunks; it does not add loot injection.

Containers that can be read without rolling a loot table are handled during generation. An ordinary Minecraft chest with an unrolled table waits for its first normal fill: loot is rolled first, then unchanged pre-placed books follow the option and mode at that time. This covers common chest interactions while leaving other loot behavior unchanged.

The mod remembers eligible unopened chests in memory only. A reload loses that eligibility, and vanilla may omit pre-placed items when it saves a chest with an unrolled table. Existing containers are not scanned, and the feature cannot distinguish a generator's intentional hand-placed book from another pre-placed book.

## Consequences

The option is limited to safely readable generated containers and ordinary Minecraft chests whose first fill uses the loot wrapper. Other containers and unwrapped tables are outside the delayed path; direct inventory rewrites or bypasses of normal fill are unsupported. Accepted limits and pack observations are listed in `docs/fidelity.md`.
