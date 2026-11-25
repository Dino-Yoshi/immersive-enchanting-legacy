# Immersive Enchanting Legacy

Immersive Enchanting Legacy brings Alfie's Immersive Enchanting to
Minecraft 1.12.2 on Forge. The enchanting table opens a new screen where
enchantments unlocked by Ancient Books on nearby chiseled bookshelves are
bought one level at a time with experience, lapis and materials.

It is a port of Immersive Enchanting 6.0.1 and follows its behaviour and
look as closely as 1.12.2 allows. Alfie, the original author, gave
permission for the port.

## Features

Ancient Books unlock enchantments on the table, and they also turn up in
loot. Two layers add them to chests in ten structure tables, such as the
desert pyramid, the simple dungeon and the woodland mansion. The flat
layer can add any enabled enchantment, and the themed layer draws from a
list that suits each structure.

Enchanted books that vanilla loot would give are changed by the server
option `enchantedBookLootMode`. It defaults to `REPLACE`, which gives
one Ancient Book per enchantment, and `REMOVE` deletes the book instead.
Librarians stop selling enchanted books while
`disableEnchantedBookTrades` is on, and it is on by default.

## Building

Run `./gradlew build`. The jar is written to `build/libs/`.

## License

Immersive Enchanting Legacy is licensed under the Creative Commons
Attribution-NonCommercial 4.0 International license, the same license as
the original. See `LICENSE`. Immersive Enchanting is the work of Alfie.
