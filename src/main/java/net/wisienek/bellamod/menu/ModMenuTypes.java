package net.wisienek.bellamod.menu;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.wisienek.bellamod.BellaMod;

public class ModMenuTypes {

        public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES,
                        BellaMod.MOD_ID);

        public static final RegistryObject<MenuType<TraderMenu>> TRADER = MENUS.register("trader",
                        () -> IForgeMenuType.create(TraderMenu::fromBuffer));

        public static final RegistryObject<MenuType<TraderEditMenu>> TRADER_EDIT = MENUS.register("trader_edit",
                        () -> IForgeMenuType.create(TraderEditMenu::fromBuffer));

        public static void register(IEventBus modEventBus) {
                MENUS.register(modEventBus);
        }
}
