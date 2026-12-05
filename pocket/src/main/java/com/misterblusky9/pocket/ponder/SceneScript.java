package com.misterblusky9.pocket.ponder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.misterblusky9.pocket.block.MountedCompressionCannonBarrelBlock.Glow;
import com.misterblusky9.pocket.client.PonderCompressionField;
import com.misterblusky9.pym.api.client.PymPonder;
import com.misterblusky9.pym.api.client.PymPonderPalette;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.simulated_team.simulated.ponder.SmoothMovementUtils;
import dev.simulated_team.simulated.ponder.instructions.CustomAnimateWorldSectionInstruction;
import dev.simulated_team.simulated.ponder.instructions.PullTheAssemblerKronkInstruction;
import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.InputElementBuilder;
import net.createmod.ponder.api.element.PonderElement;
import net.createmod.ponder.api.element.TextElementBuilder;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.instruction.TickingInstruction;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleUnaryOperator;

final class SceneScript {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> KINDS = List.of(
            "show", "hide", "text", "label", "click", "outline", "box", "spin", "redstone", "fuel", "fire", "glow",
            "set", "block", "cannon", "lasso", "pads", "lens", "controls", "resize", "zap", "move", "rotate",
            "spawn", "walk", "kronk", "keyframe", "reach", "source", "envelop", "pipes", "fill", "turning");

    private final String path;
    private final JsonObject json;
    private final CreateSceneBuilder scene;
    private final SceneBuildingUtil util;
    private final Map<String, List<BlockPos[]>> names = new HashMap<>();
    private final Map<String, Link<?>> links = new HashMap<>();
    private final Map<String, PonderCompressionField[]> fields = new HashMap<>();
    private int outlines;
    private int now;
    private int plateX;
    private int plateZ;
    private int plateSize = 5;

    private SceneScript(String path, JsonObject json, CreateSceneBuilder scene, SceneBuildingUtil util) {
        this.path = path;
        this.json = json;
        this.scene = scene;
        this.util = util;
    }

    static void build(String path, SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Timeline timeline;
        SceneScript script;
        try {
            script = new SceneScript(path, PonderScripts.read(path), scene, util);
            timeline = script.plan();
        } catch (Exception e) {
            LOGGER.error("Ponder scene {} is broken: {}", path, e.getMessage());
            broken(scene, util, path, e.getMessage());
            return;
        }
        script.begin();
        timeline.play(GsonHelper.getAsInt(script.json, "length", 0));
        if (GsonHelper.getAsBoolean(script.json, "finish", true)) scene.markAsFinished();
    }

    private static void broken(CreateSceneBuilder scene, SceneBuildingUtil util, String path, String message) {
        scene.title(sceneId(path), "Broken scene: " + path);
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.overlay().showText(1000).text(String.valueOf(message)).colored(PonderPalette.RED).independent(40);
        scene.idle(1000);
    }

    static String sceneId(String path) {
        return path.replace('/', '_');
    }

    private void begin() {
        this.scene.title(sceneId(this.path), GsonHelper.getAsString(this.json, "title"));
        this.scene.configureBasePlate(this.plateX, this.plateZ, this.plateSize);
        if (this.json.has("view")) this.scene.scaleSceneView(GsonHelper.getAsFloat(this.json, "view"));
        if (this.json.has("offset")) this.scene.setSceneOffsetY(GsonHelper.getAsFloat(this.json, "offset"));
    }

    private void readPlate() {
        JsonElement plate = this.json.get("plate");
        if (plate == null) return;
        if (plate.isJsonObject()) {
            JsonObject p = plate.getAsJsonObject();
            this.plateX = GsonHelper.getAsInt(p, "x", 0);
            this.plateZ = GsonHelper.getAsInt(p, "z", 0);
            this.plateSize = GsonHelper.getAsInt(p, "size");
        } else {
            this.plateSize = plate.getAsInt();
        }
    }

    private Timeline plan() {
        GsonHelper.getAsString(this.json, "title");
        readPlate();
        if (this.json.has("names")) {
            for (Map.Entry<String, JsonElement> name : GsonHelper.getAsJsonObject(this.json, "names").entrySet()) {
                this.names.put(name.getKey(), boxes(name.getValue(), 0));
            }
        }
        Timeline timeline = new Timeline(this.scene);
        int tick = 0;
        int index = 0;
        for (JsonElement element : GsonHelper.getAsJsonArray(this.json, "steps")) {
            index++;
            JsonObject step = element.getAsJsonObject();
            try {
                tick = tick(step, tick);
                this.now = tick;
                timeline.at(tick, step(step, tick));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("step " + index + " (at " + tick + "): " + e.getMessage(), e);
            }
        }
        return timeline;
    }

    private static int tick(JsonObject step, int previous) {
        JsonElement at = step.get("at");
        if (at == null) return previous;
        String text = at.getAsString().trim();
        if (text.startsWith("+")) return previous + Integer.parseInt(text.substring(1).trim());
        return Integer.parseInt(text);
    }

    private Runnable step(JsonObject step, int tick) {
        String kind = null;
        for (String candidate : KINDS) {
            if (!step.has(candidate)) continue;
            if (kind != null) throw new IllegalArgumentException("has both \"" + kind + "\" and \"" + candidate + "\"");
            kind = candidate;
        }
        if (kind == null) throw new IllegalArgumentException("says nothing to do; use one of " + KINDS);
        JsonElement main = step.get(kind);
        return switch (kind) {
            case "show" -> show(step, main, tick);
            case "hide" -> hide(step, main);
            case "text" -> text(step, main.getAsString(), false);
            case "label" -> text(step, main.getAsString(), true);
            case "click" -> click(step, point(main));
            case "outline" -> {
                Selection selection = selection(main);
                PonderPalette color = palette(GsonHelper.getAsString(step, "color", "green"));
                int ticks = GsonHelper.getAsInt(step, "for", 60);
                yield () -> this.scene.overlay().showOutline(color, selection, selection, ticks);
            }
            case "box" -> box(step, main);
            case "spin" -> {
                Selection selection = selection(main);
                float rpm = GsonHelper.getAsFloat(step, "rpm");
                yield () -> this.scene.world().setKineticSpeed(selection, rpm);
            }
            case "redstone" -> {
                List<BlockPos> positions = positions(main);
                List<BlockPos> sparks = step.has("lever") ? positions(step.get("lever")) : positions;
                yield () -> {
                    positions.forEach(pos -> this.scene.world().toggleRedstonePower(this.util.select().position(pos)));
                    sparks.forEach(pos -> this.scene.effects().indicateRedstone(pos));
                };
            }
            case "pipes" -> {
                BlockPos pos = position(main);
                yield () -> this.scene.world().propagatePipeChange(pos);
            }
            case "fill" -> {
                BlockPos pos = position(main);
                int amount = GsonHelper.getAsInt(step, "amount", 1000);
                yield () -> SubspacePonder.fill(this.scene, pos, amount);
            }
            case "turning" -> {
                List<BlockPos> positions = positions(main);
                boolean speed = GsonHelper.getAsBoolean(step, "speed", false);
                yield () -> positions.forEach(pos -> {
                    if (speed) this.scene.effects().rotationSpeedIndicator(pos);
                    else this.scene.effects().rotationDirectionIndicator(pos);
                });
            }
            case "fuel" -> {
                BlockPos pos = position(main);
                yield () -> SubspacePonder.fuel(this.scene, pos);
            }
            case "fire" -> {
                List<BlockPos> positions = positions(main);
                boolean on = GsonHelper.getAsBoolean(step, "on", true);
                Boolean growing = step.has("growing") ? GsonHelper.getAsBoolean(step, "growing") : null;
                yield () -> positions.forEach(pos -> SubspacePonder.fire(this.scene, pos, on, growing));
            }
            case "glow" -> {
                Selection selection = selection(main);
                Glow glow = Glow.valueOf(GsonHelper.getAsString(step, "mode", "shrink").toUpperCase(Locale.ROOT));
                yield () -> SubspacePonder.glow(this.scene, selection, glow);
            }
            case "set" -> set(step, main);
            case "block" -> {
                List<BlockPos> positions = positions(main);
                BlockState state = blockState(GsonHelper.getAsString(step, "state"));
                boolean particles = GsonHelper.getAsBoolean(step, "particles", false);
                yield () -> positions.forEach(pos -> this.scene.world().setBlock(pos, state, particles));
            }
            case "cannon" -> {
                BlockPos pos = position(main);
                boolean firing = GsonHelper.getAsBoolean(step, "firing", true);
                boolean working = GsonHelper.getAsBoolean(step, "working", false);
                boolean growing = GsonHelper.getAsBoolean(step, "growing", false);
                yield () -> SubspacePonder.cannon(this.scene, pos, firing, working, growing);
            }
            case "lasso" -> {
                BlockPos pos = position(main);
                yield () -> SubspacePonder.lasso(this.scene, pos);
            }
            case "pads" -> {
                Selection selection = selection(main);
                boolean lit = GsonHelper.getAsBoolean(step, "lit", true);
                yield () -> SubspacePonder.lightPads(this.scene, selection, lit);
            }
            case "lens" -> {
                BlockPos pos = position(main);
                Direction side = direction(GsonHelper.getAsString(step, "side"));
                yield () -> SubspacePonder.openLens(this.scene, pos, side);
            }
            case "controls" -> controls(step, main);
            case "resize" -> resize(step, main);
            case "zap" -> {
                AABB bounds = bounds(main);
                boolean growing = GsonHelper.getAsBoolean(step, "grow", false);
                yield () -> SubspacePonder.zap(this.scene, bounds, growing);
            }
            case "move" -> animate(step, main, false);
            case "rotate" -> animate(step, main, true);
            case "spawn" -> spawn(step, main);
            case "walk" -> walk(step, main);
            case "envelop" -> envelop(step, main);
            case "reach" -> {
                BlockPos pos = position(main);
                float reach = step.has("to") ? GsonHelper.getAsFloat(step, "to") : Float.NaN;
                yield () -> SubspacePonder.reach(this.scene, pos, reach);
            }
            case "source" -> {
                BlockPos pos = position(main);
                BlockPos from = position(step.get("from"));
                yield () -> this.scene.world().modifyBlockEntity(pos, KineticBlockEntity.class,
                        kinetic -> kinetic.setSource(from));
            }
            case "kronk" -> {
                BlockPos pos = position(main);
                yield () -> this.scene.addInstruction(new PullTheAssemblerKronkInstruction(pos, true, false));
            }
            case "keyframe" -> this.scene::addKeyframe;
            default -> throw new IllegalStateException(kind);
        };
    }

    private Runnable show(JsonObject step, JsonElement main, int tick) {
        Selection selection = selection(main);
        boolean floor = main.isJsonPrimitive() && main.getAsString().equals("floor");
        Direction from = direction(GsonHelper.getAsString(step, "from", floor ? "up" : "down"));
        if (!step.has("as")) return () -> this.scene.world().showSection(selection, from);
        Link<WorldSectionElement> link = define(GsonHelper.getAsString(step, "as"), Kind.SECTION, tick);
        link.selection = selection;
        return () -> link.set(this.scene.world().showIndependentSection(selection, from));
    }

    private Runnable hide(JsonObject step, JsonElement main) {
        Direction to = direction(GsonHelper.getAsString(step, "to", "up"));
        if (main.isJsonPrimitive() && this.links.containsKey(main.getAsString())
                && this.links.get(main.getAsString()).kind == Kind.ENTITY) {
            Link<EntityElement> link = link(main.getAsString(), Kind.ENTITY);
            return () -> this.scene.world().modifyEntity(link.get(), Entity::discard);
        }
        if (main.isJsonPrimitive() && this.links.containsKey(main.getAsString())) {
            Link<WorldSectionElement> link = link(main.getAsString(), Kind.SECTION);
            return () -> this.scene.world().hideIndependentSection(link.get(), to);
        }
        Selection selection = selection(main);
        return () -> this.scene.world().hideSection(selection, to);
    }

    private Runnable text(JsonObject step, String text, boolean label) {
        int ticks = GsonHelper.getAsInt(step, "for", 60);
        boolean key = GsonHelper.getAsBoolean(step, "key", false);
        PonderPalette color = step.has("color") ? palette(GsonHelper.getAsString(step, "color"))
                : label ? PonderPalette.MEDIUM : null;
        Vec3 point = step.has("point") ? point(step.get("point")).add(offset(step)) : null;
        boolean near = GsonHelper.getAsBoolean(step, "near", true);
        return () -> {
            TextElementBuilder element = this.scene.overlay().showText(ticks).text(text);
            if (color != null) element.colored(color);
            if (point != null) {
                element.pointAt(point);
                if (near) element.placeNearTarget();
            } else {
                element.independent();
            }
            if (key) element.attachKeyFrame();
        };
    }

    private Runnable click(JsonObject step, Vec3 at) {
        Vec3 point = at.add(offset(step));
        int ticks = GsonHelper.getAsInt(step, "for", 30);
        Pointing pointing = Pointing.valueOf(GsonHelper.getAsString(step, "pointing", "down").toUpperCase(Locale.ROOT));
        String button = GsonHelper.getAsString(step, "button", "right");
        ItemStack item = step.has("item") ? new ItemStack(item(GsonHelper.getAsString(step, "item"))) : ItemStack.EMPTY;
        boolean sneak = GsonHelper.getAsBoolean(step, "sneak", false);
        boolean ctrl = GsonHelper.getAsBoolean(step, "ctrl", false);
        return () -> {
            InputElementBuilder input = this.scene.overlay().showControls(point, pointing, ticks);
            switch (button) {
                case "right" -> input.rightClick();
                case "left" -> input.leftClick();
                case "scroll" -> input.scroll();
                case "none" -> {}
                default -> throw new IllegalArgumentException("button must be right, left, scroll or none");
            }
            if (!item.isEmpty()) input.withItem(item);
            if (sneak) input.whileSneaking();
            if (ctrl) input.whileCTRL();
        };
    }

    private Runnable box(JsonObject step, JsonElement main) {
        AABB bounds = bounds(main);
        String color = GsonHelper.getAsString(step, "color", "green").toLowerCase(Locale.ROOT);
        int ticks = GsonHelper.getAsInt(step, "for", 60);
        String slot = "script_box_" + this.outlines++;
        return switch (color) {
            case "cyan" -> () -> PymPonderPalette.CYAN.chaseBoundingBoxOutline(this.scene, slot, bounds, ticks);
            case "yellow" -> () -> PymPonderPalette.YELLOW.chaseBoundingBoxOutline(this.scene, slot, bounds, ticks);
            default -> {
                PonderPalette palette = palette(color);
                yield () -> this.scene.overlay().chaseBoundingBoxOutline(palette, slot, bounds, ticks);
            }
        };
    }

    private Runnable set(JsonObject step, JsonElement main) {
        Selection selection = selection(main);
        JsonObject props = GsonHelper.getAsJsonObject(step, "props");
        Map<String, String> values = new HashMap<>();
        props.entrySet().forEach(e -> values.put(e.getKey(), e.getValue().getAsString()));
        return () -> this.scene.world().modifyBlocks(selection, state -> {
            BlockState result = state;
            for (Map.Entry<String, String> value : values.entrySet()) {
                Property<?> property = state.getBlock().getStateDefinition().getProperty(value.getKey());
                if (property != null) result = with(result, property, value.getValue());
            }
            return result;
        }, false);
    }

    private Runnable controls(JsonObject step, JsonElement main) {
        BlockPos pos = position(main);
        Double select = step.has("select") ? GsonHelper.getAsDouble(step, "select") : null;
        Boolean press = step.has("press") ? GsonHelper.getAsBoolean(step, "press") : null;
        if (select == null && press == null) throw new IllegalArgumentException("controls needs \"select\" or \"press\"");
        return () -> {
            if (select != null) SubspacePonder.select(this.scene, pos, select);
            if (press != null) SubspacePonder.press(this.scene, pos, press);
        };
    }

    private Runnable resize(JsonObject step, JsonElement main) {
        List<String> targets = new ArrayList<>();
        if (main.isJsonArray()) main.getAsJsonArray().forEach(e -> targets.add(e.getAsString()));
        else targets.add(main.getAsString());
        double to = GsonHelper.getAsDouble(step, "to");
        int ticks = GsonHelper.getAsInt(step, "ticks", SubspacePonder.STEP);
        DoubleUnaryOperator ease = SubspacePonder.ease(ease(GsonHelper.getAsString(step, "ease", "smooth")));
        List<Link<?>> resolved = targets.stream().<Link<?>>map(name -> link(name, null)).toList();

        if (resolved.size() == 1 && resolved.get(0).kind == Kind.ENTITY && !step.has("pivot")) {
            Link<EntityElement> entity = cast(resolved.get(0));
            return () -> PymPonder.scaleEntity(this.scene, entity.get(), to, ticks);
        }
        if (!step.has("pivot")) throw new IllegalArgumentException("resize needs a \"pivot\" [x, y, z]");
        Vec3 pivot = vec(step.get("pivot"));
        if (resolved.size() == 1 && resolved.get(0).kind == Kind.SECTION) {
            Link<WorldSectionElement> section = cast(resolved.get(0));
            return () -> PymPonder.scaleSection(this.scene, section.get(), pivot, to, ticks, ease);
        }
        return () -> {
            PymPonder.ScaleGroup group = PymPonder.group(this.scene, pivot);
            for (Link<?> link : resolved) {
                if (link.kind == Kind.SECTION) group.section(SceneScript.<WorldSectionElement>cast(link).get());
                else group.entity(SceneScript.<EntityElement>cast(link).get());
            }
            group.scaleTo(to, ticks, ease);
        };
    }

    private Runnable animate(JsonObject step, JsonElement main, boolean rotate) {
        Link<WorldSectionElement> section = link(main.getAsString(), Kind.SECTION);
        Vec3 by = vec(step.get("by"));
        int ticks = GsonHelper.getAsInt(step, "ticks", 20);
        FloatUnaryOperator ease = ease(GsonHelper.getAsString(step, "ease", "inout"));
        if (ticks == 0) {
            return rotate
                    ? () -> this.scene.world().rotateSection(section.get(), by.x, by.y, by.z, 0)
                    : () -> this.scene.world().moveSection(section.get(), by, 0);
        }
        return rotate
                ? () -> this.scene.addInstruction(CustomAnimateWorldSectionInstruction.rotate(section.get(), by, ticks, ease))
                : () -> this.scene.addInstruction(CustomAnimateWorldSectionInstruction.move(section.get(), by, ticks, ease));
    }

    private Runnable spawn(JsonObject step, JsonElement main) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id(main.getAsString()))
                .orElseThrow(() -> new IllegalArgumentException("no entity " + main.getAsString()));
        Vec3 pos = vec(step.get("pos"));
        float yaw = GsonHelper.getAsFloat(step, "yaw", 180.0F);
        Link<EntityElement> link = step.has("as") ? define(GsonHelper.getAsString(step, "as"), Kind.ENTITY, this.now) : null;
        return () -> {
            ElementLink<EntityElement> created = this.scene.world().createEntity(level -> {
                Entity entity = type.create(level);
                if (entity == null) throw new IllegalStateException("cannot create " + type);
                entity.setPosRaw(pos.x, pos.y, pos.z);
                entity.setOldPosAndRot();
                entity.setYRot(yaw);
                entity.yRotO = yaw;
                if (entity instanceof LivingEntity living) {
                    living.setYHeadRot(yaw);
                    living.yHeadRotO = yaw;
                    living.yBodyRot = yaw;
                    living.yBodyRotO = yaw;
                }
                return entity;
            });
            if (link != null) link.set(created);
        };
    }

    private Runnable envelop(JsonObject step, JsonElement main) {
        String name = main.getAsString();
        Link<WorldSectionElement> link = link(name, Kind.SECTION);
        PonderCompressionField[] holder = this.fields.computeIfAbsent(name, n -> new PonderCompressionField[1]);
        if (GsonHelper.getAsBoolean(step, "off", false)) {
            return () -> this.scene.addInstruction(scene -> {
                if (holder[0] != null) holder[0].release();
            });
        }
        if (GsonHelper.getAsBoolean(step, "pulse", false)) {
            return () -> this.scene.addInstruction(scene -> {
                if (holder[0] != null) holder[0].pulse();
            });
        }
        BlockPos seed = BlockPos.containing(vec(step.get("from")));
        int ticks = GsonHelper.getAsInt(step, "ticks", 20);
        boolean growing = GsonHelper.getAsBoolean(step, "grow", false);
        Selection selection = link.selection;
        return () -> {
            ElementLink<WorldSectionElement> section = link.get();
            this.scene.addInstruction(scene -> {
                if (holder[0] != null) holder[0].release();
                PonderCompressionField field = new PonderCompressionField(
                        scene.resolve(section), selection, seed, ticks, growing);
                holder[0] = field;
                scene.addElement(field);
            });
        };
    }

    private Runnable walk(JsonObject step, JsonElement main) {
        Link<EntityElement> link = link(main.getAsString(), Kind.ENTITY);
        Vec3 to = vec(step.get("to"));
        int ticks = GsonHelper.getAsInt(step, "ticks", 40);
        if (ticks < 1) throw new IllegalArgumentException("walk needs \"ticks\" of 1 or more");
        return () -> this.scene.addInstruction(new Walk(link.get(), to, ticks));
    }

    private static final class Walk extends TickingInstruction {
        private final ElementLink<EntityElement> entity;
        private final Vec3 to;
        private Vec3 from;

        Walk(ElementLink<EntityElement> entity, Vec3 to, int ticks) {
            super(false, ticks);
            this.entity = entity;
            this.to = to;
        }

        @Override
        protected void firstTick(PonderScene scene) {
            super.firstTick(scene);
            this.from = null;
            scene.resolve(this.entity).ifPresent(e -> this.from = e.position());
        }

        @Override
        public void tick(PonderScene scene) {
            super.tick(scene);
            if (this.from == null) return;
            double progress = (this.totalTicks - this.remainingTicks) / (double) this.totalTicks;
            Vec3 at = this.from.lerp(this.to, progress);
            boolean last = this.remainingTicks == 0;
            scene.resolve(this.entity).ifPresent(e -> stepTo(e, at, last));
        }

        @Override
        public void reset(PonderScene scene) {
            super.reset(scene);
            this.from = null;
        }

        private static void stepTo(Entity entity, Vec3 at, boolean last) {
            Vec3 delta = at.subtract(entity.position());
            entity.setOldPosAndRot();
            entity.setPos(at);
            if (delta.horizontalDistanceSqr() > 1.0E-8D) {
                float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90.0F;
                entity.setYRot(yaw);
                if (entity instanceof LivingEntity living) {
                    living.yBodyRotO = living.yBodyRot;
                    living.yHeadRotO = living.yHeadRot;
                    living.yBodyRot = yaw;
                    living.setYHeadRot(yaw);
                }
            }
            if (entity instanceof LivingEntity living) {
                if (last) living.walkAnimation.update(0.0F, 1.0F);
                else living.walkAnimation.update(Math.min((float) delta.horizontalDistance() * 4.0F, 1.0F), 0.4F);
            }
        }
    }

    private List<BlockPos[]> boxes(JsonElement element, int depth) {
        if (depth > 8) throw new IllegalArgumentException("names refer to each other in a loop");
        List<BlockPos[]> boxes = new ArrayList<>();
        if (element.isJsonPrimitive()) {
            String text = element.getAsString();
            for (String part : text.split("\\+")) {
                String name = part.trim();
                if (name.equals("floor")) {
                    boxes.add(new BlockPos[] {null, null});
                } else if (this.names.containsKey(name)) {
                    boxes.addAll(this.names.get(name));
                } else if (this.json.has("names") && this.json.getAsJsonObject("names").has(name)) {
                    boxes.addAll(boxes(this.json.getAsJsonObject("names").get(name), depth + 1));
                } else {
                    throw new IllegalArgumentException("no name \"" + name + "\" in \"names\"");
                }
            }
            return boxes;
        }
        JsonArray array = element.getAsJsonArray();
        if (array.size() == 3 && array.get(0).isJsonPrimitive() && array.get(0).getAsJsonPrimitive().isNumber()) {
            BlockPos pos = new BlockPos(array.get(0).getAsInt(), array.get(1).getAsInt(), array.get(2).getAsInt());
            boxes.add(new BlockPos[] {pos, pos});
            return boxes;
        }
        if (array.size() == 2 && array.get(0).isJsonArray() && array.get(1).isJsonArray()) {
            BlockPos a = position(array.get(0));
            BlockPos b = position(array.get(1));
            boxes.add(new BlockPos[] {BlockPos.min(a, b), BlockPos.max(a, b)});
            return boxes;
        }
        for (JsonElement part : array) boxes.addAll(boxes(part, depth + 1));
        return boxes;
    }

    private Selection selection(JsonElement element) {
        Selection selection = null;
        for (BlockPos[] box : boxes(element, 0)) {
            Selection part = box[0] == null
                    ? this.util.select().fromTo(this.plateX, 0, this.plateZ,
                            this.plateX + this.plateSize - 1, 0, this.plateZ + this.plateSize - 1)
                    : this.util.select().fromTo(box[0], box[1]);
            selection = selection == null ? part : selection.add(part);
        }
        if (selection == null) throw new IllegalArgumentException("selects nothing");
        return selection;
    }

    private BlockPos position(JsonElement element) {
        if (element.isJsonArray() && element.getAsJsonArray().size() == 3
                && element.getAsJsonArray().get(0).isJsonPrimitive()) {
            JsonArray array = element.getAsJsonArray();
            return new BlockPos(array.get(0).getAsInt(), array.get(1).getAsInt(), array.get(2).getAsInt());
        }
        BlockPos[] box = boxes(element, 0).get(0);
        if (box[0] == null) throw new IllegalArgumentException("\"floor\" is not one block");
        return box[0];
    }

    private List<BlockPos> positions(JsonElement element) {
        List<BlockPos> positions = new ArrayList<>();
        for (BlockPos[] box : boxes(element, 0)) {
            if (box[0] == null) throw new IllegalArgumentException("\"floor\" is not a block");
            BlockPos.betweenClosed(box[0], box[1]).forEach(pos -> positions.add(pos.immutable()));
        }
        return positions;
    }

    private AABB bounds(JsonElement element) {
        if (element.isJsonArray() && element.getAsJsonArray().size() == 6) {
            JsonArray a = element.getAsJsonArray();
            return new AABB(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(),
                    a.get(3).getAsDouble(), a.get(4).getAsDouble(), a.get(5).getAsDouble());
        }
        AABB bounds = null;
        for (BlockPos[] box : boxes(element, 0)) {
            if (box[0] == null) throw new IllegalArgumentException("\"floor\" has no bounds here");
            AABB part = AABB.encapsulatingFullBlocks(box[0], box[1]);
            bounds = bounds == null ? part : bounds.minmax(part);
        }
        if (bounds == null) throw new IllegalArgumentException("has no bounds");
        return bounds;
    }

    private Vec3 point(JsonElement element) {
        if (element.isJsonArray()) return vec(element);
        String text = element.getAsString();
        String where = "top";
        int colon = text.indexOf(':');
        if (colon > 0) {
            where = text.substring(0, colon);
            text = text.substring(colon + 1);
        }
        if (where.startsWith("display")) {
            Direction facing = where.contains("_") ? direction(where.substring(where.indexOf('_') + 1)) : Direction.NORTH;
            return SubspacePonder.controlsDisplay(position(new JsonPrimitive(text)), facing);
        }
        AABB box = bounds(new JsonPrimitive(text));
        Vec3 c = box.getCenter();
        return switch (where) {
            case "top", "up" -> new Vec3(c.x, box.maxY, c.z);
            case "bottom", "down" -> new Vec3(c.x, box.minY, c.z);
            case "center", "centre" -> c;
            case "north" -> new Vec3(c.x, c.y, box.minZ);
            case "south" -> new Vec3(c.x, c.y, box.maxZ);
            case "west" -> new Vec3(box.minX, c.y, c.z);
            case "east" -> new Vec3(box.maxX, c.y, c.z);
            default -> throw new IllegalArgumentException("unknown point \"" + where + "\"; use top, center or a side");
        };
    }

    private static Vec3 vec(JsonElement element) {
        if (element == null || !element.isJsonArray() || element.getAsJsonArray().size() != 3) {
            throw new IllegalArgumentException("expected [x, y, z]");
        }
        JsonArray a = element.getAsJsonArray();
        return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
    }

    private static Vec3 offset(JsonObject step) {
        return step.has("offset") ? vec(step.get("offset")) : Vec3.ZERO;
    }

    private static Direction direction(String name) {
        Direction direction = Direction.byName(name.toLowerCase(Locale.ROOT));
        if (direction == null) throw new IllegalArgumentException("unknown direction \"" + name + "\"");
        return direction;
    }

    private static PonderPalette palette(String name) {
        try {
            return PonderPalette.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown color \"" + name + "\"");
        }
    }

    static FloatUnaryOperator ease(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "linear" -> t -> t;
            case "smooth" -> SmoothMovementUtils.cubicSmoothing();
            case "in" -> SmoothMovementUtils.quadraticRise();
            case "out" -> SmoothMovementUtils.quadraticRiseOut();
            case "inout" -> SmoothMovementUtils.quadraticRiseInOut();
            case "jump" -> SmoothMovementUtils.quadraticJump();
            case "settle" -> SmoothMovementUtils.softElasticOut();
            case "elastic" -> SmoothMovementUtils.elasticOut();
            default -> throw new IllegalArgumentException(
                    "unknown ease \"" + name + "\"; use linear, smooth, in, out, inout, jump, settle or elastic");
        };
    }

    private static ResourceLocation id(String text) {
        return text.contains(":") ? ResourceLocation.parse(text) : ResourceLocation.withDefaultNamespace(text);
    }

    private static Item item(String text) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id(text));
        return item.orElseThrow(() -> new IllegalArgumentException("no item " + text));
    }

    private static BlockState blockState(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("bad block state \"" + text + "\": " + e.getMessage());
        }
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
    }

    private enum Kind { SECTION, ENTITY }

    private static final class Link<T extends PonderElement> {
        private final String name;
        private final Kind kind;
        private final int tick;
        private ElementLink<T> link;
        private Selection selection;

        private Link(String name, Kind kind, int tick) {
            this.name = name;
            this.kind = kind;
            this.tick = tick;
        }

        void set(ElementLink<T> link) {
            this.link = link;
        }

        ElementLink<T> get() {
            if (this.link == null) throw new IllegalStateException("\"" + this.name + "\" is used before it is shown");
            return this.link;
        }
    }

    private <T extends PonderElement> Link<T> define(String name, Kind kind, int tick) {
        if (this.links.containsKey(name)) throw new IllegalArgumentException("\"" + name + "\" is defined twice");
        Link<T> link = new Link<>(name, kind, tick);
        this.links.put(name, link);
        return link;
    }

    private <T extends PonderElement> Link<T> link(String name, Kind kind) {
        Link<?> link = this.links.get(name);
        if (link == null) {
            throw new IllegalArgumentException("nothing is called \"" + name + "\" yet; give a show or spawn step \"as\": \"" + name + "\" first");
        }
        if (this.now < link.tick) {
            throw new IllegalArgumentException("\"" + name + "\" is used at " + this.now + ", before it appears at " + link.tick);
        }
        if (kind != null && link.kind != kind) {
            throw new IllegalArgumentException("\"" + name + "\" is " + (link.kind == Kind.SECTION ? "a section" : "an entity"));
        }
        return cast(link);
    }

    @SuppressWarnings("unchecked")
    private static <T extends PonderElement> Link<T> cast(Link<?> link) {
        return (Link<T>) link;
    }
}
