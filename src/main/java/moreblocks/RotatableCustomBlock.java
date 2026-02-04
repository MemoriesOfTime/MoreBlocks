package moreblocks;

import cn.nukkit.Player;
import cn.nukkit.block.Block;
import cn.nukkit.block.custom.container.CustomBlockMeta;
import cn.nukkit.block.custom.properties.BlockProperties;
import cn.nukkit.block.custom.properties.BlockProperty;
import cn.nukkit.block.custom.properties.EnumBlockProperty;
import cn.nukkit.item.Item;
import cn.nukkit.math.BlockFace;
import org.jetbrains.annotations.NotNull;

/**
 * 可旋转的自定义方块
 * 在放置时根据玩家朝向自动设置方向属性
 */
public class RotatableCustomBlock extends CustomBlockMeta {

    public RotatableCustomBlock(String blockName, BlockProperties properties) {
        super(blockName, properties);
    }

    public RotatableCustomBlock(String blockName, BlockProperties properties, int meta) {
        super(blockName, properties, meta);
    }

    @Override
    public boolean place(@NotNull Item item, @NotNull Block block, @NotNull Block target, @NotNull BlockFace face, double fx, double fy, double fz, Player player) {
        BlockProperties properties = getBlockProperties();
        int meta = this.getDamage();

        // 处理 cardinal_direction 属性
        if (properties.contains("minecraft:cardinal_direction")) {
            BlockProperty<?> property = properties.getBlockProperty("minecraft:cardinal_direction");
            if (property instanceof EnumBlockProperty<?> enumProperty) {
                String direction = getDirectionFromPlayer(player, face);
                meta = enumProperty.getMetaForPersistenceValue(direction);
            }
        }

        // 处理 vertical_half 属性
        if (properties.contains("minecraft:vertical_half")) {
            BlockProperty<?> property = properties.getBlockProperty("minecraft:vertical_half");
            if (property instanceof EnumBlockProperty<?> enumProperty) {
                String half = (fy > 0 || face == BlockFace.UP) ? "bottom" : "top";
                int halfMeta = enumProperty.getMetaForPersistenceValue(half);
                meta = properties.setValue(meta, "minecraft:vertical_half", half);
            }
        }

        // 更新 damage 值
        this.setDamage(meta);

        // 调用父类的放置方法
        return super.place(item, block, target, face, fx, fy, fz, player);
    }

    /**
     * 根据玩家朝向获取 cardinal_direction
     */
    private String getDirectionFromPlayer(Player player, BlockFace face) {
        if (player == null) {
            return "south";
        }

        // 获取玩家水平朝向
        double yaw = player.getYaw();
        int directionIndex = Math.round((float) yaw / 90f) & 3;

        // 映射到 cardinal_direction
        String[] directions = {"south", "west", "north", "east"};
        return directions[directionIndex];
    }
}
