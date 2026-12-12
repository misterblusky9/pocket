package com.misterblusky9.pocket.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3dc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class SubLevelOutlines {
    private static final long MAX_SCAN_VOLUME = 4_000_000L;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final long BUILD_BUDGET_NANOS = 2_000_000L;
    private static final int KEEP_TICKS = 600;
    private static final int REBUILD_INTERVAL = 10;

    private static final Map<UUID, Request> REQUESTS = new HashMap<>();
    private static final Map<UUID, Shell> SHELLS = new HashMap<>();
    private static final Map<UUID, Job> JOBS = new LinkedHashMap<>();
    private static ClientLevel shellLevel;

    private record Request(int colour, long until) {}

    private SubLevelOutlines() {}

    public static void outline(ClientSubLevel subLevel, int colour, int ticks) {
        ClientLevel level = Minecraft.getInstance().level;
        if (subLevel == null || subLevel.isRemoved() || level == null || ticks <= 0) return;
        UUID id = subLevel.getUniqueId();
        if (id == null) return;
        REQUESTS.put(id, new Request(colour, level.getGameTime() + ticks));
    }

    public static void changed(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (Shell shell : SHELLS.values()) {
            if (shell.overlaps(minX, minY, minZ, maxX, maxY, maxZ)) shell.dirty = true;
        }
        for (Job job : JOBS.values()) {
            if (job.overlaps(minX, minY, minZ, maxX, maxY, maxZ)) job.dirty = true;
        }
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != shellLevel) {
            freeAll();
            REQUESTS.clear();
            shellLevel = level;
        }
        if (level == null) return;

        long now = level.getGameTime();
        REQUESTS.values().removeIf(request -> request.until() < now);
        freeUnused(now);
        LevelRenderer levelRenderer = event.getLevelRenderer();
        if (REQUESTS.isEmpty() || !levelRenderer.shouldShowEntityOutlines()) return;

        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return;

        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        boolean drawn = false;

        for (Map.Entry<UUID, Request> entry : REQUESTS.entrySet()) {
            UUID id = entry.getKey();
            if (!(container.getSubLevel(id) instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) continue;
            Shell shell = SHELLS.get(id);
            if (shell != null) shell.wanted = now;
            if (!JOBS.containsKey(id) && (shell == null || shell.needsRebuild(subLevel, now))) {
                JOBS.put(id, new Job(subLevel, now));
            }
            Job job = JOBS.get(id);
            if (job != null) job.wanted = now;
            if (shell == null) continue;

            Matrix4f model = placement(subLevel.renderPose(partialTick), shell, eye);
            int colour = entry.getValue().colour();
            if (shell.mesh != null) {
                drawMesh(shell.mesh, new Matrix4f(event.getModelViewMatrix()).mul(model), event.getProjectionMatrix(), colour);
                drawn = true;
            }
            if (!shell.blockEntities.isEmpty() && drawBlockEntities(level, shell, model, colour, partialTick)) drawn = true;
        }

        runJobs(now);
        if (drawn) levelRenderer.requestOutlineEffect();
    }

    private static void runJobs(long now) {
        if (JOBS.isEmpty()) return;
        long deadline = System.nanoTime() + BUILD_BUDGET_NANOS;
        Iterator<Map.Entry<UUID, Job>> jobs = JOBS.entrySet().iterator();
        while (jobs.hasNext() && System.nanoTime() < deadline) {
            Map.Entry<UUID, Job> entry = jobs.next();
            Job job = entry.getValue();
            if (job.subLevel.isRemoved()) {
                job.free();
                jobs.remove();
                continue;
            }
            if (!REQUESTS.containsKey(entry.getKey())) continue;
            if (!job.step(deadline)) continue;
            Shell built = job.finish(now);
            jobs.remove();
            Shell old = SHELLS.put(entry.getKey(), built);
            if (old != null) old.free();
        }
    }

    private static Matrix4f placement(Pose3dc pose, Shell shell, Vec3 eye) {
        Vector3dc position = pose.position();
        Vector3dc pivot = pose.rotationPoint();
        Vector3dc scale = pose.scale();
        return new Matrix4f()
                .translate((float) (position.x() - eye.x), (float) (position.y() - eye.y), (float) (position.z() - eye.z))
                .rotate(new Quaternionf(pose.orientation()))
                .scale((float) scale.x(), (float) scale.y(), (float) scale.z())
                .translate((float) (shell.originX - pivot.x()), (float) (shell.originY - pivot.y()),
                        (float) (shell.originZ - pivot.z()));
    }

    private static void drawMesh(VertexBuffer mesh, Matrix4f modelView, Matrix4f projection, int colour) {
        RenderType type = RenderType.outline(TextureAtlas.LOCATION_BLOCKS);
        type.setupRenderState();
        RenderSystem.setShaderColor(
                FastColor.ARGB32.red(colour) / 255.0F,
                FastColor.ARGB32.green(colour) / 255.0F,
                FastColor.ARGB32.blue(colour) / 255.0F,
                1.0F);
        ShaderInstance shader = GameRenderer.getRendertypeOutlineShader();
        mesh.bind();
        mesh.drawWithShader(modelView, projection, shader);
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        type.clearRenderState();
    }

    private static boolean drawBlockEntities(ClientLevel level, Shell shell, Matrix4f model, int colour, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockEntityRenderDispatcher dispatcher = minecraft.getBlockEntityRenderDispatcher();
        OutlineBufferSource outlines = minecraft.renderBuffers().outlineBufferSource();
        outlines.setColor(FastColor.ARGB32.red(colour), FastColor.ARGB32.green(colour), FastColor.ARGB32.blue(colour), 255);
        MultiBufferSource outlineOnly = type -> (type.isOutline() ? Optional.of(type) : type.outline())
                .map(outlines::getBuffer)
                .orElse(Discard.INSTANCE);
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(model);
        boolean drawn = false;
        for (BlockPos pos : shell.blockEntities) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null || dispatcher.getRenderer(blockEntity) == null) continue;
            poseStack.pushPose();
            poseStack.translate(pos.getX() - shell.originX, pos.getY() - shell.originY, pos.getZ() - shell.originZ);
            dispatcher.getRenderer(blockEntity).render(blockEntity, partialTick, poseStack, outlineOnly, FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            drawn = true;
        }
        return drawn;
    }

    private static void freeUnused(long now) {
        Iterator<Map.Entry<UUID, Shell>> shells = SHELLS.entrySet().iterator();
        while (shells.hasNext()) {
            Map.Entry<UUID, Shell> entry = shells.next();
            if (REQUESTS.containsKey(entry.getKey()) || now - entry.getValue().wanted <= KEEP_TICKS) continue;
            entry.getValue().free();
            shells.remove();
        }
        Iterator<Map.Entry<UUID, Job>> jobs = JOBS.entrySet().iterator();
        while (jobs.hasNext()) {
            Map.Entry<UUID, Job> entry = jobs.next();
            if (REQUESTS.containsKey(entry.getKey()) || now - entry.getValue().wanted <= KEEP_TICKS) continue;
            entry.getValue().free();
            jobs.remove();
        }
    }

    private static void freeAll() {
        SHELLS.values().forEach(Shell::free);
        SHELLS.clear();
        JOBS.values().forEach(Job::free);
        JOBS.clear();
    }

    private static final class Shell {
        private final int originX;
        private final int originY;
        private final int originZ;
        private final int maxX;
        private final int maxY;
        private final int maxZ;
        private final VertexBuffer mesh;
        private final List<BlockPos> blockEntities;
        private final long builtAt;
        private boolean dirty;
        private long wanted;

        private Shell(int originX, int originY, int originZ, int maxX, int maxY, int maxZ, VertexBuffer mesh,
                      List<BlockPos> blockEntities, long builtAt) {
            this.originX = originX;
            this.originY = originY;
            this.originZ = originZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.mesh = mesh;
            this.blockEntities = blockEntities;
            this.builtAt = builtAt;
            this.wanted = builtAt;
        }

        boolean overlaps(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            return maxX >= this.originX - 1 && minX <= this.maxX + 1
                    && maxY >= this.originY - 1 && minY <= this.maxY + 1
                    && maxZ >= this.originZ - 1 && minZ <= this.maxZ + 1;
        }

        boolean needsRebuild(ClientSubLevel subLevel, long now) {
            BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
            boolean moved = bounds == null ? this.maxX >= this.originX
                    : bounds.minX() != this.originX || bounds.minY() != this.originY
                    || bounds.minZ() != this.originZ || bounds.maxX() != this.maxX
                    || bounds.maxY() != this.maxY || bounds.maxZ() != this.maxZ;
            return moved || this.dirty && now - this.builtAt >= REBUILD_INTERVAL;
        }

        void free() {
            if (this.mesh != null) this.mesh.close();
        }
    }

    private static final class Job {
        private final ClientSubLevel subLevel;
        private final int minX;
        private final int minY;
        private final int minZ;
        private final int maxX;
        private final int maxY;
        private final int maxZ;
        private final List<LevelChunk> chunks = new ArrayList<>();
        private final List<BlockPos> blockEntities = new ArrayList<>();
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final PoseStack poseStack = new PoseStack();
        private final RandomSource random = RandomSource.create();
        private ByteBufferBuilder bytes;
        private BufferBuilder builder;
        private VertexConsumer flat;
        private int chunkIndex;
        private int sectionIndex;
        private int layer = Integer.MIN_VALUE;
        private boolean dirty;
        private long wanted;

        private Job(ClientSubLevel subLevel, long now) {
            this.subLevel = subLevel;
            this.wanted = now;
            BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
            boolean valid = bounds != null && bounds.minX() <= bounds.maxX() && bounds.minY() <= bounds.maxY()
                    && bounds.minZ() <= bounds.maxZ();
            if (valid) {
                this.minX = bounds.minX();
                this.minY = bounds.minY();
                this.minZ = bounds.minZ();
                this.maxX = bounds.maxX();
                this.maxY = bounds.maxY();
                this.maxZ = bounds.maxZ();
            } else {
                this.minX = this.minY = this.minZ = 0;
                this.maxX = this.maxY = this.maxZ = -1;
            }
            long volume = valid ? ((long) this.maxX - this.minX + 1L) * ((long) this.maxY - this.minY + 1L)
                    * ((long) this.maxZ - this.minZ + 1L) : 0L;
            if (!valid || volume > MAX_SCAN_VOLUME) return;

            for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
                LevelChunk chunk = holder.getChunk();
                if (chunk == null) continue;
                ChunkPos pos = chunk.getPos();
                if (pos.getMaxBlockX() < this.minX || pos.getMinBlockX() > this.maxX
                        || pos.getMaxBlockZ() < this.minZ || pos.getMinBlockZ() > this.maxZ) continue;
                this.chunks.add(chunk);
            }
            if (this.chunks.isEmpty()) return;
            this.bytes = new ByteBufferBuilder(DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize() * 4 * 256);
            this.builder = new BufferBuilder(this.bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            this.flat = new FlatColour(this.builder);
        }

        boolean overlaps(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            return maxX >= this.minX - 1 && minX <= this.maxX + 1
                    && maxY >= this.minY - 1 && minY <= this.maxY + 1
                    && maxZ >= this.minZ - 1 && minZ <= this.maxZ + 1;
        }

        boolean step(long deadline) {
            if (this.builder == null) return true;
            ClientLevel level = (ClientLevel) this.subLevel.getLevel();
            BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
            while (this.chunkIndex < this.chunks.size()) {
                LevelChunk chunk = this.chunks.get(this.chunkIndex);
                LevelChunkSection[] sections = chunk.getSections();
                if (this.sectionIndex >= chunk.getSectionsCount()) {
                    this.chunkIndex++;
                    this.sectionIndex = 0;
                    this.layer = Integer.MIN_VALUE;
                    continue;
                }
                LevelChunkSection section = sections[this.sectionIndex];
                int sectionMinY = chunk.getSectionYFromSectionIndex(this.sectionIndex) << 4;
                int y0 = Math.max(this.minY, sectionMinY);
                int y1 = Math.min(this.maxY, sectionMinY + 15);
                if (section == null || section.hasOnlyAir() || y0 > y1) {
                    this.sectionIndex++;
                    this.layer = Integer.MIN_VALUE;
                    continue;
                }
                if (this.layer < y0) this.layer = y0;
                if (this.layer > y1) {
                    this.sectionIndex++;
                    this.layer = Integer.MIN_VALUE;
                    continue;
                }

                ChunkPos chunkPos = chunk.getPos();
                int x0 = Math.max(this.minX, chunkPos.getMinBlockX());
                int x1 = Math.min(this.maxX, chunkPos.getMaxBlockX());
                int z0 = Math.max(this.minZ, chunkPos.getMinBlockZ());
                int z1 = Math.min(this.maxZ, chunkPos.getMaxBlockZ());
                int y = this.layer++;
                for (int z = z0; z <= z1; z++) {
                    for (int x = x0; x <= x1; x++) {
                        BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                        if (state.isAir()) continue;
                        this.cursor.set(x, y, z);
                        if (state.hasBlockEntity()) this.blockEntities.add(this.cursor.immutable());
                        if (state.getRenderShape() != RenderShape.MODEL) continue;
                        this.poseStack.pushPose();
                        this.poseStack.translate(x - this.minX, y - this.minY, z - this.minZ);
                        blocks.renderBatched(state, this.cursor, level, this.poseStack, this.flat, true, this.random,
                                ModelData.EMPTY, null);
                        this.poseStack.popPose();
                    }
                }
                if (System.nanoTime() >= deadline) return false;
            }
            return true;
        }

        Shell finish(long now) {
            VertexBuffer mesh = null;
            if (this.builder != null) {
                MeshData data = this.builder.build();
                if (data != null) {
                    mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    mesh.bind();
                    mesh.upload(data);
                    VertexBuffer.unbind();
                }
            }
            this.free();
            Shell shell = new Shell(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ, mesh,
                    this.blockEntities, now);
            shell.dirty = this.dirty;
            shell.wanted = this.wanted;
            return shell;
        }

        void free() {
            if (this.bytes != null) this.bytes.close();
            this.bytes = null;
            this.builder = null;
            this.flat = null;
        }
    }

    private enum Discard implements VertexConsumer {
        INSTANCE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            return this;
        }
    }

    private record FlatColour(VertexConsumer delegate) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            this.delegate.setColor(255, 255, 255, 255);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            return this;
        }
    }
}
