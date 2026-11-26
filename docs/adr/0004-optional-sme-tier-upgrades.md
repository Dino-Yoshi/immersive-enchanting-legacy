# Tier upgrades from So Many Enchantments are an optional compat inside this mod

Upstream has no tier upgrades. This port adds them for So Many Enchantments (SME), which ships in RLCraft Dregora. SME upgrades an enchantment at its max level to its next tier, and its own upgrade code is a mixin into vanilla's enchanting table. This mod replaces that screen, so with both mods installed, upgrading could not be reached at all. The port therefore adds the upgrade to its own table, as a node on the source enchantment's branch.

This is the one fidelity exception to upstream. It is an optional compat that is active only when SME 1.0.8 or newer is loaded. It has internal hooks in branch building, canvas sizing, purchase and removal. Each hook does nothing without SME. SME is a compile-only dependency and is never bundled. Only one class refers to SME, and it is reached only after the version check, so a missing SME can never fail class loading. The upgrade list is read from SME's live recipes, never from its config, and it reaches clients through the same sync as the cost registry.

The public API is unchanged, so ADR 0003 holds. The hooks are internal, and addons see no new types.

Rejected:
- Handing off to SME's own upgrade screen. It was clunky in play.
- A separate upgrade panel beside the tree. It was disagreeable in play.
- A separate upgrade branch. It was superseded by the node on the source branch.
- A hold-key upgrade view. It was superseded by the node on the source branch.
- Guessing tier families from enchantment names. Names do not say which tiers SME links, and a name can match the wrong family.
- Generating recipe or family files. Pack makers would have to keep them in step with SME, and the live list already holds the answer.

Consequences:
- A full test run without SME proves nothing changes for players without it, so that run must stay green.
- SME changes are caught by the recorded upgrade lists, one per config, and by the check that compares them with SME's live list. When SME changes, the fixtures must be re-recorded.
- The table follows SME's tier order, enabled enchantments and Tier Upgrade Mode, so pack makers edit SME, not this mod, to change which upgrades exist.
- Upgrades that would create a clash are not offered, and the server refuses them, so the table never softlocks an item.
