//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package rus.logovo.StoryTelling.Compiler.JS.event;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSFunction;

public class TickEvent extends ScriptableObject {
    private long tickCount = 0L;
    private long timestamp = System.currentTimeMillis();

    public void jsConstructor() {
    }

    public String getClassName() {
        return "TickEvent";
    }

    public void update() {
        ++this.tickCount;
        this.timestamp = System.currentTimeMillis();
    }

    @JSFunction
    public long getTick() {
        return this.tickCount;
    }

    @JSFunction
    public long getTime() {
        return this.timestamp;
    }

    @JSFunction
    public double getDelta() {
        return 0.05;
    }
}
