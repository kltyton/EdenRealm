package com.kltyton.eden_realm.registry.content.block;

import com.kltyton.eden_realm.common.block.plant.ERShapedBushBlock;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class ERSucculentBlocks {
    private static final ERBlockCatalog CATALOG = new ERBlockCatalog();

    public static final DeferredBlock<ERShapedBushBlock> RED_EDGE_SUCCULENT = succulent(
            "red_edge_succulent", "Red-Edge Succulent", "红边多肉", 26, 13);
    public static final DeferredBlock<ERShapedBushBlock> GOLDEN_GREEN_SUCCULENT = succulent(
            "golden_green_succulent", "Golden-Green Succulent", "金绿多肉", 25, 13);
    public static final DeferredBlock<ERShapedBushBlock> PURPLE_TOP_SUCCULENT = succulent(
            "purple_top_succulent", "Purple-Top Succulent", "紫顶多肉", 26, 13);
    public static final DeferredBlock<ERShapedBushBlock> GREEN_BLOTCHED_SUCCULENT = succulent(
            "green_blotched_succulent", "Green-Blotched Succulent", "抹绿多肉", 25, 13);
    public static final DeferredBlock<ERShapedBushBlock> PURPLE_GREEN_SUCCULENT = succulent(
            "purple_green_succulent", "Purple-Green Succulent", "紫青多肉", 28, 14);
    public static final DeferredBlock<ERShapedBushBlock> FROST_WHITE_SUCCULENT = succulent(
            "frost_white_succulent", "Frost-White Succulent", "霜白多肉", 26, 13);
    public static final DeferredBlock<ERShapedBushBlock> GRAY_LEAF_SUCCULENT = succulent(
            "gray_leaf_succulent", "Gray-Leaf Succulent", "灰叶多肉", 25, 13);
    public static final DeferredBlock<ERShapedBushBlock> BLUE_TIP_SUCCULENT = succulent(
            "blue_tip_succulent", "Blue-Tip Succulent", "蓝尖多肉", 26, 13);

    private ERSucculentBlocks() { }

    public static void register(IEventBus bus) {
        CATALOG.register(bus);
    }

    public static List<ERBlockEntry> entries() {
        return CATALOG.entries();
    }

    private static DeferredBlock<ERShapedBushBlock> succulent(
            String id, String english, String chinese, double width, double height) {
        return CATALOG.register(id, english, chinese,
                properties -> new ERShapedBushBlock(width, height, properties),
                () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DEAD_BUSH).noCollision().noOcclusion()
                        .offsetType(BlockBehaviour.OffsetType.NONE));
    }
}
