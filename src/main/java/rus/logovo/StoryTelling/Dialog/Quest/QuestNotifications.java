package rus.logovo.StoryTelling.Dialog.Quest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class QuestNotifications {
    public static void showAcceptNotification(Quest quest) {
        Minecraft.getInstance().getToasts().addToast(
                new SystemToast(
                        SystemToastIds.PERIODIC_NOTIFICATION,
                        Component.literal("Квест принят!"),
                        Component.literal(quest.getTitle())
                )
        );
    }

    public static void showCompletionNotification(Quest quest) {
        ToastComponent toasts = Minecraft.getInstance().getToasts();
        SystemToastIds toastType = SystemToastIds.PERIODIC_NOTIFICATION;
        MutableComponent title = Component.literal("Квест выполнен!");
        String questTitle = quest.getTitle();
        toasts.addToast(
                new SystemToast(
                        toastType,
                        title,
                        Component.literal(questTitle + " - Награда: " + QuestManager.getItemDisplayName(quest.getReward()))
                ));
    }

    public static void showFailureNotification(Quest quest) {
        Minecraft.getInstance().getToasts().addToast(
                new SystemToast(
                        SystemToastIds.PERIODIC_NOTIFICATION,
                        Component.literal("Квест провален!"),
                        Component.literal(quest.getTitle())
                )
        );
    }
}