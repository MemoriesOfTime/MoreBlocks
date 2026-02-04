package moreblocks;

import cn.nukkit.plugin.PluginBase;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 方块和配方数据加载类
 * 从 moreblocks/data.json 加载配置
 */
public final class MoreBlocksData {

    private static final Gson GSON = new Gson();

    public String namespace;
    public List<BlockDef> blocks;
    public List<RecipeDef> recipes;

    /**
     * 从插件资源加载数据
     */
    public static MoreBlocksData load(PluginBase plugin) {
        try (InputStream stream = plugin.getResource("moreblocks/data.json")) {
            if (stream == null) {
                throw new IllegalStateException("Missing resource: moreblocks/data.json");
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return GSON.fromJson(reader, MoreBlocksData.class);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load moreblocks/data.json", e);
        }
    }

    /**
     * 方块定义
     */
    public static final class BlockDef {
        public String id;
        public String group;
        public String category;
        public String geometry;
        public String texture;
        @SerializedName("render_method")
        public String renderMethod;
        @SerializedName("ambient_occlusion")
        public boolean ambientOcclusion = true;
        @SerializedName("face_dimming")
        public boolean faceDimming = true;
        @SerializedName("has_cardinal")
        public boolean hasCardinal;
        @SerializedName("has_vertical_half")
        public boolean hasVerticalHalf;
        public CollisionDef collision;
        @SerializedName("mining_seconds")
        public double miningSeconds = 1.0;
        @SerializedName("explosion_resistance")
        public double explosionResistance = 6.0;
        public List<String> tags;
        public List<TransformDef> transformations;

        public boolean hasTransformations() {
            return transformations != null && !transformations.isEmpty();
        }
    }

    /**
     * 碰撞箱定义
     */
    public static final class CollisionDef {
        public double[] origin;
        public double[] size;
    }

    /**
     * 方向变换定义
     */
    public static final class TransformDef {
        public String cardinal;
        @SerializedName("vertical_half")
        public String verticalHalf;
        public double[] rotation;
    }

    /**
     * 配方定义
     */
    public static final class RecipeDef {
        public String id;
        public String type;
        public List<RecipeIngredient> ingredients;
        public RecipeResult result;
    }

    /**
     * 配方材料
     */
    public static final class RecipeIngredient {
        public int count = 1;
        public String item;
        public Integer data;
    }

    /**
     * 配方结果
     */
    public static final class RecipeResult {
        public int count = 1;
        public String item;
        public Integer data;
    }
}
