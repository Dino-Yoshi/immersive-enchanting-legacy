package com.dinoyoshi.immersiveenchanting.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class LibraryRecordsTest {

  @Test
  void savedRecordsReadBackInOrderWithTheirState() {
    LibraryRecords records = new LibraryRecords("test");
    records.add(new LibraryRecord(LibraryType.JUNGLE, new BlockPos(-40, 0, 96), Rotation.NONE));
    records.add(new LibraryRecord(LibraryType.END, new BlockPos(7, 0, -3), Rotation.CLOCKWISE_90));
    LibraryRecord jungle = records.all().get(0);
    records.markBuilt(jungle, new BlockPos(-40, 64, 96));

    NBTTagCompound saved = new NBTTagCompound();
    records.writeToNBT(saved);
    LibraryRecords loaded = new LibraryRecords("test");
    loaded.readFromNBT(saved);

    List<LibraryRecord> all = loaded.all();
    assertEquals(2, all.size());
    assertEquals(LibraryType.JUNGLE, all.get(0).type());
    assertEquals(new BlockPos(-40, 64, 96), all.get(0).origin());
    assertEquals(Rotation.NONE, all.get(0).rotation());
    assertEquals(LibraryRecord.State.BUILT, all.get(0).state());
    assertEquals(LibraryType.END, all.get(1).type());
    assertEquals(new BlockPos(7, 0, -3), all.get(1).origin());
    assertEquals(Rotation.CLOCKWISE_90, all.get(1).rotation());
    assertEquals(LibraryRecord.State.PENDING, all.get(1).state());
  }

  @Test
  void markingAPendingRecordBuiltKeepsItsPlaceInTheList() {
    LibraryRecords records = new LibraryRecords("test");
    records.add(new LibraryRecord(LibraryType.DESERT, new BlockPos(0, 0, 0), Rotation.NONE));
    records.add(new LibraryRecord(LibraryType.DESERT, new BlockPos(100, 0, 0), Rotation.NONE));
    LibraryRecord second = records.all().get(1);

    records.markBuilt(second, new BlockPos(100, 70, 0));

    assertEquals(2, records.all().size());
    assertEquals(LibraryRecord.State.PENDING, records.all().get(0).state());
    assertEquals(LibraryRecord.State.BUILT, records.all().get(1).state());
    assertEquals(new BlockPos(100, 70, 0), records.all().get(1).origin());
  }
}
