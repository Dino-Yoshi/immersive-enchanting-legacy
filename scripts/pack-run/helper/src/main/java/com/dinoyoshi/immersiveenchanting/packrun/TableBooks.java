package com.dinoyoshi.immersiveenchanting.packrun;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.WorldServer;

/** Rolls the books tables many times under the mode that is set, as the record names the rows. */
final class TableBooks {

  static final String STRONGHOLD = "minecraft:chests/stronghold_library";
  static final int ROLLS = 400;

  private TableBooks() {}

  /** Must run on the server thread, with the mode already set. */
  static List<String> roll(
      WorldServer world, EntityPlayer player, String mode, List<String> tables) {
    List<String> rows = new ArrayList<>();
    for (String table : tables) {
      for (String row : LootRolls.rollTable(world, player, table, ROLLS, null)) {
        String[] fields = row.split("\t");
        if (fields[0].equals("loot")) {
          rows.add(String.join("\t", "tableloot", mode, fields[1], fields[2], fields[3]));
        } else {
          rows.add(String.join("\t", "tablerolls", mode, fields[1], fields[2]));
        }
      }
    }
    return rows;
  }
}
