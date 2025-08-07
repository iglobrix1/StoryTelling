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

@EventBusSubscriber
public class SceneJS {
    public static final String id = "scene";
    private static final Queue<ScheduledAction> actionQueue = new LinkedList<>();
    private static boolean isRunning = false;
    private static boolean isSceneActionRunning = false;

    private final Context context;
    private final Scriptable scope;

    public SceneJS(Context context, Scriptable scope) {
        this.context = context;
        this.scope = scope;
    }

    public SceneJS time(Function callback, Object[] args) {
        int delaySeconds = (Integer)Context.jsToJava(args[0], Integer.class);
        int delayMillis = delaySeconds * 1000;

        new Thread(() -> {
            try {
                Thread.sleep(delayMillis);
                callback.call(this.context, this.scope, this.scope, new Object[0]);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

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

    public static class DelayedTask {
        private static final ConcurrentLinkedQueue<QueuedTask> tasks = new ConcurrentLinkedQueue<>();
        private static boolean isSimulating = false;

        public static void queue(int delayTicks, Runnable task) {
            tasks.add(new QueuedTask(delayTicks, task));
            if (!isSimulating) {
                simulateTicks();
            }
        }

        private static void simulateTicks() {
            isSimulating = true;
            new Thread(() -> {
                while (!tasks.isEmpty()) {
                    try {
                        Thread.sleep(50); // Примерно 1 тик Minecraft (20 тиков/сек)
                        for (QueuedTask task : tasks) {
                            if (--task.ticksLeft <= 0) {
                                task.task.run();
                                tasks.remove(task);
                                break;
                            }
                        }
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
                isSimulating = false;
            }).start();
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