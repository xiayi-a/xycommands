package fun.srecall.xycommandsmod.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.Optional;

public interface IPlayerData extends INBTSerializable<CompoundTag> {

    // 家数据
    void setHome(BlockPos pos, ResourceKey<Level> dimension);
    Optional<BlockPos> getHomePos();
    Optional<ResourceKey<Level>> getHomeDimension();
    void clearHome();

    // 返回点数据
    void setBack(BlockPos pos, ResourceKey<Level> dimension);
    Optional<BlockPos> getBackPos();
    Optional<ResourceKey<Level>> getBackDimension();
    void clearBack();

    // 命令冷却数据
    /**
     * 获取指定命令的最后使用时间戳
     * @param command 命令名 (例如 "home", "back")
     * @return 命令最后使用的时间戳 (System.currentTimeMillis())
     */
    long getCommandCooldown(String command);

    /**
     * 设置指定命令的最后使用时间戳
     * @param command 命令名
     * @param timestamp 当前时间戳 (System.currentTimeMillis())
     */
    void setCommandCooldown(String command, long timestamp);

    // PvP状态数据
    /**
     * 检查玩家的PVP是否开启
     * @return 如果PVP开启则返回 true, 否则返回 false
     */
    boolean isPvpEnabled();

    /**
     * 设置玩家的PVP状态
     * @param enabled true 为开启PVP, false 为关闭
     */
    void setPvpEnabled(boolean enabled);
}
