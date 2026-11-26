package com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.node;

import com.dinoyoshi.immersiveenchanting.ImmersiveEnchanting;
import com.dinoyoshi.immersiveenchanting.api.node.BranchBuilder;
import com.dinoyoshi.immersiveenchanting.api.node.BuildBranchesEvent;
import com.dinoyoshi.immersiveenchanting.api.node.ItemIcon;
import com.dinoyoshi.immersiveenchanting.api.node.NodeIcon;
import com.dinoyoshi.immersiveenchanting.api.node.NodeTemplate;
import com.dinoyoshi.immersiveenchanting.api.node.SpriteIcon;
import com.dinoyoshi.immersiveenchanting.api.node.internal.EnchantmentNodeData;
import com.dinoyoshi.immersiveenchanting.api.node.internal.ModFilterNodeData;
import com.dinoyoshi.immersiveenchanting.api.node.internal.ReplicateNodeData;
import com.dinoyoshi.immersiveenchanting.api.node.internal.TransmuteNodeData;
import com.dinoyoshi.immersiveenchanting.datapack.enchantment_cost.CostRegistry;
import com.dinoyoshi.immersiveenchanting.datapack.mod_icons.ModIcons;
import com.dinoyoshi.immersiveenchanting.gui.canvas.Canvas;
import com.dinoyoshi.immersiveenchanting.gui.tab.enchanting.EnchantingTab;
import com.dinoyoshi.immersiveenchanting.item.ModItems;
import com.dinoyoshi.immersiveenchanting.upgrade.TierUpgrade;
import com.dinoyoshi.immersiveenchanting.upgrade.UpgradeList;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentTextureHelper;
import com.dinoyoshi.immersiveenchanting.util.EnchantmentUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Adds the branches of nodes for the item in the tool slot to each {@link BuildBranchesEvent}. */
public final class BranchFactory {

  private BranchFactory() {}

  /** One branch per enchantment that applies to the stack. */
  @SubscribeEvent
  public static void onBuildBranches(BuildBranchesEvent event) {
    ItemStack stack = event.getStack();
    CostRegistry registry = event.costRegistry();
    Collection<String> available = event.getAvailable();
    Canvas canvas = event.getCanvas();
    List<NodeBranch> branches = event.getBranches();
    if (stack.getItem() == ModItems.ANCIENT_BOOK) {
      buildAncientBookBranches(branches, registry, stack, available, canvas);
    } else if (!stack.isEmpty()) {
      EnchantingTab tab = canvas.screen().enchantingTab();
      List<Enchantment> enchantments = applicableEnchantments(stack);
      if (tab.isDisplay(EnchantingTab.Display.MOD_FILTERS)) {
        buildModFilterBranches(branches, canvas, enchantments, tab.getFilteredModid());
        return;
      }
      String filtered = tab.getFilteredModid();
      for (Enchantment enchantment : enchantments) {
        String id = enchantment.getRegistryName().toString();
        String namespace = enchantment.getRegistryName().getNamespace();
        boolean shown = filtered == null || filtered.equals(namespace);
        boolean direct =
            UpgradeList.client()
                .allowsDirectPurchase(id, EnchantmentUtil.getEnchantmentLevel(stack, enchantment));
        if (shown && direct && (!registry.isRegistered(id) || registry.get(id).enabled())) {
          branches.add(buildEnchantingBranch(canvas, stack, enchantment, registry, available));
        }
      }
    }
  }

  /**
   * One basic node per mod that has an enchantment for the stack, in the order they first appear,
   * then the elite All node. Upstream filters on every applicable enchantment, disabled ones too.
   */
  private static void buildModFilterBranches(
      List<NodeBranch> branches,
      Canvas canvas,
      List<Enchantment> enchantments,
      @Nullable String filtered) {
    Set<String> modids = new LinkedHashSet<>();
    for (Enchantment enchantment : enchantments) {
      modids.add(enchantment.getRegistryName().getNamespace());
    }
    for (String modid : modids) {
      addModFilterBranch(
          branches,
          canvas,
          modid,
          ImmersiveEnchanting.getModName(modid),
          modid.equals(filtered),
          NodeTier.BASIC);
    }
    addModFilterBranch(
        branches,
        canvas,
        ModFilterNodeData.ALL_MODS,
        I18n.format("immersiveenchanting.mod_filter.all"),
        filtered == null,
        NodeTier.ELITE);
  }

  private static void addModFilterBranch(
      List<NodeBranch> branches,
      Canvas canvas,
      String modid,
      String title,
      boolean active,
      NodeTier tier) {
    ItemStack icon = ModIcons.stackFor(modid);
    NodeIcon nodeIcon = icon.isEmpty() ? null : new ItemIcon(icon);
    NodeTemplate node =
        new NodeTemplate(
            title,
            0,
            active ? NodeState.OBTAINED : NodeState.UNOBTAINED,
            tier,
            nodeIcon,
            ModFilterNodeData.create(modid));
    branches.add(BranchBuilder.of(canvas, modFilterBranchId(modid)).node(node).build());
  }

  /** The branch id of a mod filter, such as immersiveenchanting:mod_filter/minecraft. */
  static String modFilterBranchId(String modid) {
    return ModFilterNodeData.TYPE + "/" + modid;
  }

  /** The branches for an Ancient Book: transmute, then replicate. */
  private static void buildAncientBookBranches(
      List<NodeBranch> branches,
      CostRegistry registry,
      ItemStack stack,
      Collection<String> available,
      Canvas canvas) {
    buildTransmuteBranch(branches, registry, stack, available, canvas);
    buildReplicateBranch(branches, registry, canvas);
  }

  private static void buildTransmuteBranch(
      List<NodeBranch> branches,
      CostRegistry registry,
      ItemStack stack,
      Collection<String> available,
      Canvas canvas) {
    boolean registered = registry.isRegistered(CostRegistry.TRANSMUTE);
    boolean enabled = registered && registry.get(CostRegistry.TRANSMUTE).enabled();
    if (!showsTransmuteNode(registered, enabled)) {
      return;
    }
    Enchantment enchantment = EnchantmentUtil.getStoredEnchantment(stack);
    boolean onShelves =
        enchantment != null && available.contains(enchantment.getRegistryName().toString());
    NodeTemplate node =
        new NodeTemplate(
            I18n.format("immersiveenchanting.tooltip.title.transmute"),
            0,
            transmuteState(onShelves, EnchantmentUtil.isReplicated(stack)),
            NodeTier.ADVANCED,
            new SpriteIcon(
                EnchantmentTextureHelper.getTexture(new ResourceLocation(CostRegistry.TRANSMUTE))),
            TransmuteNodeData.create());
    branches.add(BranchBuilder.of(canvas, CostRegistry.TRANSMUTE).node(node).build());
  }

  /**
   * Unobtained when the book's enchantment is on the shelves, otherwise locked. A replicated book
   * alerts whatever the shelves hold.
   */
  static NodeState transmuteState(boolean onShelves, boolean replicated) {
    if (replicated) {
      return NodeState.ALERT;
    }
    return onShelves ? NodeState.UNOBTAINED : NodeState.LOCKED;
  }

  /** The transmute node is hidden only when its registered entry is disabled. */
  static boolean showsTransmuteNode(boolean registered, boolean enabled) {
    return !registered || enabled;
  }

  private static void buildReplicateBranch(
      List<NodeBranch> branches, CostRegistry registry, Canvas canvas) {
    boolean registered = registry.isRegistered(CostRegistry.REPLICATE);
    boolean enabled = registered && registry.get(CostRegistry.REPLICATE).enabled();
    if (!showsReplicateNode(registered, enabled)) {
      return;
    }
    NodeTemplate node =
        new NodeTemplate(
            I18n.format("immersiveenchanting.tooltip.title.replicate"),
            0,
            NodeState.UNOBTAINED,
            NodeTier.ADVANCED,
            new SpriteIcon(
                EnchantmentTextureHelper.getTexture(new ResourceLocation(CostRegistry.REPLICATE))),
            ReplicateNodeData.create());
    branches.add(BranchBuilder.of(canvas, CostRegistry.REPLICATE).node(node).build());
  }

  /** The replicate node is hidden only when its registered entry is disabled. */
  static boolean showsReplicateNode(boolean registered, boolean enabled) {
    return !registered || enabled;
  }

  private static NodeBranch buildEnchantingBranch(
      Canvas canvas,
      ItemStack stack,
      Enchantment enchantment,
      CostRegistry registry,
      Collection<String> available) {
    String id = enchantment.getRegistryName().toString();
    int maxLevel =
        registry.isRegistered(id)
            ? registry.get(id).levelCosts().maxLevel()
            : enchantment.getMaxLevel();
    int equipped = EnchantmentUtil.getEnchantmentLevel(stack, enchantment);
    boolean isAvailable = available.contains(id);

    List<NodeTemplate> nodes = new ArrayList<>();
    for (int level : nodeLevels(equipped, maxLevel)) {
      nodes.add(
          new NodeTemplate(
              enchantment.getTranslatedName(level),
              level - 1,
              nodeState(equipped, level, isAvailable),
              nodeTier(level, maxLevel),
              new SpriteIcon(EnchantmentTextureHelper.getTexture(new ResourceLocation(id))),
              EnchantmentNodeData.create(id, level)));
    }
    Optional<TierUpgrade> upgrade = UpgradeList.client().upgradeFor(id, equipped, maxLevel);
    if (upgrade.isPresent()) {
      addUpgradeNode(nodes, upgrade.get(), registry, available);
    }
    return BranchBuilder.of(canvas, id).nodes(nodes).build();
  }

  /**
   * Appends the upgrade's resulting tier after the source's last node. The node is locked without
   * the tier's book on the shelves, and hidden when its cost entry is disabled.
   */
  private static void addUpgradeNode(
      List<NodeTemplate> nodes,
      TierUpgrade upgrade,
      CostRegistry registry,
      Collection<String> available) {
    String toId = upgrade.toId();
    boolean registered = registry.isRegistered(toId);
    if (registered && !registry.get(toId).enabled()) {
      return;
    }
    Enchantment target = Enchantment.REGISTRY.getObject(new ResourceLocation(toId));
    if (target == null) {
      return;
    }
    int level = upgrade.resultLevel();
    int targetMax = registered ? registry.get(toId).levelCosts().maxLevel() : target.getMaxLevel();
    nodes.add(
        new NodeTemplate(
            target.getTranslatedName(level),
            nodes.size(),
            nodeState(0, level, available.contains(toId)),
            nodeTier(level, targetMax),
            new SpriteIcon(EnchantmentTextureHelper.getTexture(new ResourceLocation(toId))),
            EnchantmentNodeData.create(toId, level)));
  }

  /**
   * Whether the item's tree offers every enchantment: a book, or a Creative Bookshelf, which
   * upstream browses the same way.
   */
  static boolean takesEveryEnchantment(Item item) {
    return item == Items.BOOK
        || item == Items.ENCHANTED_BOOK
        || item == ModItems.CREATIVE_BOOKSHELF;
  }

  /** Every enchantment that applies to the stack and does not clash with its others. */
  private static List<Enchantment> applicableEnchantments(ItemStack stack) {
    List<Enchantment> result = new ArrayList<>();
    if (takesEveryEnchantment(stack.getItem())) {
      for (Enchantment enchantment : inRegistryOrder()) {
        result.add(enchantment);
      }
      return result;
    }
    List<Enchantment> others = new ArrayList<>(EnchantmentHelper.getEnchantments(stack).keySet());
    for (Enchantment enchantment : inRegistryOrder()) {
      if (!enchantment.canApply(stack)) {
        continue;
      }
      boolean clashes = false;
      for (Enchantment other : others) {
        if (other != enchantment && !enchantment.isCompatibleWith(other)) {
          clashes = true;
        }
      }
      if (!clashes) {
        result.add(enchantment);
      }
    }
    return result;
  }

  /**
   * Every enchantment sorted by registry name. Upstream lists enchantments in its data-driven
   * registry's order, which is by name, so the branches take the same angles.
   */
  private static List<Enchantment> inRegistryOrder() {
    List<Enchantment> enchantments = new ArrayList<>();
    for (Enchantment enchantment : Enchantment.REGISTRY) {
      enchantments.add(enchantment);
    }
    enchantments.sort(Comparator.comparing(e -> e.getRegistryName().toString()));
    return enchantments;
  }

  /** The levels a branch shows: from 1 up to one above the equipped level, capped at max. */
  static List<Integer> nodeLevels(int equippedLevel, int maxLevel) {
    List<Integer> levels = new ArrayList<>();
    for (int level = 1; level <= maxLevel; level++) {
      levels.add(level);
      if (equippedLevel < level) {
        break;
      }
    }
    return levels;
  }

  static NodeState nodeState(int equippedLevel, int level, boolean available) {
    if (!available) {
      return NodeState.LOCKED;
    }
    return equippedLevel >= level ? NodeState.OBTAINED : NodeState.UNOBTAINED;
  }

  static NodeTier nodeTier(int level, int maxLevel) {
    return level == maxLevel ? NodeTier.ELITE : NodeTier.BASIC;
  }

  /** Evenly spaced angles, in radians, that spread {@code count} branches around a circle. */
  static List<Float> branchAngles(int count) {
    List<Float> angles = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      angles.add((float) (i * 2 * Math.PI / count));
    }
    return angles;
  }
}
