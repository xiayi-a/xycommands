package fun.srecall.xycommandsmod.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class PlayerData implements IPlayerData {

    // NBT存储键名
    private static final String NBT_HOME_POS = "HomePos";
    private static final String NBT_HOME_DIM = "HomeDim";
    private static final String NBT_BACK_POS = "BackPos";
    private static final String NBT_BACK_DIM = "BackDim";
    private static final String NBT_COOLDOWNS = "CommandCooldowns";
    private static final String NBT_PVP_STATUS = "PvpStatus";

    private BlockPos homePos;
    private ResourceKey<Level> homeDimension;

    private BlockPos backPos;
    private ResourceKey<Level> backDimension;

    private final Map<String, Long> commandCooldowns = new HashMap<>();
    private boolean pvpEnabled = true; // 默认为开启

    @Override
    public void setHome(BlockPos pos, ResourceKey<Level> dimension) {
        this.homePos = pos;
        this.homeDimension = dimension;
    }

    @Override
    public Optional<BlockPos> getHomePos() {
        return Optional.ofNullable(this.homePos);
    }

    @Override
    public Optional<ResourceKey<Level>> getHomeDimension() {
        return Optional.ofNullable(this.homeDimension);
    }

    @Override
    public void clearHome() {
        this.homePos = null;
        this.homeDimension = null;
    }

    @Override
    public void setBack(BlockPos pos, ResourceKey<Level> dimension) {
        this.backPos = pos;
        this.backDimension = dimension;
    }

    @Override
    public Optional<BlockPos> getBackPos() {
        return Optional.ofNullable(this.backPos);
    }

    @Override
    public Optional<ResourceKey<Level>> getBackDimension() {
        return Optional.ofNullable(this.backDimension);
    }

    @Override
    public void clearBack() {
        this.backPos = null;
        this.backDimension = null;
    }

    @Override
    public long getCommandCooldown(String command) {
        return this.commandCooldowns.getOrDefault(command, 0L);
    }

    @Override
    public void setCommandCooldown(String command, long timestamp) {
        this.commandCooldowns.put(command, timestamp);
    }

    @Override
    public boolean isPvpEnabled() {
        return this.pvpEnabled;
    }

    @Override
    public void setPvpEnabled(boolean enabled) {
        this.pvpEnabled = enabled;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag nbt = new CompoundTag();
        if (this.homePos != null && this.homeDimension != null) {
            nbt.put(NBT_HOME_POS, NbtUtils.writeBlockPos(this.homePos));
            nbt.putString(NBT_HOME_DIM, this.homeDimension.location().toString());
        }
        if (this.backPos != null && this.backDimension != null) {
            nbt.put(NBT_BACK_POS, NbtUtils.writeBlockPos(this.backPos));
            nbt.putString(NBT_BACK_DIM, this.backDimension.location().toString());
        }

        CompoundTag cooldownsTag = new CompoundTag();
        for (Map.Entry<String, Long> entry : this.commandCooldowns.entrySet()) {
            cooldownsTag.putLong(entry.getKey(), entry.getValue());
        }
        nbt.put(NBT_COOLDOWNS, cooldownsTag);

        nbt.putBoolean(NBT_PVP_STATUS, this.pvpEnabled);

        return nbt;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        if (nbt.contains(NBT_HOME_POS) && nbt.contains(NBT_HOME_DIM)) {
            this.homePos = NbtUtils.readBlockPos(nbt.getCompound(NBT_HOME_POS));
            this.homeDimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(nbt.getString(NBT_HOME_DIM)));
        }
        if (nbt.contains(NBT_BACK_POS) && nbt.contains(NBT_BACK_DIM)) {
            this.backPos = NbtUtils.readBlockPos(nbt.getCompound(NBT_BACK_POS));
            this.backDimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(nbt.getString(NBT_BACK_DIM)));
        }

        if (nbt.contains(NBT_COOLDOWNS)) {
            CompoundTag cooldownsTag = nbt.getCompound(NBT_COOLDOWNS);
            this.commandCooldowns.clear();
            for (String key : cooldownsTag.getAllKeys()) {
                this.commandCooldowns.put(key, cooldownsTag.getLong(key));
            }
        }

        // 如果NBT中没有PVP标签，则默认为true（开启），保证兼容性
        if (nbt.contains(NBT_PVP_STATUS)) {
            this.pvpEnabled = nbt.getBoolean(NBT_PVP_STATUS);
        } else {
            this.pvpEnabled = true;
        }
    }
}
