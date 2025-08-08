package rus.logovo.StoryTelling.Compiler.JS;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;

public class SceneJS {
    public static String id = "scene";
    private static final Queue<ScheduledAction> actionQueue = new LinkedList<>();
    private static boolean isRunning = false;
    private final Context context;
    private final Scriptable scope;
    private static boolean isSceneActionRunning = false;

    public SceneJS(Context context, Scriptable scope) {
        this.context = context;
        this.scope = scope;
    }

    public SceneJS time(Function callback, Object[] args) {
        int delaySeconds = (Integer) Context.jsToJava(args[0], Integer.class);
        int delayTicks = delaySeconds * 20;

        actionQueue.add(new ScheduledAction(delayTicks, () -> {
            try {
                isSceneActionRunning = true;
                callback.call(this.context, this.scope, this.scope, new Object[0]);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                isSceneActionRunning = false;
                this.runNext();
            }
        }));

        if (!isRunning) {
            isRunning = true;
            this.runNext();
        }

        return this;
    }

    public static void reset() {
        actionQueue.clear();
        isRunning = false;
        isSceneActionRunning = false;
        DelayedTask.tasks.clear();
    }

    private void runNext() {
        if (!isSceneActionRunning && !actionQueue.isEmpty()) {
            ScheduledAction next = actionQueue.peek();
            DelayedTask.queue(next.delayTicks, () -> {
                ScheduledAction action = actionQueue.poll();
                if (action != null) {
                    action.action.run();
                }
            });
        } else if (actionQueue.isEmpty()) {
            isRunning = false;
        }
    }

    private static class ScheduledAction {
        final int delayTicks;
        final Runnable action;

        ScheduledAction(int delayTicks, Runnable action) {
            this.delayTicks = delayTicks;
            this.action = action;
        }
    }

    @EventBusSubscriber
    public static class DelayedTask {
        static final ConcurrentLinkedQueue<QueuedTask> tasks = new ConcurrentLinkedQueue<>();

        public static void queue(int delayTicks, Runnable task) {
            tasks.add(new QueuedTask(delayTicks, task));
        }

        public static void clear() {
            tasks.clear();
        }

        @SubscribeEvent
        public static void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == Phase.END) {
                for (QueuedTask task : tasks) {
                    task.ticksLeft--;
                    if (task.ticksLeft <= 0) {
                        task.task.run();
                        tasks.remove(task);
                        break;
                    }
                }
            }
        }

        private static class QueuedTask {
            int ticksLeft;
            final Runnable task;

            QueuedTask(int ticksLeft, Runnable task) {
                this.ticksLeft = ticksLeft;
                this.task = task;
            }
        }
    }
}