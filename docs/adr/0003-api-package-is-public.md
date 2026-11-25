# The api package is public, and changing it breaks addons

Upstream exposes its extension points as a public `api` package: tooltip description extensions, the node branch builder, node payloads and `BuildBranchesEvent`. Addons are meant to build against it. Everything in `com.dinoyoshi.immersiveenchanting.api` is public, except the `internal` subpackages, which hold the port's own implementations and may change at any time. From this ADR on, changing anything public (a rename, a moved type, a changed signature or a removed member) breaks addons, so it needs the same care as a release.

The port follows upstream's split, with three differences forced by 1.12.2:

- `RegisterDescriptionLayoutEvent` is posted on `MinecraftForge.EVENT_BUS` during `FMLPostInitializationEvent`, on the client only. Upstream posts it with `ModLoader.postEvent` at `FMLLoadCompleteEvent`.
- `BuildBranchesEvent` is posted on the Forge bus. Upstream fires it on the NeoForge bus.
- The API uses Java 8 types and 1.12.2 names. `NodeClickContext` is a final class with `screen()` and `node()`, not a record. `NodeData` and `NodePayload` use `ResourceLocation`, where upstream uses AlfinoLib's `ResourceId`.

`NodeData` keeps the same shape as upstream, with one difference. Upstream's constructor takes an id before the value, and that id is never read: `type()` returns the payload's own type in both. The port's constructor is `(value, handler)`, so an addon writes one fewer argument and cannot pass a type that disagrees with the payload.

`ModFilterLine` is internal. It holds one already-wrapped row of the mod filter's text, where upstream's holds the tooltip. The wrapping stays identical to the old output this way.

Public types reach into the GUI. Addons cannot use the API without these types from `gui`, which are not moved:

- `NodeTemplate` takes `NodeState` and `NodeTier` (in `gui.tab.enchanting.node`). Upstream's `NodeTemplate` takes the same two enums from the same package.
- `NodeClickContext` exposes `EnchantingTableScreen` and `Node`.
- `DescriptionLayoutExtension.extendLayout` takes a `NodeTooltip`.
- `BuildBranchesEvent` exposes `Canvas`, `NodeBranch` and `CostRegistry`.
- `BranchBuilder` takes a `Canvas`, and `build()` returns a `NodeBranch`.

Rejected:
- Moving these types into `api`. It would change a large part of the GUI for no gain in addon behaviour.
- Keeping the API package-private and exposing it through reflection. Addons would have no compile-time contract, and a rename would break them silently.
- A separate API jar. The mod is one jar, and a second artifact adds a build step with no user-visible benefit.

Consequences:
- The public surface is the 16 types outside `internal`: the events, `ApiPostEvents`, the description layout types and helpers, and the node types. `TooltipDescriptionExtensions` also has public wiring methods (`register`, `apply`, `rebuild`, and the subscribe helper the client calls). Addons should only use `register`. The others are kept public for the mod's own use and may be narrowed later with a deprecation, not silently.
- The `internal` subpackages are not public. An addon that imports them breaks without warning.
- Every API change from now on is a deliberate, versioned change, because addons compile against it.
- Upstream's API types and the port's counterparts are listed in `docs/fidelity.md`.
