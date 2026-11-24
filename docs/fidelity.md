# Fidelity against 6.0.1

The same fourteen GUI states are captured from the 6.0.1 reference runner and from this port, at the same frame: 940x498 at GUI scale 2. `scripts/compare-screenshots.sh` puts each pair side by side (`build/fidelity/<name>.png`, reference left, port right) and writes a difference image (`build/fidelity/diff-<name>.png`). The per-state metric is the count of differing pixels out of 468,120 (940x498).

Every pair was read by eye. The differences found are listed per state, with what was fixed in the port and what is accepted as a 1.12.2 deviation.

## Fixed in the port

- **Tooltip shading.** The container draws its slots with item lighting left on, so the node tooltip's description box, title box and text were shaded dark (about 0.4 of their colour) while the last line stayed bright. Vanilla's tooltips switch lighting off first; the port's enchanting-table tooltip now does too (`EnchantingTableScreen.updateTooltips`).
- **Canvas tile.** The port used the alt background tile whenever the tool slot was empty. Upstream uses the normal tile for the enchantments display, and the alt tile only for the mod-filter display (Tab held), which the MVP does not have. The port now always draws the normal tile (`Canvas.render`).
- **Node brightness.** Upstream's canvas blit drops the brightness colour for node sprites, node icons and branch lines, so only the background tiles fade when a tooltip is open. The port faded them too, so nodes went dark under a tooltip. The port's canvas blit helpers now draw at full brightness; only the tiles fade (`CanvasRenderable`, `Node`, `BranchTexture`, `CentralSlot`).

## Per state

Metric: differing pixels of 468,120 (percent). Figures are from the final comparison run.

**00-scene** (10.7%). The world is vanilla 1.12.2 terrain, sky, shelves and table model; the first-person arm and skin are the 1.12.2 player model; the hotbar, hearts and XP bar are the 1.12.2 HUD. None of this is the mod's GUI. Accepted, see the list below.

**01-table-open** (1.3%). The GUI, both frames, the table, the tab button and the inventory line up. Remaining differences: the world behind the GUI, and item and font glyphs. Accepted.

**02-sword-in-table** (1.1%). Node positions, branch lines, the sword in the centre, the tool, cost and fuel slots line up. Differences are the world and item textures. Accepted.

**03-after-enchant** (1.1%). Node states and the enchanted node match. Differences are the world, the item textures and the count digits drawn with the 1.12.2 font. Accepted.

**04-book-tab** (1.3%). Layout, scrollbar, filter checkboxes, search bar and locked-name obfuscation line up. Two differences:
- The count reads "27 enchantment(s)" in the port and "40" in 6.0.1. The 1.12.2 version has 27 of upstream's enchantments; the other 13 (Breach, Density, Wind Burst, Lunge, Channeling, Impaling, Loyalty, Riptide, Multishot, Piercing, Quick Charge, Soul Speed, Swift Sneak) are out of scope for this port, so the list is shorter. Accepted.
- The search bar caret blinks on a 500 ms cycle in both; the capture landed on a different phase. Capture timing, not a deviation.

**05-node-tooltip** (0.9%). After the shading fix the tooltip matches: title, cost lines, materials and fuel icons, the mouse hint. Differences are the item icon textures and the world. Accepted.

**06-locked-tooltip** (0.9%). The obfuscated title and description and the mouse hint line up. The galactic glyphs are the 1.12.2 alternate font. Accepted.

**07-tooltip-locked-open** (0.9%). The locked tooltip matches. The fuel icon is lapis in both; the fidelity states hold the fuel carousel on its first option, since the game-test setup registers a second gemLapis item for the carousel test. Accepted: test setup, not a port difference.

**08-remove-hold** (0.9%). The hold progress bar and "Removing..." line match. Both frames are captured 500 ms after the press, so the bars read the same. The item and world differences remain. Accepted.

**09-ancient-book-nodes** (1.0%). Both side nodes, the book in the tool slot and the inventory match. Differences are the book's item texture and the world. Accepted.

**10-transmute-tooltip** (0.8%). After the shading fix, the transmute tooltip matches. Accepted for the textures and world.

**11-replicate-tooltip** (0.9%). Same as 10. Accepted.

**12-book-tab-search** (1.0%). The result list (Sharpness only), the search text and the layout match. The caret is the blink difference described under 04. Accepted.

**13-zoomed-panned** (0.9%). The zoom and the panned tree line up exactly. Accepted for the world and textures.

**14-empty-table** (0.9%). The empty table with the alt-free background matches; the canvas values were checked pixel by pixel. Differences are the item textures, the world and a one-level rounding difference in the tile texture grain. Accepted.

## Accepted 1.12.2 deviations

- **World and HUD.** The sky, terrain, shelves and table model, the first-person arm and skin, and the hotbar, hearts and XP bar are vanilla 1.12.2 presentation outside the mod's GUI.
- **Fonts.** All GUI text uses the 1.12.2 font, and the locked-name glyphs use the 1.12.2 alternate font. The glyph shapes differ from 26.1's, but the text, positions and colours match.
- **Item and enchantment textures and models.** Items (sword, lapis, cactus, Ancient Book, the tab icon) use the 1.12.2 item models and textures, as the ticket allows.
- **Enchantment set.** 27 enchantments instead of 40, see 04.
- **Capture timing.** The search caret blink phase, and the stored toast texts, which are cleared before each capture (advancement toasts are HUD, not the GUI).
- **Transmute particles.** Upstream spawns a burst of glow particles with the enchanting table particles. 1.12.2 has no glow particle, so the port spawns only the table particles. The screenshots do not cover it.

## Not in the comparison

The scenarios use the same frame, but the captured frames vary only in the world and the HUD, which the list above covers.

## Running the captures

`scripts/run-headless.sh runGameTests` runs the game on a private headless sway instead of the desktop, so the window keeps the 940x498 frame, is always displayed, and never takes focus, input or a workspace. It still renders on the GPU. It needs `sway` and Xwayland, and also takes `runServerTests`.
