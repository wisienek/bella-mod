package net.wisienek.bellamod.item;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.wisienek.bellamod.BellaMod;

public class ModItems {

        public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,
                        BellaMod.MOD_ID);

        public static final RegistryObject<Item> KOGA = ITEMS.register("koga",
                        () -> new CurrencyItem("koga", new Item.Properties().stacksTo(64)));

        public static final RegistryObject<Item> LOREN = ITEMS.register("loren",
                        () -> new CurrencyItem("loren", new Item.Properties().stacksTo(64)));

        public static final RegistryObject<Item> AUREN = ITEMS.register("auren",
                        () -> new CurrencyItem("auren", new Item.Properties().stacksTo(64)));

        public static final RegistryObject<Item> ADMIN_TOOL = ITEMS.register("admin_tool",
                        () -> new AdminToolItem(new Item.Properties().stacksTo(1)));

        public static void register(IEventBus modEventBus) {
                ITEMS.register(modEventBus);
        }
}
