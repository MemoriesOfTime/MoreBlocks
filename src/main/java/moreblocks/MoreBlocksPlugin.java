package moreblocks;

import cn.nukkit.Server;
import cn.nukkit.block.Block;
import cn.nukkit.block.custom.CustomBlockDefinition;
import cn.nukkit.block.custom.CustomBlockManager;
import cn.nukkit.block.custom.container.BlockContainerFactory;
import cn.nukkit.block.custom.container.CustomBlock;
import cn.nukkit.block.custom.container.data.*;
import cn.nukkit.block.custom.properties.*;
import cn.nukkit.inventory.CraftingManager;
import cn.nukkit.inventory.Recipe;
import cn.nukkit.inventory.ShapelessRecipe;
import cn.nukkit.inventory.StonecutterRecipe;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemBlock;
import cn.nukkit.math.Vector3f;
import cn.nukkit.network.protocol.types.inventory.creative.CreativeItemCategory;
import cn.nukkit.plugin.PluginBase;

import java.util.*;

/**
 * MoreBlocks 插件主类
 * 使用数据驱动方式注册 714 个自定义方块
 */
public class MoreBlocksPlugin extends PluginBase {

    // 预定义属性（共享使用，避免重复创建）
    private static final EnumBlockProperty<String> CARDINAL_DIRECTION = new EnumBlockProperty<>(
            "minecraft:cardinal_direction",
            true,
            new String[]{"south", "west", "north", "east"},
            2,
            "minecraft:cardinal_direction",
            false  // ordinal = false，确保 persistenceNames 不为 null
            );
    private static final EnumBlockProperty<String> VERTICAL_HALF = new EnumBlockProperty<>(
            "minecraft:vertical_half",
            true,
            new String[]{"bottom", "top"},
            1,
            "minecraft:vertical_half",
            false  // ordinal = false，确保 persistenceNames 不为 null
    );

    private MoreBlocksData data;

    @Override
    public void onLoad() {
        getLogger().info("MoreBlocks is loading...");

        // 加载数据
        data = MoreBlocksData.load(this);
        getLogger().info("Loaded " + data.blocks.size() + " block definitions and "
            + (data.recipes != null ? data.recipes.size() : 0) + " recipes.");

        getLogger().info("MoreBlocks loaded!");
    }

    @Override
    public void onEnable() {
        getLogger().info("MoreBlocks is enabling...");

        // 注册方块（CustomBlockManager 会自动注册创造物品）
        registerBlocks();

        // 注册配方
        if (data.recipes != null && !data.recipes.isEmpty()) {
            registerRecipes();
        }

        getLogger().info("MoreBlocks enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("MoreBlocks disabled!");
    }

    /**
     * 注册所有方块（数据驱动方式）
     */
    private void registerBlocks() {
        CustomBlockManager manager = CustomBlockManager.get();
        int successCount = 0;
        int failCount = 0;

        // 注册所有方块
        for (int i = 0; i < data.blocks.size(); i++) {
            MoreBlocksData.BlockDef def = data.blocks.get(i);
            if (def == null || def.id == null || def.id.isBlank()) {
                failCount++;
                continue;
            }
            if (def.geometry == null || def.geometry.isBlank()) {
                failCount++;
                continue;
            }
            if (def.texture == null || def.texture.isBlank()) {
                failCount++;
                continue;
            }

            try {
                // 构建方块属性
                BlockProperties props = buildProperties(def);

                // 构建方块定义
                CustomBlockDefinition definition = buildDefinition(def, props);

                // 创建方块工厂
                BlockContainerFactory factory;
                if (props.getPropertyTypeSet().isEmpty()) {
                    // 无属性方块，使用简单工厂
                    factory = meta -> new CustomBlock(def.id);
                } else {
                    // 有属性方块，使用 RotatableCustomBlock 支持旋转
                    factory = meta -> new RotatableCustomBlock(def.id, props, meta);
                }

                // 注册方块
                manager.registerCustomBlock(
                    def.id,
                    props,
                    definition,
                    factory
                );

                successCount++;
            } catch (Exception e) {
                failCount++;
                getLogger().error("Failed to register block: " + def.id, e);
            }
        }

        getLogger().info("Block registration complete: " + successCount + " succeeded, " + failCount + " failed.");
    }

    /**
     * 构建方块属性
     */
    private BlockProperties buildProperties(MoreBlocksData.BlockDef def) {
        List<BlockProperty<?>> props = new ArrayList<>();
        if (def.hasCardinal) {
            props.add(CARDINAL_DIRECTION);
        }
        if (def.hasVerticalHalf) {
            props.add(VERTICAL_HALF);
        }
        if (props.isEmpty()) {
            // 无属性方块，传入空数组
            return new BlockProperties();
        }
        return new BlockProperties(props.toArray(new BlockProperty[0]));
    }

    /**
     * 构建方块定义
     */
    private CustomBlockDefinition buildDefinition(MoreBlocksData.BlockDef def, BlockProperties properties) {
        // 创建临时实例用于构建定义
        var sample = BlockContainerFactory.createMeta(def.id, 0, properties);

        var builder = CustomBlockDefinition.builder(sample)
                .texture(def.texture)
                .geometry(def.geometry)
                .breakTime(def.miningSeconds)
                .creativeCategory(CreativeItemCategory.CONSTRUCTION)
                .registerCreativeItem(true);

        // 设置材质渲染方式
        Materials.RenderMethod renderMethod = parseRenderMethod(def.renderMethod);
        builder.materials(Materials.builder()
            .any(renderMethod, def.ambientOcclusion, def.faceDimming, def.texture));

        // 设置碰撞箱
        if (def.collision != null && def.collision.origin != null && def.collision.size != null) {
            double[] o = def.collision.origin;
            double[] s = def.collision.size;
            builder.collisionBox(
                new Vector3f((float) o[0], (float) o[1], (float) o[2]),
                new Vector3f((float) s[0], (float) s[1], (float) s[2])
            );
        }

        // 设置创造模式分组（检查是否为空白）
        if (def.group != null && !def.group.isBlank()) {
            builder.creativeGroup(def.group);
        }

        // 设置方块标签（过滤 null 值）
        if (def.tags != null && !def.tags.isEmpty()) {
            List<String> validTags = new ArrayList<>();
            for (String tag : def.tags) {
                if (tag != null && !tag.isBlank()) {
                    validTags.add(tag);
                }
            }
            if (!validTags.isEmpty()) {
                builder.blockTags(validTags.toArray(new String[0]));
            }
        }

        // 使用 Permutation 实现方向旋转
        if (def.hasTransformations() && def.transformations != null) {
            Permutation[] permutations = buildPermutations(def);
            if (permutations != null && permutations.length > 0) {
                builder.permutations(permutations);
            }
        }

        return builder.build();
    }

    /**
     * 构建方向变换的 Permutations（核心：实现方向旋转）
     */
    private Permutation[] buildPermutations(MoreBlocksData.BlockDef def) {
        if (def.transformations == null) {
            return new Permutation[0];
        }

        List<Permutation> permutations = new ArrayList<>();

        for (MoreBlocksData.TransformDef t : def.transformations) {
            // 跳过 null 元素
            if (t == null) {
                continue;
            }

            // 构建 Molang 条件
            String condition = buildCondition(t, def);

            // 构建旋转组件
            double[] rot = t.rotation;
            if (rot == null || rot.length < 3) {
                continue;
            }
            Component component = Component.builder()
                .rotation(new Vector3f((float) rot[0], (float) rot[1], (float) rot[2]))
                .build();

            permutations.add(new Permutation(component, condition));
        }

        return permutations.toArray(new Permutation[0]);
    }

    /**
     * 构建 Molang 条件表达式
     * 例如: "q.block_state('minecraft:cardinal_direction') == 'north'"
     * 注意: palette 的 molangVersion=9 语义下 block_property 已改名 block_state（1.20.10 起生效）
     */
    private String buildCondition(MoreBlocksData.TransformDef t, MoreBlocksData.BlockDef def) {
        List<String> conditions = new ArrayList<>();

        if (def.hasCardinal && t.cardinal != null && !t.cardinal.isBlank()) {
            conditions.add("q.block_state('minecraft:cardinal_direction') == '" + t.cardinal + "'");
        }
        if (def.hasVerticalHalf && t.verticalHalf != null && !t.verticalHalf.isBlank()) {
            conditions.add("q.block_state('minecraft:vertical_half') == '" + t.verticalHalf + "'");
        }

        if (conditions.isEmpty()) {
            return "1";  // 始终为真
        }
        return String.join(" && ", conditions);
    }

    /**
     * 解析渲染方法
     */
    private Materials.RenderMethod parseRenderMethod(String method) {
        if (method == null) return Materials.RenderMethod.OPAQUE;
        return switch (method.toLowerCase()) {
            case "alpha_test", "alpha_test_single_sided" -> Materials.RenderMethod.ALPHA_TEST;
            case "blend" -> Materials.RenderMethod.BLEND;
            case "double_sided" -> Materials.RenderMethod.DOUBLE_SIDED;
            default -> Materials.RenderMethod.OPAQUE;
        };
    }

    /**
     * 注册配方
     *
     * 单材料 → 多输出的配方必须走切石机：基岩版工作台对材料完全相同的一组无序配方
     * 只能靠输出 tab 区分，首次合成消耗材料后客户端会重置选中 tab，再次点击就会
     * 合成出"随机"的另一个方块。切石机 UI 始终保持玩家选中的输出，连点结果确定。
     */
    private void registerRecipes() {
        CraftingManager craftingManager = Server.getInstance().getCraftingManager();
        int stonecutterCount = 0;
        int craftingCount = 0;

        for (MoreBlocksData.RecipeDef def : data.recipes) {
            if (def == null || def.result == null || def.result.item == null || def.ingredients == null) {
                continue;
            }

            try {
                // 获取输出物品
                Item output = getItem(def.result.item, def.result.data, def.result.count);
                if (output == null || output.isNull()) {
                    getLogger().warning("Invalid recipe output: " + def.result.item);
                    continue;
                }

                // 获取输入材料（保留数量，不展开）
                List<Item> ingredients = new ArrayList<>();
                boolean valid = true;
                for (MoreBlocksData.RecipeIngredient ing : def.ingredients) {
                    Item ingredient = getItem(ing.item, ing.data, ing.count);
                    if (ingredient == null || ingredient.isNull()) {
                        getLogger().warning("Invalid recipe ingredient: " + ing.item);
                        valid = false;
                        break;
                    }
                    ingredients.add(ingredient);
                }

                if (!valid) continue;

                Recipe recipe;
                if ("stonecutter".equals(def.type) && ingredients.size() == 1) {
                    recipe = new StonecutterRecipe(
                        def.id,
                        1,  // priority
                        output,
                        ingredients.get(0)
                    );
                    stonecutterCount++;
                } else {
                    // 工作台无序配方：ShapelessRecipe 要求每个材料的每一份作为独立条目
                    List<Item> expanded = new ArrayList<>();
                    for (Item ingredient : ingredients) {
                        for (int i = 0; i < ingredient.getCount(); i++) {
                            Item each = ingredient.clone();
                            each.setCount(1);
                            expanded.add(each);
                        }
                    }
                    recipe = new ShapelessRecipe(
                        def.id,
                        1,  // priority
                        output,
                        expanded
                    );
                    craftingCount++;
                }
                craftingManager.registerRecipe(recipe);

            } catch (Exception e) {
                getLogger().error("Failed to register recipe: " + def.id, e);
            }
        }

        getLogger().info("Recipe registration complete: " + stonecutterCount
            + " stonecutter, " + craftingCount + " crafting.");
    }

    /**
     * 获取物品
     */
    private Item getItem(String identifier, Integer data, int count) {
        if (identifier == null) return null;

        try {
            // 使用 fromString 通过标识符获取物品
            String itemStr = identifier;
            if (data != null) {
                itemStr = identifier + ":" + data;
            }
            Item item = Item.fromString(itemStr);
            if (item == null || item.isNull()) {
                // 标识符中间带点号（如 planks.oak_arch）不匹配 fromString 的解析正则，
                // 改为直接查自定义方块注册表取物品
                item = getCustomBlockItem(identifier);
            }
            if (item != null && !item.isNull()) {
                item.setCount(Math.max(1, count));
                return item;
            }
        } catch (Exception e) {
            getLogger().warning("Failed to get item: " + identifier + " - " + e.getMessage());
        }

        return null;
    }

    /**
     * 通过方块注册表获取自定义方块的物品形式
     */
    private Item getCustomBlockItem(String identifier) {
        try {
            CustomBlockManager manager = CustomBlockManager.get();
            int blockId = manager.getBlockId(identifier);
            if (blockId == -1) {
                return null;
            }
            Block block = manager.getBlock(blockId, 0);
            if (block == null || block.getId() != blockId) {
                return null;
            }
            return new ItemBlock(block, 0, 1);
        } catch (Exception e) {
            return null;
        }
    }
}
