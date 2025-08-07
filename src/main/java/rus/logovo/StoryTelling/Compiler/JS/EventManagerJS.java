//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package rus.logovo.StoryTelling.Compiler.JS;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;

public class EventManagerJS {
    private static final Map<Integer, Function> handlers = new HashMap();
    private static final Map<Integer, ScheduledFuture<?>> tickTasks = new HashMap();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    public static String id = "evManager";

    public EventManagerJS(Context cx, Scriptable scope) {
        ScriptableObject.putProperty(scope, "evManager", this);
    }

    public static void reset() {
        tickTasks.values().forEach((task) -> task.cancel(false));
        tickTasks.clear();
        handlers.clear();
    }

    public void on(int id, String eventName, Function handler) {
        if ("tick".equals(eventName)) {
            handlers.put(id, handler);
        }

    }

    public void start(int id, Context cx, Scriptable scope) {
        this.stop(id);
        ScheduledFuture<?> task = this.scheduler.scheduleAtFixedRate(() -> {
            Function handler = (Function)handlers.get(id);
            if (handler != null) {
                Context enteredContext = Context.enter();

                try {
                    Scriptable eventData = enteredContext.newObject(scope);
                    handler.call(enteredContext, scope, scope, new Object[]{eventData});
                } finally {
                    Context.exit();
                }
            }

        }, 0L, 50L, TimeUnit.MILLISECONDS);
        tickTasks.put(id, task);
    }

    public void stop(int id) {
        ScheduledFuture<?> task = (ScheduledFuture)tickTasks.remove(id);
        if (task != null) {
            task.cancel(false);
        }

    }

    public Scriptable getHandler(final int id, final Context cx, Scriptable scope) {
        Scriptable wrapper = cx.newObject(scope);
        wrapper.put("start", wrapper, new BaseFunction() {
            public Object call(Context ctx, Scriptable scope, Scriptable thisObj, Object[] args) {
                EventManagerJS.this.start(id, cx, scope);
                return Undefined.instance;
            }
        });
        wrapper.put("stop", wrapper, new BaseFunction() {
            public Object call(Context ctx, Scriptable scope, Scriptable thisObj, Object[] args) {
                EventManagerJS.this.stop(id);
                return Undefined.instance;
            }
        });
        return wrapper;
    }

    public void shutdown() {
        tickTasks.values().forEach((task) -> task.cancel(false));
        this.scheduler.shutdown();
    }
}
