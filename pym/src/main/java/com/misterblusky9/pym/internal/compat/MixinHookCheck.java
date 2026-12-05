package com.misterblusky9.pym.internal.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class MixinHookCheck {
    private static final Logger LOG = LoggerFactory.getLogger("Pym");

    private MixinHookCheck() {}

    public static void warnMissing(String mod, String version, ClassNode target, IMixinInfo mixin) {
        for (MethodNode handler : mixin.getClassNode(0).methods) {
            AnnotationNode injector = injector(handler);
            if (injector == null) continue;
            String missing = missing(injector, target);
            if (missing == null) continue;
            LOG.warn("{} {} no longer has {} in {}, so {}.{} is off until it is updated",
                    mod, version, missing, target.name.replace('/', '.'), mixin.getName(), handler.name);
        }
    }

    private static AnnotationNode injector(MethodNode method) {
        for (List<AnnotationNode> annotations : Arrays.asList(method.visibleAnnotations, method.invisibleAnnotations)) {
            if (annotations == null) continue;
            for (AnnotationNode annotation : annotations) {
                if (annotation.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/")
                        || annotation.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) return annotation;
            }
        }
        return null;
    }

    private static String missing(AnnotationNode injector, ClassNode target) {
        List<MethodNode> methods = new ArrayList<>();
        List<?> selectors = list(value(injector, "method"));
        for (Object selector : selectors) {
            String text = (String) selector;
            if (text.indexOf('*') >= 0) return null;
            int paren = text.indexOf('(');
            String name = paren < 0 ? text : text.substring(0, paren);
            String desc = paren < 0 ? null : text.substring(paren);
            for (MethodNode method : target.methods) {
                if (method.name.equals(name) && (desc == null || method.desc.equals(desc))) methods.add(method);
            }
        }
        if (methods.isEmpty()) return "method " + selectors;

        List<AnnotationNode> ats = annotations(value(injector, "at"));
        if (!ats.isEmpty() && ats.stream().noneMatch(at -> invokes(at, methods))) {
            return "call " + ats.stream().map(at -> String.valueOf(value(at, "target"))).toList();
        }

        List<AnnotationNode> constants = annotations(value(injector, "constant"));
        if (!constants.isEmpty() && constants.stream().noneMatch(constant -> loads(constant, methods))) {
            return "constant " + constants.stream().map(constant -> String.valueOf(constant.values)).toList();
        }
        return null;
    }

    private static boolean invokes(AnnotationNode at, List<MethodNode> methods) {
        if (!"INVOKE".equals(value(at, "value"))) return true;
        Object target = value(at, "target");
        if (!(target instanceof String text)) return true;
        int owner = text.indexOf(';');
        int paren = text.indexOf('(');
        if (owner < 0 || paren < owner) return true;
        String name = text.substring(owner + 1, paren);
        String desc = text.substring(paren);
        for (MethodNode method : methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.name.equals(name) && call.desc.equals(desc)) return true;
            }
        }
        return false;
    }

    private static boolean loads(AnnotationNode constant, List<MethodNode> methods) {
        if (constant.values == null || constant.values.size() < 2) return true;
        String kind = (String) constant.values.get(0);
        Object wanted = constant.values.get(1);
        if (!List.of("intValue", "floatValue", "longValue", "doubleValue", "stringValue").contains(kind)) return true;
        for (MethodNode method : methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof LdcInsnNode ldc && wanted.equals(ldc.cst)) return true;
                if (!(wanted instanceof Integer value)) continue;
                if (insn instanceof IntInsnNode push && push.getOpcode() != Opcodes.NEWARRAY && push.operand == value) return true;
                int op = insn.getOpcode();
                if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5 && op - Opcodes.ICONST_0 == value) return true;
            }
        }
        return false;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values == null) return null;
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        }
        return null;
    }

    private static List<?> list(Object value) {
        if (value == null) return List.of();
        return value instanceof List<?> list ? list : List.of(value);
    }

    private static List<AnnotationNode> annotations(Object value) {
        List<AnnotationNode> out = new ArrayList<>();
        for (Object entry : list(value)) if (entry instanceof AnnotationNode node) out.add(node);
        return out;
    }
}
