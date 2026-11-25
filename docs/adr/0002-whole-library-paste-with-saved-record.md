# Libraries are pasted whole from a saved record, not built in slices

Upstream builds a library as a jigsaw structure, which the game places chunk by chunk. 1.12.2 has no jigsaw and no datapack worldgen, and the vanilla way of building a structure in slices works out the ground height from whichever chunks happen to be loaded when the first slice is built. That gives libraries at different heights, halves cut off at chunk borders and sites that change between runs.

The mod keeps a saved record per library in each dimension's data (type, position, rotation, state). A site is picked from seeded candidates in the library type's grid cell, and the record is created pending. The place command creates a pending record at the operator's position instead. When every chunk under the footprint, plus a ring of one chunk around it, is loaded and terrain-populated, the whole library is pasted in one go and the record becomes built. The height is taken once, at that moment, from the ground at the footprint's centre.

Rejected:
- Vanilla-style slices, each chunk painting its own part. They need the height before the terrain exists, so the slices disagree, and a half-loaded library is visible.
- Recomputing the site from the seed every time, with nothing saved. It cannot hold a height or a state, so a library can move between sessions and a half-built one cannot resume.
- Forcing the surrounding chunks to generate so the library can be built at once. It makes world generation cascade and lag.

Consequences:
- A library appears once the player has loaded the area around it, not as soon as its site is chosen. Records stay pending across restarts and finish when the chunks do.
- Natural generation only touches newly generated chunks. A pending record is never moved, and a built one is never rebuilt over the player's changes.
- The paste must not overwrite an existing chiseled bookshelf, because replacing one drops its books.
- Positions do not match upstream's for the same seed, since 1.12.2 terrain differs. The terrain beard is an approximation.
