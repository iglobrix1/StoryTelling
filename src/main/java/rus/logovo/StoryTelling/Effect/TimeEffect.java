package rus.logovo.StoryTelling.Effect;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib3.GeckoLib;

@EventBusSubscriber(modid = "storytelling")
public class TimeEffect extends MobEffect {
    public static final DeferredRegister<MobEffect> EFFECTS;
    public static final RegistryObject<MobEffect> TIME_EFFECT;

    public TimeEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }

    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance().getEffect() == TIME_EFFECT.get() && !event.getEntity().level.isClientSide) {
            GeckoLib.LOGGER.info("Time effect expired on server");
        }
    }

    @Override
    public boolean isInstantenous() {
        return false;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.hasEffect(TIME_EFFECT.get())) {
            int remainingTicks = mc.player.getEffect(TIME_EFFECT.get()).getDuration();
            int seconds = (remainingTicks + 19) / 20;
            String text = "Осталось: " + seconds + " сек";
            int xPos = 10;
            int yPos = 10;
            mc.font.draw(event.getPoseStack(), text, (float)xPos, (float)yPos, 0xFFFF0000);
        }
    }

    static {
        EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, "storytelling");
        TIME_EFFECT = EFFECTS.register("time_effect", () -> new TimeEffect(MobEffectCategory.NEUTRAL, 0));
    }
}