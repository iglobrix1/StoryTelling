package rus.logovo.StoryTelling.Compiler;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.mozilla.javascript.*;
import rus.logovo.StoryTelling.Compiler.JS.*;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
import rus.logovo.StoryTelling.Overlay.BlackOverlay;
import rus.logovo.StoryTelling.StoryTelling;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static rus.logovo.StoryTelling.StoryTelling.serverPlayer;

public class RhinoLauncher {
    private static final String MODULES_DIR = "saves/" + serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling/module/";
    private static final Class<?>[] API_CLASSES = {
            PlayerJS.class,
            SceneJS.class,
            NpcJS.class,
            ApiJS.class,
            CameraJS.class,
            QuestJS.class,
            EventManagerJS.class,
            RestJS.class,
            ScreenJS.class,
            AutomobilityJS.class,
            OverlayJS.class,
            ParticleJS.class,
            SoundJS.class,
            TimeJS.class
    };
    public static void removeAllCows() {
        if (serverPlayer == null || serverPlayer.level == null) return;

        serverPlayer.level.getEntitiesOfClass(NPCEntity.class,
                        new AABB(-30000000, -256, -30000000, 30000000, 256, 30000000))
                .forEach(cow -> cow.discard());
    }
    public static void main(String relativePath) throws Exception {
        removeAllCows();
        BlackOverlay.setEnabled(false);
        BlackOverlay.setTitle(Component.empty());
        BlackOverlay.setName(Component.empty());
        BlackOverlay.setTitleColor(-1);
        BlackOverlay.setNameColor(-1);
        BlackOverlay.setTextScale(1.0f);
        BlackOverlay.setVerticalOffset(0);

        NpcJS.reset();
        EventManagerJS.reset();
        SceneJS.reset();
        CameraJS.reset();
        Context context = Context.enter();
        context.setOptimizationLevel(-1);

        try {
            ScriptableObject scope = context.initStandardObjects();
            initializeCoreComponents(context, scope);
            setupEntityClass(context, scope);
            loadScript(relativePath, context, scope);
        } finally {
            Context.exit();
        }
    }
    public static void initializeCoreComponents(Context context, ScriptableObject scope) throws Exception {
        setupScreenAccessor(context, scope);
        setupNpcAccessor(context, scope);
        setupModuleSystem(context, scope);

        for (Class<?> clazz : API_CLASSES) {
            bindApiClass(clazz, scope, context);
        }
    }

    public static void setupEntityClass(Context context, ScriptableObject scope) {
        ScriptableObject entityClass = (ScriptableObject) context.newObject(scope);

        entityClass.put("npc", entityClass, new BaseFunction() {
            @Override
            public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
                try {
                    int id = args.length > 0 && args[0] instanceof Number ?
                            ((Number)args[0]).intValue() :
                            NpcJS.getAllNpcs().stream()
                                    .mapToInt(n -> n.npcId)
                                    .max()
                                    .orElse(0) + 1;

                    String name = args.length > 1 && args[1] instanceof String ?
                            (String)args[1] :
                            "NPC_" + id;

                    double x = args.length > 2 && args[2] instanceof Number ?
                            ((Number)args[2]).doubleValue() :
                            (serverPlayer != null ? serverPlayer.getX() : 0);

                    double y = args.length > 3 && args[3] instanceof Number ?
                            ((Number)args[3]).doubleValue() :
                            (serverPlayer != null ? serverPlayer.getY() : 0);

                    double z = args.length > 4 && args[4] instanceof Number ?
                            ((Number)args[4]).doubleValue() :
                            (serverPlayer != null ? serverPlayer.getZ() : 0);

                    Object resources = args.length > 5 ? args[5] : null;

                    // Получаем параметры атрибутов (здоровье, урон, скорость, радиус следования)
                    double health = args.length > 6 && args[6] instanceof Number ?
                            ((Number)args[6]).doubleValue() : 20.0;
                    double attackDamage = args.length > 7 && args[7] instanceof Number ?
                            ((Number)args[7]).doubleValue() : 0.3;
                    double movementSpeed = args.length > 8 && args[8] instanceof Number ?
                            ((Number)args[8]).doubleValue() : 0.3;
                    double followRange = args.length > 9 && args[9] instanceof Number ?
                            ((Number)args[9]).doubleValue() : 16.0;

                    NpcJS npc = new NpcJS();
                    npc.jsConstructor(id, name, x, y, z, resources, health, attackDamage, movementSpeed, followRange);
                    return createNpcProxy(cx, scope, npc);
                } catch (Exception e) {
                    e.printStackTrace();
                    return null;
                }
            }
        });

        scope.put("Entity", scope, entityClass);
    }

    private static void setupScreenAccessor(Context context, ScriptableObject scope) {
        scope.put("getScreen", scope, new BaseFunction() {
            @Override
            public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
                if (args.length >= 1 && args[0] instanceof Number) {
                    return ScreenJS.getScreen(((Number)args[0]).intValue(), cx, scope);
                }
                return null;
            }
        });
    }

    private static void setupNpcAccessor(Context context, ScriptableObject scope) {
        ScriptableObject.putProperty(scope, "getNpc", new BaseFunction() {
            @Override
            public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
                if (args.length == 0 || !(args[0] instanceof Number)) {
                    return null;
                }

                NpcJS npc = NpcJS.getNpcById(((Number)args[0]).intValue());
                return npc != null ? createNpcProxy(cx, scope, npc) : null;
            }
        });
    }

    private static Scriptable createNpcProxy(Context cx, Scriptable scope, final NpcJS npc) {
        Scriptable proxy = cx.newObject(scope);

        // Basic operations
        addProxyFunction(proxy, "say", args -> {
            if (args.length > 0 && args[0] instanceof String) {
                npc.say((String)args[0]);
            }
            return null;
        });
        addProxyFunction(proxy, "setHeal", args -> {
            if (args.length > 0 && args[0] instanceof Number) {
                npc.setHeal(((Number)args[0]).doubleValue());
            }
            return null;
        });

        addProxyFunction(proxy, "getHeal", args -> {
            return npc.getEntity() != null ?
                    ((NPCEntity)npc.getEntity()).getHealth() :
                    0.0;
        });
        addProxyFunction(proxy, "setName", args -> {
            if (args.length > 0 && args[0] instanceof String) {
                npc.setName((String)args[0]);
            }
            return null;
        });

        addProxyFunction(proxy, "getName", args -> {
            return npc.getName();
        });
        addProxyFunction(proxy, "kill", args -> {
            npc.kill();
            return null;
        });

        // Position and movement
        addProxyFunction(proxy, "getX", args -> npc.getX());
        addProxyFunction(proxy, "getY", args -> npc.getY());
        addProxyFunction(proxy, "getZ", args -> npc.getZ());

        addProxyFunction(proxy, "moveStop", args -> {
            npc.moveStop();
            return null;
        });

        addProxyFunction(proxy, "moveTo", args -> {
            if (args.length == 4) {
                npc.moveTo(
                        ((Number)args[0]).doubleValue(),
                        ((Number)args[1]).doubleValue(),
                        ((Number)args[2]).doubleValue(),
                        ((Number)args[3]).doubleValue()
                );
            }
            return null;
        });

        addProxyFunction(proxy, "teleport", args -> {
            if (args.length == 3) {
                npc.teleport(
                        ((Number)args[0]).doubleValue(),
                        ((Number)args[1]).doubleValue(),
                        ((Number)args[2]).doubleValue()
                );
            }
            return null;
        });

        // Visuals and animation
        addProxyFunction(proxy, "setTexture", args -> {
            if (args.length == 1) {
                npc.setTexture(args[0] != null ? args[0].toString() : "");
            }
            return null;
        });

        addProxyFunction(proxy, "setGeo", args -> {
            if (args.length == 1) {
                npc.setGeo(args[0] != null ? args[0].toString() : "");
            }
            return null;
        });

        addProxyFunction(proxy, "playAnim", args -> {
            if (args.length == 1) {
                npc.playAnim(args[0] != null ? args[0].toString() : "");
            }
            return null;
        });

        addProxyFunction(proxy, "stopAnim", args -> {
            npc.stopAnim();
            return null;
        });

        addProxyFunction(proxy, "addCircleTrigger", args -> {
            if (args.length >= 3 && args[0] instanceof Number &&
                    args[1] instanceof Number && args[2] instanceof Function) {

                // Сохраняем текущий контекст и scope
                Context currentCx = Context.getCurrentContext();
                Scriptable currentScope = scope;

                UUID[] triggerIdHolder = new UUID[1];
                triggerIdHolder[0] = npc.addCircleTrigger(
                        ((Number)args[0]).doubleValue(),
                        ((Number)args[1]).intValue(),
                        () -> {
                            // Восстанавливаем контекст при вызове
                            Context.enter(currentCx);
                            try {
                                ((Function)args[2]).call(
                                        currentCx,
                                        currentScope,
                                        currentScope,
                                        new Object[]{triggerIdHolder[0].toString()}
                                );
                            } finally {
                                Context.exit();
                            }
                        }
                );
                return triggerIdHolder[0].toString();
            }
            return null;
        });

        addProxyFunction(proxy, "deleteCircleTrigger", args -> {
            if (args.length >= 1 && args[0] instanceof String) {
                npc.deleteCircleTrigger(UUID.fromString((String)args[0]));
            }
            return null;
        });

        addProxyFunction(proxy, "event", args -> {
            if (args.length >= 2 && args[0] instanceof String && args[1] instanceof Function) {
                // Сохраняем текущий контекст и scope
                Context currentCx = Context.getCurrentContext();
                Scriptable currentScope = scope;

                npc.on((String)args[0], () -> {
                    // Восстанавливаем контекст при вызове
                    Context.enter(currentCx);
                    try {
                        ((Function)args[1]).call(
                                currentCx,
                                currentScope,
                                currentScope,
                                new Object[0]
                        );
                    } finally {
                        Context.exit();
                    }
                });
            }
            return null;
        });

        addProxyFunction(proxy, "removeEvent", args -> {
            if (args.length >= 1 && args[0] instanceof String) {
                npc.removeEvent((String)args[0]);
            }
            return null;
        });

        addProxyFunction(proxy, "checkPlayerBackAtNpc", args -> {
            PlayerJS player = PlayerJS.getPlayerJs();
            if (player == null) return null;

            double npcX = npc.getX();
            double npcZ = npc.getZ();
            double playerX = player.getX();
            double playerZ = player.getZ();
            double yaw = Math.toRadians(player.getRotationYaw());

            double dx = npcX - playerX;
            double dz = npcZ - playerZ;
            double lookX = Math.sin(-yaw);
            double lookZ = Math.cos(-yaw);
            double dot = lookX * dx + lookZ * dz;

            if (dot < 0.0) {
                npc.delete();
                return true;
            }
            return false;
        });

        addProxyFunction(proxy, "delete", args -> {
            npc.delete();
            return null;
        });

        addProxyFunction(proxy, "getEntity", args -> npc.getEntity());

        addProxyFunction(proxy, "lookAtPosition", args -> {
            if (args.length == 4) {
                npc.lookAtPosition(
                        ((Number)args[0]).doubleValue(),
                        ((Number)args[1]).doubleValue(),
                        ((Number)args[2]).doubleValue(),
                        ((Number)args[3]).doubleValue()
                );
            }
            return null;
        });

        return proxy;
    }

    private static void addProxyFunction(Scriptable proxy, String name, FunctionHandler handler) {
        proxy.put(name, proxy, new BaseFunction() {
            @Override
            public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
                return handler.handle(args);
            }
        });
    }

    private interface FunctionHandler {
        Object handle(Object[] args);
    }

    private static void setupModuleSystem(Context context, ScriptableObject scope) {
        ScriptableObject.putProperty(scope, "require", new BaseFunction() {
            private final Map<String, Scriptable> moduleCache = new HashMap<>();
            private final Map<String, String> modulePaths = new HashMap<>();

            @Override
            public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
                if (args.length == 0 || !(args[0] instanceof String)) {
                    throw Context.reportRuntimeError("Module name must be a string");
                }

                String moduleName = (String) args[0];

                // Проверка кэша
                if (moduleCache.containsKey(moduleName)) {
                    return moduleCache.get(moduleName);
                }

                try {
                    // Определяем путь к модулю
                    String modulePath;
                    if (modulePaths.containsKey(moduleName)) {
                        modulePath = modulePaths.get(moduleName);
                    } else {
                        modulePath = MODULES_DIR + moduleName + ".js";
                        modulePaths.put(moduleName, modulePath);
                    }

                    // Читаем содержимое файла
                    String jsCode = new String(Files.readAllBytes(Paths.get(modulePath)), StandardCharsets.UTF_8);

                    // Создаем новую область видимости для модуля
                    Scriptable moduleScope = cx.newObject(scope);
                    moduleScope.setPrototype(scope);
                    moduleScope.put("module", moduleScope, moduleScope);

                    // Создаем объект exports
                    Scriptable exports = cx.newObject(moduleScope);
                    moduleScope.put("exports", moduleScope, exports);

                    // Выполняем код модуля
                    cx.evaluateString(moduleScope, jsCode, moduleName, 1, null);

                    // Если exports был переопределен, используем его
                    Object exportsObj = moduleScope.get("exports", moduleScope);
                    if (exportsObj instanceof Scriptable) {
                        moduleCache.put(moduleName, (Scriptable) exportsObj);
                        return exportsObj;
                    }

                    moduleCache.put(moduleName, exports);
                    return exports;
                } catch (Exception e) {
                    throw Context.reportRuntimeError("Failed to load module '" + moduleName + "': " + e.getMessage());
                }
            }
        });
    }

    private static void bindApiClass(Class<?> clazz, Scriptable scope, Context context) throws Exception {
        String id;
        try {
            Field idField = clazz.getDeclaredField("id");
            id = (String) idField.get(null);
        } catch (Exception e) {

            Minecraft.getInstance().player.sendSystemMessage(Component.literal(ChatFormatting.RED + "Class " + clazz.getName() + " doesn't have static 'id' field"));
            return;
        }

        Object instance;
        if (Scriptable.class.isAssignableFrom(clazz)) {
            ScriptableObject.defineClass(scope, (Class<? extends Scriptable>) clazz, false, false);
            return;
        } else {
            try {
                Constructor<?> constructor = clazz.getConstructor(Context.class, Scriptable.class);
                instance = constructor.newInstance(context, scope);
            } catch (NoSuchMethodException e) {
                instance = clazz.getDeclaredConstructor().newInstance();
            }
        }

        if (clazz.equals(EventManagerJS.class)) {
            setupEventManagerAccessor((EventManagerJS) instance, scope);
        }

        ScriptableObject.putProperty(scope, id, Context.javaToJS(instance, scope));
    }

    private static void setupEventManagerAccessor(final EventManagerJS emInstance, Scriptable scope) {
        ScriptableObject.putProperty(scope, "getEvManager", new BaseFunction() {
            @Override
            public Object call(Context ctx, Scriptable scope, Scriptable thisObj, Object[] args) {
                if (args.length >= 1 && args[0] instanceof Number) {
                    return emInstance.getHandler(((Number)args[0]).intValue(), ctx, scope);
                }
                return Undefined.instance;
            }
        });
    }

    private static void loadScript(String relativePath, Context context, Scriptable scope) throws Exception {
        String jsCode = new String(Files.readAllBytes(Paths.get("saves/" + serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling/" + relativePath)));
        context.evaluateString(scope, jsCode, "saves/" + serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling/" + relativePath, 1, null);
    }
}