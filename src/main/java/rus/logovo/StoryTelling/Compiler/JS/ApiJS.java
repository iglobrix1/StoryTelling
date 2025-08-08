package rus.logovo.StoryTelling.Compiler.JS;

import journeymap.client.api.util.UIState;
import journeymap.client.data.WorldData;
import journeymap.client.ui.component.JmUI;
import journeymap.common.Journeymap;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import rus.logovo.StoryTelling.StoryTelling;
import rus.logovo.StoryTelling.Compiler.RhinoLauncher;

public class ApiJS {
    private static BlockPos protectedAreaMin = null;
    private static BlockPos protectedAreaMax = null;
    private static boolean protectionEnabled = true;
    public static String id = "api";
    private static boolean disableParticles = true;

    public static void setDisableParticles(boolean disable) {
        disableParticles = disable;
    }

    public static boolean shouldDisableParticles() {
        return disableParticles;
    }

    public static void setProtectedArea(int x1, int y1, int z1, int x2, int y2, int z2) {
        protectedAreaMin = new BlockPos(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2));
        protectedAreaMax = new BlockPos(Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
        protectionEnabled = true;
    }

    public static boolean isInProtectedArea(BlockPos pos) {
        if (protectionEnabled && protectedAreaMin != null && protectedAreaMax != null) {
            return pos.getX() >= protectedAreaMin.getX() && pos.getX() <= protectedAreaMax.getX() &&
                    pos.getY() >= protectedAreaMin.getY() && pos.getY() <= protectedAreaMax.getY() &&
                    pos.getZ() >= protectedAreaMin.getZ() && pos.getZ() <= protectedAreaMax.getZ();
        } else {
            return false;
        }
    }

    public static void delete() {
        protectedAreaMin = null;
        protectedAreaMax = null;
    }

    public static void createExplosion(double x, double y, double z) {
        if (!isInProtectedArea(new BlockPos(x, y, z))) {
            createExplosion(new BlockPos(x, y, z));
        }
    }

    public static void executeCommand(String command) {
        try {
            if (StoryTelling.serverPlayer == null) {
                throw new IllegalStateException("Игрок не инцелизирован");
            }

            StoryTelling.serverPlayer.getLevel().getServer().getCommands().performPrefixedCommand(
                    new CommandSourceStack(CommandSource.NULL,
                            StoryTelling.serverPlayer.position(),
                            StoryTelling.serverPlayer.getRotationVector(),
                            StoryTelling.serverPlayer.level instanceof ServerLevel ? (ServerLevel)StoryTelling.serverPlayer.level : null,
                            4,
                            StoryTelling.serverPlayer.getName().getString(),
                            StoryTelling.serverPlayer.getDisplayName(),
                            StoryTelling.serverPlayer.level.getServer(),
                            StoryTelling.serverPlayer),
                    command);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public String getWorldName() {
        return StoryTelling.serverPlayer.level.getServer().getWorldData().getLevelName();
    }
    public static String getTime() {
        if (StoryTelling.serverPlayer != null && StoryTelling.serverPlayer.level != null) {
            String fullTime = WorldData.getGameTime();
            return fullTime != null ? fullTime.split(" ")[0] : "00:00";
        } else {
            return "00:00";
        }
    }
    public void setBlock(String blockId, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!isInProtectedArea(pos)) {
            ResourceLocation location = new ResourceLocation(blockId);
            Block block = ForgeRegistries.BLOCKS.getValue(location);
            if (block != null && !block.defaultBlockState().isAir()) {
                Level level = StoryTelling.serverPlayer.level;
                level.setBlock(pos, block.defaultBlockState(), 3);
            } else {
                throw new IllegalArgumentException("Блок не найден: " + blockId);
            }
        }
    }

    public void executeStory(String story) throws Exception {
        RhinoLauncher.main(story);
    }

    public static void createExplosion(Scriptable posObj) {
        Object lengthObj = ScriptableObject.getProperty(posObj, "length");
        double x;
        double y;
        double z;
        if (lengthObj instanceof Number) {
            int length = ((Number)lengthObj).intValue();
            if (length < 3) {
                throw new IllegalArgumentException("Массив должен содержать минимум 3 элемента");
            }

            x = Context.toNumber(ScriptableObject.getProperty(posObj, "0"));
            y = Context.toNumber(ScriptableObject.getProperty(posObj, "1"));
            z = Context.toNumber(ScriptableObject.getProperty(posObj, "2"));
        } else {
            x = Context.toNumber(ScriptableObject.getProperty(posObj, "x"));
            y = Context.toNumber(ScriptableObject.getProperty(posObj, "y"));
            z = Context.toNumber(ScriptableObject.getProperty(posObj, "z"));
        }

        if (!isInProtectedArea(new BlockPos(x, y, z))) {
            createExplosion(new BlockPos(x, y, z));
        }
    }

    public void toggleDoor(int x, int y, int z) {
        if (StoryTelling.serverPlayer != null) {
            if (StoryTelling.serverPlayer.level instanceof ServerLevel) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!isInProtectedArea(pos)) {
                    ServerLevel level = (ServerLevel)StoryTelling.serverPlayer.level;
                    BlockState state = level.getBlockState(pos);
                    if (!(state.getBlock() instanceof DoorBlock)) {
                        pos = new BlockPos(x, y - 1, z);
                        if (isInProtectedArea(pos)) {
                            return;
                        }

                        state = level.getBlockState(pos);
                        if (!(state.getBlock() instanceof DoorBlock)) {
                            StoryTelling.serverPlayer.displayClientMessage(Component.literal("Блок не является дверью"), false);
                            return;
                        }
                    }

                    boolean isOpen = state.getValue(DoorBlock.OPEN);
                    state = state.setValue(DoorBlock.OPEN, !isOpen);
                    level.setBlock(pos, state, 10);
                    BlockPos otherPos = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
                    if (!isInProtectedArea(otherPos)) {
                        BlockState otherState = level.getBlockState(otherPos);
                        if (otherState.getBlock() instanceof DoorBlock) {
                            otherState = otherState.setValue(DoorBlock.OPEN, !isOpen);
                            level.setBlock(otherPos, otherState, 10);
                        }
                    }

                    SoundSource soundCategory = SoundSource.BLOCKS;
                    level.playSound(null, pos, isOpen ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_OPEN,
                            soundCategory, 1.0F, level.random.nextFloat() * 0.1F + 0.9F);
                }
            }
        }
    }

    public void test() {
        System.out.println("T");
    }
    public void createItem(String itemId, double x, double y, double z, boolean canPickup) {
        if (StoryTelling.serverPlayer != null && !StoryTelling.serverPlayer.level.isClientSide()) {
            ResourceLocation location = new ResourceLocation(itemId);
            ItemStack itemStack = new ItemStack(ForgeRegistries.ITEMS.getValue(location));
            if (itemStack.isEmpty()) {
                throw new IllegalArgumentException("Item not found: " + itemId);
            } else {
                ServerLevel level = (ServerLevel)StoryTelling.serverPlayer.level;
                ItemEntity itemEntity = new ItemEntity(level, x, y, z, itemStack);
                itemEntity.setDefaultPickUpDelay();
                itemEntity.getPersistentData().putBoolean("StoryTelling.PickupAllowed", canPickup);
                level.addFreshEntity(itemEntity);
            }
        }
    }

    private static void createExplosion(BlockPos center) {
        if (!StoryTelling.serverPlayer.level.isClientSide()) {
            if (!isInProtectedArea(center)) {
                float explosionRadius = 5.0F;
                Level level = StoryTelling.serverPlayer.level;

                for(int x = (int)(center.getX() - explosionRadius); x <= center.getX() + explosionRadius; ++x) {
                    for(int y = (int)(center.getY() - explosionRadius); y <= center.getY() + explosionRadius; ++y) {
                        for(int z = (int)(center.getZ() - explosionRadius); z <= center.getZ() + explosionRadius; ++z) {
                            BlockPos pos = new BlockPos(x, y, z);
                            if (!isInProtectedArea(pos)) {
                                double distance = Math.sqrt(pos.distSqr(center));
                                if (distance <= explosionRadius) {
                                    BlockState state = level.getBlockState(pos);
                                    if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F) {
                                        FallingBlockEntity fallingBlock = FallingBlockEntity.fall(level, pos, state);
                                        Vec3 direction = (new Vec3(pos.getX() - center.getX(),
                                                pos.getY() - center.getY(),
                                                pos.getZ() - center.getZ())).normalize();
                                        double speedFactor = 1.5 * (1.0 - distance / explosionRadius);
                                        double randX = (level.random.nextDouble() - 0.5) * 0.7;
                                        double randY = level.random.nextDouble() * 0.8;
                                        double randZ = (level.random.nextDouble() - 0.5) * 0.7;
                                        fallingBlock.setDeltaMovement(
                                                direction.x * speedFactor + randX,
                                                direction.y * speedFactor + randY + 0.5,
                                                direction.z * speedFactor + randZ);
                                        fallingBlock.setHurtsEntities(2.0F, 40);
                                        fallingBlock.dropItem = true;
                                        level.removeBlock(pos, false);
                                    }
                                }
                            }
                        }
                    }
                }

                level.explode(null, center.getX(), center.getY(), center.getZ(),
                        4.0F, false, BlockInteraction.NONE);
            }
        }
    }

    @EventBusSubscriber(modid = "storytelling", bus = Bus.FORGE)
    public static class EventHandler {
        @SubscribeEvent
        public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
            if (ApiJS.isInProtectedArea(event.getPos())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onBlockBreak(BlockEvent.BreakEvent event) {
            if (ApiJS.isInProtectedArea(event.getPos())) {
                event.setCanceled(true);
            }
        }
    }
}