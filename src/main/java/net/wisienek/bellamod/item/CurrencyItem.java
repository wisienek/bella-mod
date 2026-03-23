package net.wisienek.bellamod.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class CurrencyItem extends Item {

    private final String currencyType;

    public CurrencyItem(String currencyType, Properties props) {
        super(props);
        this.currencyType = currencyType;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents,
            TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable("item.bellamod." + currencyType + ".tooltip")
                .withStyle(ChatFormatting.GRAY));
    }

    public String getCurrencyType() {
        return currencyType;
    }
}
