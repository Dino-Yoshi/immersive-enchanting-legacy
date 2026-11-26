package com.dinoyoshi.immersiveenchanting.networking;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.dinoyoshi.immersiveenchanting.upgrade.TierUpgrade;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpgradeListPacketTest {

  @Test
  void decodedRowsEqualTheRowsSent() {
    List<TierUpgrade> rows =
        Arrays.asList(
            new TierUpgrade("minecraft:sharpness", "somanyenchantments:advancedsharpness", 1),
            new TierUpgrade("minecraft:fire_aspect", "somanyenchantments:supremefireaspect", 2));
    ByteBuf buf = Unpooled.buffer();
    new UpgradeListPacket(rows).toBytes(buf);

    UpgradeListPacket decoded = new UpgradeListPacket();
    decoded.fromBytes(buf);

    assertEquals(rows, decoded.upgrades());
  }

  @Test
  void anEmptyListRoundTrips() {
    ByteBuf buf = Unpooled.buffer();
    new UpgradeListPacket(Arrays.<TierUpgrade>asList()).toBytes(buf);

    UpgradeListPacket decoded = new UpgradeListPacket();
    decoded.fromBytes(buf);

    assertEquals(Arrays.asList(), decoded.upgrades());
  }
}
