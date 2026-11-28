package com.samsthenerd.wnboi.items;

import com.samsthenerd.wnboi.interfaces.KeyboundItem;
import com.samsthenerd.wnboi.mixin.MixinItemUsageContext;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.apache.commons.lang3.tuple.Triple;

public abstract class DynamicMultiItem extends Item implements KeyboundItem {
    public int numItems;
    public static String ITEM_COUNT_KEY = "multi_item_count";
    public static String ITEM_STACK_KEY = "multi_item_stack";
    public static String SELECTED_SLOT_KEY = "multi_item_selected";

    protected boolean actAsBag;
    protected int bagStackSize = -1;

    public DynamicMultiItem(Properties properties, int numItems) {
        super(properties);
        this.numItems = numItems;
    }

    public int getNumItems(ItemStack stack) {
        return numItems;
    }

    public int getMaxStackSize(ItemStack baseStack, ItemStack innerStack) {
        return actAsBag && bagStackSize > 0 ? bagStackSize : innerStack.getMaxStackSize();
    }

    @Override
    public ItemStack getDefaultInstance() {
        var stack = super.getDefaultInstance();
        stack.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt(ITEM_COUNT_KEY, numItems);
            tag.putInt(SELECTED_SLOT_KEY, 0);
        });
        return stack;
    }

    public ItemStack putStack(ItemStack baseStack, ItemStack addStack, int index) {
        if (!(baseStack.getItem() instanceof DynamicMultiItem item) || index < 0 || index >= item.getNumItems(baseStack))
            return baseStack;
        var slots = item.slots(baseStack);
        slots.set(index, addStack.copy());
        baseStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        return baseStack;
    }

    public Triple<Boolean, Integer, Integer> canPutStack(ItemStack baseStack, ItemStack addStack, ItemStack slotStack) {
        int total = slotStack.getCount() + addStack.getCount();
        if (slotStack.isEmpty() || (ItemStack.isSameItemSameComponents(slotStack, addStack)
            && total <= getMaxStackSize(baseStack, addStack))) {
            return new ImmutableTriple<>(true, total, 0);
        }
        return new ImmutableTriple<>(false, slotStack.getCount(), addStack.getCount());
    }

    public ItemStack tryPutStack(ItemStack baseStack, ItemStack addStack) {
        if (!(baseStack.getItem() instanceof DynamicMultiItem item) || addStack.isEmpty()) return baseStack;
        var slots = item.slots(baseStack);
        for (int index = 0; index < slots.size(); index++) {
            var slot = slots.get(index);
            var result = item.canPutStack(baseStack, addStack, slot);
            if (!result.getLeft()) continue;
            slots.set(index, addStack.copyWithCount(result.getMiddle()));
            addStack.setCount(result.getRight());
            baseStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
            break;
        }
        return baseStack;
    }

    public static ItemStack getCurrentSlotStack(ItemStack baseStack) {
        if (!(baseStack.getItem() instanceof DynamicMultiItem item)) return ItemStack.EMPTY;
        int index = selected(baseStack);
        return index >= 0 && index < item.getNumItems(baseStack) ? item.slots(baseStack).get(index) : ItemStack.EMPTY;
    }

    private NonNullList<ItemStack> slots(ItemStack stack) {
        var slots = NonNullList.withSize(Math.max(0, getNumItems(stack)), ItemStack.EMPTY);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(slots);
        return slots;
    }

    private static int selected(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(SELECTED_SLOT_KEY, 0);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var base = context.getItemInHand();
        var selected = getCurrentSlotStack(base);
        if (selected.isEmpty()) return InteractionResult.PASS;
        var result = selected.useOn(new MultiItemUsageContext(context, selected));
        putStack(base, selected, selected(base));
        return result;
    }

    public class MultiItemUsageContext extends UseOnContext {
        public MultiItemUsageContext(UseOnContext context) {
            this(context, getCurrentSlotStack(context.getItemInHand()));
        }

        private MultiItemUsageContext(UseOnContext context, ItemStack selected) {
            super(context.getLevel(), context.getPlayer(), context.getHand(), selected,
                ((MixinItemUsageContext)(Object)context).invokeGetHitResult());
        }
    }
}
