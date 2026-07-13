package seashyne.shynecore.client.avatar;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.VarArgFunction;
import seashyne.shynecore.ShyneCore;
import seashyne.shynecore.client.state.ClientAnimationState;
import seashyne.shynecore.script.LuaSandbox;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class ClientLuaAvatarRuntime {
    private static final int LOAD_INSTRUCTION_LIMIT = 1_000_000;
    private static final int EVENT_INSTRUCTION_LIMIT = 200_000;
    private final AvatarState state;
    private final Path scriptPath;
    private Globals globals;
    private LuaSandbox.Budget instructionBudget;

    public ClientLuaAvatarRuntime(AvatarState state, Path scriptPath) {
        this.state = state;
        this.scriptPath = scriptPath;
    }

    public boolean load() {
        try {
            LuaSandbox.Environment environment = LuaSandbox.create();
            globals = environment.globals();
            instructionBudget = environment.budget();
            globals.set("AVATAR_ID", LuaValue.valueOf(state.avatarId()));
            installApi();
            instructionBudget.reset(LOAD_INSTRUCTION_LIMIT);
            loadBootstrap();
            instructionBudget.reset(LOAD_INSTRUCTION_LIMIT);
            globals.load(Files.readString(scriptPath), scriptPath.getFileName().toString()).call();
            return true;
        } catch (Exception e) {
            ShyneCore.LOGGER.error("[AvatarLua] Could not load {}: {}", scriptPath, e.getMessage(), e);
            return false;
        }
    }

    private void installApi() {
        globals.set("_avatar_state_get", new OneArgFunction() {
            @Override public LuaValue call(LuaValue arg) {
                Object value = state.vars().get(arg.tojstring());
                return value == null ? LuaValue.NIL : Coerce.toLua(value);
            }
        });
        globals.set("_avatar_state_set", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                state.vars().put(args.arg(1).tojstring(), Coerce.fromLua(args.arg(2)));
                state.markSnapshotDirty();
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_synced_get", new OneArgFunction() {
            @Override public LuaValue call(LuaValue arg) {
                Object value = state.syncedVars().get(arg.tojstring());
                return value == null ? LuaValue.NIL : Coerce.toLua(value);
            }
        });
        globals.set("_avatar_synced_set", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                state.syncedVars().put(args.arg(1).tojstring(), Coerce.fromLua(args.arg(2)));
                state.markSyncedDirty();
                state.markSnapshotDirty();
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_remote_synced_get", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                String playerId = args.arg(1).optjstring("");
                String key = args.arg(2).optjstring("");
                Object value = ClientAnimationState.getAvatarSyncedVar(playerId, key);
                return value == null ? LuaValue.NIL : Coerce.toLua(value);
            }
        });
        globals.set("_avatar_part_mutate", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                String path = args.arg(1).tojstring();
                String op = args.arg(2).tojstring();
                if ("reset".equals(op)) {
                    state.parts().remove(state.resolvePath(path));
                    state.markSnapshotDirty();
                    return LuaValue.NIL;
                }
                AvatarPartState part = state.getPart(path);
                switch (op) {
                    case "visible" -> part.setVisible(args.arg(3).toboolean());
                    case "rot" -> part.setRotation((float) args.arg(3).todouble(), (float) args.arg(4).todouble(), (float) args.arg(5).todouble());
                    case "pos" -> part.setPosition((float) args.arg(3).todouble(), (float) args.arg(4).todouble(), (float) args.arg(5).todouble());
                    case "scale" -> part.setScale((float) args.arg(3).todouble(), (float) args.arg(4).todouble(), (float) args.arg(5).todouble());
                }
                state.markSnapshotDirty();
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_vanilla_visible", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                state.vanillaVisibility().put(args.arg(1).tojstring(), args.arg(2).toboolean());
                state.markSnapshotDirty();
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_anim_play", new OneArgFunction() {
            @Override public LuaValue call(LuaValue arg) {
                AvatarRuntime.playAnimation(arg.tojstring());
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_anim_stop", new OneArgFunction() {
            @Override public LuaValue call(LuaValue arg) {
                AvatarRuntime.stopAnimation();
                return LuaValue.NIL;
            }
        });

globals.set("_avatar_camera_set", new VarArgFunction() {
    @Override public Varargs invoke(Varargs args) {
        String key = args.arg(1).optjstring("");
        boolean value = args.arg(2).optboolean(false);
        switch (key) {
            case "local_only" -> state.setLocalCameraOnly(value);
            case "first_person_masking" -> state.setFirstPersonMasking(value);
            case "hide_head_in_first_person" -> state.setHideHeadInFirstPerson(value);
        }
        return LuaValue.NIL;
    }
});
globals.set("_avatar_texture_sync", new OneArgFunction() {
    @Override public LuaValue call(LuaValue arg) {
        state.setTextureSyncMode(arg.optjstring("manifest"));
        return LuaValue.NIL;
    }
});
globals.set("_avatar_schema_set", new OneArgFunction() {
    @Override public LuaValue call(LuaValue arg) {
        state.setSyncedSchemaPath(arg.optjstring(""));
        return LuaValue.NIL;
    }
});
globals.set("_avatar_schema_validate", new VarArgFunction() {
    @Override public Varargs invoke(Varargs args) {
        String key = args.arg(1).optjstring("");
        LuaValue value = args.arg(2);
        Object decoded = Coerce.fromLua(value);
        boolean valid = key != null && !key.isBlank() && decoded != null;
        return LuaValue.valueOf(valid);
    }
});

        globals.set("_avatar_action_add", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                String id = args.arg(1).optjstring("");
                String title = args.arg(2).optjstring(id);
                String description = args.arg(3).optjstring("");
                String page = args.arg(4).optjstring("main");
                boolean localOnly = args.arg(5).optboolean(false);
                boolean closeOnUse = args.arg(6).optboolean(true);
                LuaValue cb = args.arg(7);
                state.registerAction(new AvatarAction(id, title, description, page, localOnly, closeOnUse, () -> {
                    try {
                        instructionBudget.reset(EVENT_INSTRUCTION_LIMIT);
                        if (cb.isfunction()) cb.call();
                    } catch (Exception e) { ShyneCore.LOGGER.error("[AvatarLua] action failed: {}", e.getMessage(), e); }
                }));
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_sync_policy", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                String op = args.arg(1).optjstring("");
                String key = args.arg(2).optjstring("");
                boolean value = args.arg(3).optboolean(true);
                switch (op) {
                    case "remote_snapshot" -> state.syncPolicy().setAllowRemoteSnapshot(value);
                    case "remote_vars" -> state.syncPolicy().setAllowRemoteVars(value);
                    case "allow_var" -> state.syncPolicy().allowSyncedVar(key);
                    case "local_only_part" -> state.syncPolicy().setLocalOnlyPart(key, value);
                    case "local_only_vanilla" -> state.syncPolicy().setLocalOnlyVanillaPart(key, value);
                }
                state.markSnapshotDirty();
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_emote_register", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                String id = args.arg(1).optjstring("");
                String animation = args.arg(2).optjstring("");
                String title = args.arg(3).optjstring(id);
                String description = args.arg(4).optjstring("");
                String page = args.arg(5).optjstring("emotes");
                boolean loop = args.arg(6).optboolean(false);
                boolean localOnly = args.arg(7).optboolean(false);
                boolean closeOnUse = args.arg(8).optboolean(true);
                state.registerEmote(new AvatarEmoteDefinition(id, animation, title, description, page, loop, localOnly, closeOnUse));
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_emote_play", new OneArgFunction() {
            @Override public LuaValue call(LuaValue arg) {
                return LuaValue.valueOf(AvatarRuntime.playEmote(arg.optjstring("")));
            }
        });
        globals.set("_avatar_graph_bind", new VarArgFunction() {
            @Override public Varargs invoke(Varargs args) {
                state.animationGraph().bind(args.arg(1).optjstring(""), args.arg(2).optjstring(""));
                return LuaValue.NIL;
            }
        });
        globals.set("_avatar_graph_trigger", new OneArgFunction() {
            @Override public LuaValue call(LuaValue arg) {
                return LuaValue.valueOf(AvatarRuntime.triggerAnimationGraph(arg.optjstring("")));
            }
        });
    }

    private void loadBootstrap() {
        try (InputStream in = getClass().getResourceAsStream("/shyne_runtime/lua/shyne_avatar.lua")) {
            if (in == null) return;
            String source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            globals.load(source, "shyne_avatar.lua").call();
        } catch (Exception e) {
            ShyneCore.LOGGER.error("[AvatarLua] bootstrap failed: {}", e.getMessage(), e);
        }
    }

    public void entityInit(net.minecraft.client.Minecraft client) { callEvent("ENTITY_INIT"); }
    public void tick(net.minecraft.client.Minecraft client) { callEvent("TICK"); }
    public void render() { callEvent("RENDER"); }

    private void callEvent(String key) {
        if (globals == null) return;
        try {
            LuaValue events = globals.get("events");
            if (events.istable()) {
                LuaValue fn = events.get(key);
                if (fn.isfunction()) {
                    instructionBudget.reset(EVENT_INSTRUCTION_LIMIT);
                    fn.call();
                }
            }
        } catch (Exception e) {
            ShyneCore.LOGGER.error("[AvatarLua] event {} failed: {}", key, e.getMessage(), e);
        }
    }

    private static final class Coerce {
        static LuaValue toLua(Object value) {
            if (value == null) return LuaValue.NIL;
            if (value instanceof Boolean b) return LuaValue.valueOf(b);
            if (value instanceof Number n) return LuaValue.valueOf(n.doubleValue());
            if (value instanceof String s) return LuaValue.valueOf(s);
            if (value instanceof Map<?, ?> map) {
                LuaTable table = new LuaTable();
                for (Map.Entry<?, ?> entry : map.entrySet()) table.set(String.valueOf(entry.getKey()), toLua(entry.getValue()));
                return table;
            }
            if (value instanceof List<?> list) {
                LuaTable table = new LuaTable();
                for (int i = 0; i < list.size(); i++) table.set(i + 1, toLua(list.get(i)));
                return table;
            }
            return LuaValue.valueOf(String.valueOf(value));
        }

        static Object fromLua(LuaValue value) {
            if (value.isboolean()) return value.toboolean();
            if (value.isnumber()) return value.todouble();
            if (value.isstring()) return value.tojstring();
            if (value.isnil()) return null;
            if (value.istable()) {
                LuaTable table = (LuaTable) value;
                List<Object> array = new ArrayList<>();
                Map<String, Object> map = new LinkedHashMap<>();
                boolean arrayLike = true;
                Varargs next = LuaValue.NIL;
                while (true) {
                    next = table.next(next.arg1());
                    LuaValue key = next.arg1();
                    if (key.isnil()) break;
                    LuaValue val = next.arg(2);
                    if (arrayLike && key.isinttype()) {
                        int idx = key.toint();
                        while (array.size() < idx) array.add(null);
                        array.set(idx - 1, fromLua(val));
                    } else {
                        arrayLike = false;
                        map.put(key.tojstring(), fromLua(val));
                    }
                }
                if (arrayLike && !array.isEmpty()) return array;
                if (!array.isEmpty()) {
                    for (int i = 0; i < array.size(); i++) map.put(String.valueOf(i + 1), array.get(i));
                }
                return map;
            }
            return value.tojstring();
        }
    }
}
