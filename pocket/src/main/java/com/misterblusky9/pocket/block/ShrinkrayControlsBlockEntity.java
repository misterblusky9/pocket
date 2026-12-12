package com.misterblusky9.pocket.block;

import com.misterblusky9.pocket.compat.simulated.JointGroups;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pocket.item.CreativeShrinkRayItem;
import com.misterblusky9.pocket.scale.ScaleDetents;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.contraptions.actors.contraptionControls.ContraptionControlsBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

public final class ShrinkrayControlsBlockEntity extends SmartBlockEntity {
    public static final Slot SLOT = new Slot();
    public static final double LINK_RANGE = 32.0D;
    public static final int MAX_LINKS = 64;
    private static final String LINK_HOSTS = "LinkSubLevels";
    private static final String LINK_HOST = "SubLevel";

    private double selected = ScaleBounds.FULL;
    private double confirmed = ScaleBounds.FULL;
    private CreativeShrinkRayItem.TargetingMode targeting = CreativeShrinkRayItem.TargetingMode.BOTH;
    private final List<BlockPos> links = new ArrayList<>();
    private boolean registered;
    public final LerpedFloat button = LerpedFloat.linear()
            .startWithValue(0)
            .chase(0, 0.125f, LerpedFloat.Chaser.EXP);

    public ShrinkrayControlsBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ShrinkrayControlsBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.SHRINKRAY_CONTROLS.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public static ScaleBounds range() {
        return DeviceRanges.of(DeviceRanges.Device.BLOCK_SHRINKRAYS);
    }

    public static double[] sizes() {
        return ScaleDetents.of(range());
    }

    public int selectedIndex() {
        return ScaleDetents.nearest(sizes(), selected());
    }

    public double selected() {
        return range().clamp(this.selected);
    }

    public double confirmed() {
        return this.confirmed;
    }

    public boolean scroll(int steps) {
        double[] sizes = sizes();
        if (sizes.length == 0 || steps == 0) return false;
        double from = selected();
        double next = from;
        for (int i = 0; i < Math.abs(steps); i++) {
            double step = next;
            if (steps > 0) {
                for (double size : sizes) {
                    if (size > next && !ScaleBounds.same(size, next)) { step = size; break; }
                }
            } else {
                for (int j = sizes.length - 1; j >= 0; j--) {
                    if (sizes[j] < next && !ScaleBounds.same(sizes[j], next)) { step = sizes[j]; break; }
                }
            }
            next = step;
        }
        return select(next);
    }

    public boolean select(double scale) {
        if (isOn() || !ScaleBounds.isValid(scale)) return false;
        double clamped = range().clamp(scale);
        if (ScaleBounds.same(clamped, selected())) return false;
        this.selected = clamped;
        if (this.level != null && !this.level.isClientSide()) {
            setChanged();
            sendData();
        }
        return true;
    }

    public CreativeShrinkRayItem.TargetingMode targeting() {
        return this.targeting;
    }

    public boolean setTargeting(CreativeShrinkRayItem.TargetingMode mode) {
        if (isOn() || mode == null || mode == this.targeting) return false;
        this.targeting = mode;
        if (this.level != null && !this.level.isClientSide()) {
            setChanged();
            sendData();
        }
        return true;
    }

    public boolean usesTargeting() {
        if (this.level == null) return false;
        for (BlockPos pos : this.links) {
            if (this.level.getBlockState(pos).getBlock() instanceof SubspaceCompressorCoreBlock) return true;
        }
        return false;
    }

    public List<BlockPos> links() {
        return Collections.unmodifiableList(this.links);
    }

    public boolean linked() {
        if (!this.links.isEmpty()) return true;
        return this.level != null && Sable.HELPER.getContaining(this.level, this.worldPosition) != null;
    }

    public boolean isOn() {
        BlockState state = getBlockState();
        return state.hasProperty(ShrinkrayControlsBlock.POWERED) && state.getValue(ShrinkrayControlsBlock.POWERED);
    }

    public void toggle() {
        if (this.level == null || this.level.isClientSide()) return;
        boolean on = !isOn();
        ShrinkrayControlsNetwork.Members network = ShrinkrayControlsNetwork.fromControls(this.level, this.worldPosition);
        for (BlockPos pos : network.targets()) {
            ShrinkrayControlsBlockEntity source = on ? controlsFor(network, pos) : null;
            commandTarget(this.level, pos, source == null ? Double.NaN : source.selected(),
                    source == null ? CreativeShrinkRayItem.TargetingMode.BOTH : source.targeting);
        }
        for (BlockPos pos : network.controls()) {
            if (this.level.isLoaded(pos)
                    && this.level.getBlockEntity(pos) instanceof ShrinkrayControlsBlockEntity controls) {
                controls.switchTo(on);
            }
        }
    }

    private ShrinkrayControlsBlockEntity controlsFor(ShrinkrayControlsNetwork.Members network, BlockPos core) {
        for (BlockPos pos : network.controls()) {
            if (this.level.isLoaded(pos)
                    && this.level.getBlockEntity(pos) instanceof ShrinkrayControlsBlockEntity controls
                    && controls.links.contains(core)) return controls;
        }
        return this;
    }

    private void switchTo(boolean on) {
        showOn(on);
        SubLevel host = this.links.isEmpty() ? Sable.HELPER.getContaining(this.level, this.worldPosition) : null;
        if (host instanceof ServerSubLevel subLevel && !subLevel.isRemoved()) {
            commandCompressors(subLevel, on ? selected() : Double.NaN, this.targeting);
            return;
        }
        if (!on) return;
        this.confirmed = selected();
        setChanged();
        sendData();
    }

    private void showOn(boolean on) {
        if (this.level == null || on == isOn()) return;
        BlockState state = getBlockState();
        this.level.setBlock(this.worldPosition, state.setValue(ShrinkrayControlsBlock.POWERED, on), Block.UPDATE_ALL);
        ShrinkrayControlsBlock.updateNeighbours(this.level, this.worldPosition, state.getBlock());
        AllSoundEvents.CONTROLLER_CLICK.play(this.level, null, this.worldPosition, 1, on ? 1.5f : 0.8f);
    }

    public void setLinks(List<BlockPos> targets) {
        unregister();
        this.links.clear();
        for (BlockPos target : targets) {
            if (this.links.size() >= MAX_LINKS) break;
            if (!this.links.contains(target) && linkable(this.level, this.worldPosition, target)) {
                this.links.add(target.immutable());
            }
        }
        register();
        setChanged();
        sendData();
        reconcile();
    }

    void remapLinks(UnaryOperator<BlockPos> map) {
        List<BlockPos> next = new ArrayList<>(this.links.size());
        for (BlockPos pos : this.links) {
            BlockPos moved = map.apply(pos).immutable();
            if (!next.contains(moved)) next.add(moved);
        }
        if (next.equals(this.links)) return;
        boolean wasRegistered = this.registered;
        unregister();
        this.links.clear();
        this.links.addAll(next);
        if (wasRegistered) register();
        setChanged();
        sendData();
    }

    public static boolean linkable(Level level, BlockPos controls, BlockPos target) {
        if (level == null || !level.isLoaded(target) || !isTarget(level.getBlockState(target))) return false;
        return Sable.HELPER.distanceSquaredWithSubLevels(level,
                Vec3.atCenterOf(controls), Vec3.atCenterOf(target)) <= LINK_RANGE * LINK_RANGE;
    }

    private void reconcile() {
        if (this.level == null || this.level.isClientSide() || this.links.isEmpty()) return;
        boolean known = false;
        boolean commanded = false;
        for (BlockPos pos : this.links) {
            Boolean state = targetCommanded(this.level, pos);
            if (state == null) continue;
            known = true;
            if (state) {
                commanded = true;
                break;
            }
        }
        if (known) showOn(commanded);
    }

    public static boolean isTarget(BlockState state) {
        return state.getBlock() instanceof SubspaceCompressorCoreBlock
                || state.getBlock() instanceof PortableSubspaceCompressorBlock;
    }

    private static void commandTarget(Level level, BlockPos pos, double scale, CreativeShrinkRayItem.TargetingMode targeting) {
        if (!level.isLoaded(pos)) return;
        BlockEntity target = level.getBlockEntity(pos);
        if (target instanceof SubspaceCompressorCoreBlockEntity core) {
            if (Double.isNaN(scale)) core.release();
            else core.command(scale, targeting);
        } else if (target instanceof PortableSubspaceCompressorBlockEntity compressor && !compressor.isRemoved()) {
            if (Double.isNaN(scale)) compressor.release();
            else compressor.command(scale);
        }
    }

    private static Boolean targetCommanded(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        BlockEntity target = level.getBlockEntity(pos);
        if (target instanceof SubspaceCompressorCoreBlockEntity core) return core.isCommanded();
        if (target instanceof PortableSubspaceCompressorBlockEntity compressor) return compressor.isCommanded();
        return null;
    }

    private void register() {
        if (this.registered || this.level == null) return;
        ShrinkrayControlsNetwork.register(this.level, this.worldPosition, this.links);
        this.registered = true;
    }

    private void unregister() {
        if (!this.registered) return;
        ShrinkrayControlsNetwork.unregister(this.level, this.worldPosition, this.links);
        this.registered = false;
    }

    @Override
    public void initialize() {
        super.initialize();
        register();
    }

    @Override
    public void invalidate() {
        unregister();
        super.invalidate();
    }

    @Override
    public void destroy() {
        if (this.level != null && !this.level.isClientSide() && isOn()) {
            unregister();
            for (BlockPos pos : this.links) {
                if (ShrinkrayControlsNetwork.controlsOf(this.level, pos).isEmpty()) {
                    commandTarget(this.level, pos, Double.NaN, CreativeShrinkRayItem.TargetingMode.BOTH);
                }
            }
            SubLevel host = this.links.isEmpty() ? Sable.HELPER.getContaining(this.level, this.worldPosition) : null;
            if (host instanceof ServerSubLevel subLevel && !subLevel.isRemoved()) {
                commandCompressors(subLevel, Double.NaN, CreativeShrinkRayItem.TargetingMode.BOTH);
            }
        }
        super.destroy();
    }

    private static void commandCompressors(ServerSubLevel subLevel, double scale, CreativeShrinkRayItem.TargetingMode targeting) {
        if (subLevel.getPlot() == null) return;
        for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
            LevelChunk chunk = holder.getChunk();
            if (chunk == null) continue;
            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                if (blockEntity instanceof PortableSubspaceCompressorBlockEntity compressor && !compressor.isRemoved()) {
                    if (Double.isNaN(scale)) compressor.release();
                    else compressor.command(scale);
                }
            }
        }
    }

    private void followHost() {
        SubLevel host = Sable.HELPER.getContaining(this.level, this.worldPosition);
        if (host == null || host.isRemoved()) return;
        double size = Pym.scale().settled(host);
        if (!ScaleBounds.isValid(size) || ScaleBounds.same(size, this.confirmed)) return;
        this.confirmed = size;
        setChanged();
        sendData();
    }

    public void pressButton() {
        this.button.setValue(1);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level == null) return;
        if (this.level.isClientSide()) {
            boolean on = isOn();
            if (on && this.button.getChaseTarget() < 1) this.button.setValue(1);
            this.button.updateChaseTarget(on ? 1 : 0);
            this.button.tickChaser();
        } else {
            followHost();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        reconcile();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putDouble("Selected", this.selected);
        tag.putDouble("Confirmed", this.confirmed);
        tag.putInt("Targeting", this.targeting.ordinal());
        tag.putLongArray("Links", this.links.stream().mapToLong(BlockPos::asLong).toArray());
        if (!clientPacket && this.level != null) {
            ListTag hosts = new ListTag();
            for (BlockPos pos : this.links) {
                CompoundTag host = new CompoundTag();
                SubLevel subLevel = Sable.HELPER.getContaining(this.level, pos);
                if (subLevel != null) host.putUUID(LINK_HOST, subLevel.getUniqueId());
                hosts.add(host);
            }
            tag.put(LINK_HOSTS, hosts);
        }
    }

    public static void remapPayload(CompoundTag payload, Map<UUID, JointGroups.Target> identities) {
        String id = BlockEntityType.getKey(ModBlockEntities.SHRINKRAY_CONTROLS.get()).toString();
        CompoundTag chunks = payload.getCompound("plot").getCompound("chunks");
        for (String key : chunks.getAllKeys()) {
            ListTag entries = chunks.getCompound(key).getList("block_entities", Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) {
                CompoundTag entry = entries.getCompound(i);
                if (!id.equals(entry.getString("id"))) continue;
                long[] links = entry.getLongArray("Links");
                ListTag hosts = entry.getList(LINK_HOSTS, Tag.TAG_COMPOUND);
                for (int j = 0; j < Math.min(links.length, hosts.size()); j++) {
                    CompoundTag host = hosts.getCompound(j);
                    if (!host.hasUUID(LINK_HOST)) continue;
                    JointGroups.Target target = identities.get(host.getUUID(LINK_HOST));
                    if (target == null) continue;
                    links[j] = BlockPos.of(links[j]).offset(target.delta()).asLong();
                    host.putUUID(LINK_HOST, target.uuid());
                }
                entry.putLongArray("Links", links);
            }
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Selected")) this.selected = tag.getDouble("Selected");
        if (tag.contains("Confirmed")) this.confirmed = tag.getDouble("Confirmed");
        if (tag.contains("Targeting")) this.targeting = CreativeShrinkRayItem.TargetingMode.byId(tag.getInt("Targeting"));
        boolean wasRegistered = this.registered;
        unregister();
        this.links.clear();
        for (long packed : tag.getLongArray("Links")) this.links.add(BlockPos.of(packed));
        if (wasRegistered) register();
    }

    public static final class Slot extends ContraptionControlsBlockEntity.ControlsSlot {
        @Override
        public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
            Vec3 offset = getLocalOffset(level, pos, state);
            return offset != null && localHit.distanceTo(offset) < this.scale * .85;
        }
    }
}
