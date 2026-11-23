package com.dinoyoshi.immersiveenchanting.client;

import com.dinoyoshi.immersiveenchanting.util.IEnchantingTableInventory;
import com.dinoyoshi.immersiveenchanting.util.TableInventoryCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntityEnchantmentTableRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Draws the tool above an enchanting table, growing and fading in with the vanilla book. */
@SideOnly(Side.CLIENT)
final class EnchantingTableItemRenderer extends TileEntityEnchantmentTableRenderer {

  private static final int TOOL_SLOT = 0;

  @Override
  public void render(
      TileEntityEnchantmentTable te,
      double x,
      double y,
      double z,
      float partialTicks,
      int destroyStage,
      float alpha) {
    super.render(te, x, y, z, partialTicks, destroyStage, alpha);

    if (te.bookSpread <= 0.0F && te.bookSpreadPrev <= 0.0F) {
      return;
    }
    IEnchantingTableInventory inventory = TableInventoryCapability.get(te);
    if (inventory == null) {
      return;
    }
    ItemStack tool = inventory.getStack(TOOL_SLOT);
    if (tool.isEmpty()) {
      return;
    }

    float clock = te.tickCount + partialTicks;
    float openness = te.bookSpreadPrev + (te.bookSpread - te.bookSpreadPrev) * partialTicks;
    float bob = MathHelper.sin(clock / 20.0F) * 0.05F + 0.1F;
    float yLift = bob + 0.25F * openness - 0.15F * (1.0F - openness);
    float scale = openness * 0.8F + 0.2F;

    GlStateManager.pushMatrix();
    GlStateManager.translate(x + 0.5, y + 1.1 + yLift, z + 0.5);
    GlStateManager.scale(scale, scale, scale);
    GlStateManager.rotate((float) Math.toDegrees(clock / 50.0F), 0.0F, 1.0F, 0.0F);
    GlStateManager.enableRescaleNormal();
    Minecraft.getMinecraft()
        .getRenderItem()
        .renderItem(tool, ItemCameraTransforms.TransformType.GROUND);
    GlStateManager.disableRescaleNormal();
    GlStateManager.popMatrix();
  }
}
