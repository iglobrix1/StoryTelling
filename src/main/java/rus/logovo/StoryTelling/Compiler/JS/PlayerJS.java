package rus.logovo.StoryTelling.Compiler.JS;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import rus.logovo.StoryTelling.StoryTelling;

public class PlayerJS {
    public static final String id = "player";

    public static PlayerJS getPlayerJs() {
        return new PlayerJS();
    }

    public double getRotationYaw() {
        return StoryTelling.serverPlayer.getYRot();
    }

    public void scanForChest(int x, int y, int z, int requiredQuantity, boolean openIfSuccess,
                             String itemId, Runnable ifPresent, Runnable ifAbsent) {
        if (!validatePlayerAndLevel(ifAbsent)) return;

        ServerLevel level = (ServerLevel) StoryTelling.serverPlayer.level;
        BlockPos pos = new BlockPos(x, y, z);
        BlockEntity blockEntity = level.getBlockEntity(pos);

        if (!(blockEntity instanceof ChestBlockEntity)) {
            runIfNotNull(ifAbsent);
            return;
        }

        processChestContents((ChestBlockEntity) blockEntity, itemId, requiredQuantity,
                openIfSuccess, level, pos, ifPresent, ifAbsent);
    }

    private void processChestContents(ChestBlockEntity chest, String itemId, int requiredQuantity,
                                      boolean openIfSuccess, ServerLevel level, BlockPos pos,
                                      Runnable ifPresent, Runnable ifAbsent) {
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        if (location == null) {
            runIfNotNull(ifAbsent);
            return;
        }

        Item targetItem = ForgeRegistries.ITEMS.getValue(location);
        if (targetItem == null || targetItem == Items.AIR) {
            runIfNotNull(ifAbsent);
            return;
        }

        int totalCount = countItemsInChest(chest, targetItem);
        if (totalCount >= requiredQuantity) {
            runIfNotNull(ifPresent);
            if (openIfSuccess) openChest(level, pos, 5);
        } else {
            runIfNotNull(ifAbsent);
        }
    }

    private int countItemsInChest(ChestBlockEntity chest, Item targetItem) {
        int totalCount = 0;
        IItemHandler inventory = chest.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        if (inventory != null) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!stack.isEmpty() && stack.getItem() == targetItem) {
                    totalCount += stack.getCount();
                }
            }
        }
        return totalCount;
    }

    public void removeItemsFromChest(int x, int y, int z, int amount,
                                     String itemId, Runnable ifPresent, Runnable ifAbsent) {
        if (!validatePlayerAndLevel(ifAbsent)) return;

        ServerLevel level = (ServerLevel) StoryTelling.serverPlayer.level;
        BlockPos pos = new BlockPos(x, y, z);
        BlockEntity blockEntity = level.getBlockEntity(pos);

        if (!(blockEntity instanceof ChestBlockEntity)) {
            runIfNotNull(ifAbsent);
            return;
        }

        processItemRemoval((ChestBlockEntity) blockEntity, itemId, amount, ifPresent, ifAbsent);
    }

    private void processItemRemoval(ChestBlockEntity chest, String itemId, int amount,
                                    Runnable ifPresent, Runnable ifAbsent) {
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        if (location == null) {
            runIfNotNull(ifAbsent);
            return;
        }

        Item targetItem = ForgeRegistries.ITEMS.getValue(location);
        if (targetItem == null || targetItem == Items.AIR) {
            runIfNotNull(ifAbsent);
            return;
        }

        IItemHandler inventory = chest.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        if (inventory == null) {
            runIfNotNull(ifAbsent);
            return;
        }

        int totalCount = countItemsInChest(chest, targetItem);
        if (totalCount < amount) {
            runIfNotNull(ifAbsent);
            return;
        }

        removeItemsFromInventory(inventory, targetItem, amount);
        chest.setChanged();
        //level.sendBlockUpdated(chest.getBlockPos(), chest.getBlockState(), chest.getBlockState(), 3);
        runIfNotNull(ifPresent);
    }

    private void removeItemsFromInventory(IItemHandler inventory, Item targetItem, int amount) {
        int remainingToRemove = amount;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && stack.getItem() == targetItem) {
                int removeFromStack = Math.min(stack.getCount(), remainingToRemove);
                stack.shrink(removeFromStack);
                remainingToRemove -= removeFromStack;
                if (remainingToRemove <= 0) break;
            }
        }
    }

    public void scanForBlock(int centerX, int centerY, int centerZ, int radius,
                             String blockId, Runnable ifPresent, Runnable ifAbsent) {
        if (!validatePlayerAndLevel(ifAbsent)) return;

        ServerLevel level = (ServerLevel) StoryTelling.serverPlayer.level;
        ResourceLocation location = new ResourceLocation(blockId);
        Block targetBlock = ForgeRegistries.BLOCKS.getValue(location);

        if (targetBlock == null) {
            runIfNotNull(ifAbsent);
            return;
        }

        if (searchForBlock(level, centerX, centerY, centerZ, radius, targetBlock)) {
            runIfNotNull(ifPresent);
        } else {
            runIfNotNull(ifAbsent);
        }
    }

    private boolean searchForBlock(ServerLevel level, int centerX, int centerY, int centerZ,
                                   int radius, Block targetBlock) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int y = centerY - radius; y <= centerY + radius; y++) {
                for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                    pos.set(x, y, z);
                    if (level.getBlockState(pos).getBlock() == targetBlock) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void getItemPlayer(String itemId, Runnable ifPresent, Runnable ifAbsent) {
        if (StoryTelling.serverPlayer == null) {
            runIfNotNull(ifAbsent);
            return;
        }

        ResourceLocation location = new ResourceLocation(itemId);
        Item item = ForgeRegistries.ITEMS.getValue(location);
        if (item == null || item == Items.AIR) {
            runIfNotNull(ifAbsent);
            return;
        }

        ItemStack mainHandItem = StoryTelling.serverPlayer.getMainHandItem();
        if (!mainHandItem.isEmpty() && mainHandItem.is(item)) {
            runIfNotNull(ifPresent);
        } else {
            runIfNotNull(ifAbsent);
        }
    }

    public void hasItemInInventory(String itemId, Runnable ifPresent, Runnable ifAbsent) {
        if (StoryTelling.serverPlayer == null) {
            runIfNotNull(ifAbsent);
            return;
        }

        ResourceLocation location = new ResourceLocation(itemId);
        Item item = ForgeRegistries.ITEMS.getValue(location);
        if (item == null || item == Items.AIR) {
            runIfNotNull(ifAbsent);
            return;
        }

        if (searchPlayerInventory(item)) {
            runIfNotNull(ifPresent);
        } else {
            runIfNotNull(ifAbsent);
        }
    }

    private boolean searchPlayerInventory(Item item) {
        for (int i = 0; i < StoryTelling.serverPlayer.getInventory().getContainerSize(); i++) {
            ItemStack stack = StoryTelling.serverPlayer.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    public void say(String text) {
        StoryTelling.serverPlayer.sendSystemMessage(Component.literal(text));
    }

    public void say(String name, String text) {
        StoryTelling.serverPlayer.sendSystemMessage(Component.literal("[" + name + "] " + text));
    }

    public void giveItem(String itemId) {
        if (StoryTelling.serverPlayer == null) {
            throw new IllegalStateException("Player not initialized");
        }

        ResourceLocation location = new ResourceLocation(itemId);
        Item item = ForgeRegistries.ITEMS.getValue(location);
        if (item == null || item == Items.AIR) {
            throw new IllegalArgumentException("Item not found: " + itemId);
        }

        ItemStack stack = new ItemStack(item, 1);
        if (!StoryTelling.serverPlayer.getInventory().add(stack)) {
            StoryTelling.serverPlayer.drop(stack, false);
        }
    }

    public double getX() {
        return StoryTelling.serverPlayer.getX();
    }

    public double getY() {
        return StoryTelling.serverPlayer.getY();
    }

    public double getZ() {
        return StoryTelling.serverPlayer.getZ();
    }

    public String getPlayerName() {
        return StoryTelling.serverPlayer.getName().getString();
    }

    private void openChest(ServerLevel level, BlockPos pos, int seconds) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) return;

        ChestType chestType = state.getValue(ChestBlock.TYPE);
        level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, true), 3);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F,
                level.random.nextFloat() * 0.1F + 0.9F);

        if (chestType != ChestType.SINGLE) {
            Direction direction = ChestBlock.getConnectedDirection(state);
            BlockPos otherChestPos = pos.relative(direction);
            BlockState otherState = level.getBlockState(otherChestPos);
            if (otherState.getBlock() instanceof ChestBlock) {
                level.setBlock(otherChestPos, otherState.setValue(BlockStateProperties.OPEN, true), 3);
            }
        }

        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.schedule(() -> ServerLifecycleHooks.getCurrentServer().execute(() ->
                closeChest(level, pos)), seconds, TimeUnit.SECONDS);
    }

    private void closeChest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock)) return;

        ChestType chestType = state.getValue(ChestBlock.TYPE);
        level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, false), 3);
        level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F,
                level.random.nextFloat() * 0.1F + 0.9F);

        if (chestType != ChestType.SINGLE) {
            Direction direction = ChestBlock.getConnectedDirection(state);
            BlockPos otherChestPos = pos.relative(direction);
            BlockState otherState = level.getBlockState(otherChestPos);
            if (otherState.getBlock() instanceof ChestBlock) {
                level.setBlock(otherChestPos, otherState.setValue(BlockStateProperties.OPEN, false), 3);
            }
        }
    }

    public ServerPlayer getPlayer() {
        return StoryTelling.serverPlayer;
    }

    private boolean validatePlayerAndLevel(Runnable ifAbsent) {
        if (StoryTelling.serverPlayer == null || !(StoryTelling.serverPlayer.level instanceof ServerLevel)) {
            runIfNotNull(ifAbsent);
            return false;
        }
        return true;
    }

    private void runIfNotNull(Runnable runnable) {
        if (runnable != null) {
            runnable.run();
        }
    }
}