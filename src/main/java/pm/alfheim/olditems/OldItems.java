package pm.alfheim.olditems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

/**
 * Draws the items 1.7 took out as 1.6.4 did, on servers that have them (RustBukkit 1.2.26), and offers
 * them in the creative inventory there: on a page of their own and in the search. Poppies are
 * called Rose everywhere; that is only the file in assets.
 */
@Mod(modid = "olditems", name = "Alfheim OldItems", version = OldItems.VERSION, acceptableRemoteVersions = "*")
public final class OldItems {
    static final String VERSION = "1.1.2";
    /** A server that has these items says so here, with a 1, when a player joins. */
    private static final String CHANNEL = "RB|OldItems";

    private volatile boolean offered;
    /** The pages of the creative inventory without and with the one for these items. */
    private CreativeTabs[] without, with;

    @Mod.EventHandler
    public void ready(FMLPostInitializationEvent event) {
        if (!event.getSide().isClient()) {
            return;
        }
        Look look = new Look();
        for (OldItem i : OldItem.values()) {
            MinecraftForgeClient.registerItemRenderer(i.standIn, look);
            MinecraftForgeClient.registerItemRenderer(i.before, look);
        }
        without = CreativeTabs.creativeTabArray;
        new Page();
        with = CreativeTabs.creativeTabArray;
        CreativeTabs.creativeTabArray = without;
        NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL).register(this);
        FMLCommonHandler.instance().bus().register(this);
        Placed placed = Placed.install();
        FMLCommonHandler.instance().bus().register(placed);
        MinecraftForge.EVENT_BUS.register(placed);
    }

    @SubscribeEvent
    public void received(FMLNetworkEvent.ClientCustomPacketEvent event) {
        offered = event.packet.payload().readableBytes() > 0;
    }

    @SubscribeEvent
    public void gone(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        offered = false;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        boolean creative = screen instanceof GuiContainerCreative;
        CreativeTabs[] pages = offered ? with : without;
        // (not while the screen is open, which may show the page that goes)
        if (!creative && CreativeTabs.creativeTabArray != pages && (CreativeTabs.creativeTabArray == with || CreativeTabs.creativeTabArray == without)) {
            CreativeTabs.creativeTabArray = pages;
            if (!offered) {
                // (the screen opens on the page it was closed on)
                int open = ReflectionHelper.<Integer, GuiContainerCreative>getPrivateValue(GuiContainerCreative.class, null, "selectedTabIndex", "field_147058_w");
                if (open >= without.length) {
                    ReflectionHelper.setPrivateValue(GuiContainerCreative.class, null, 0, "selectedTabIndex", "field_147058_w");
                    ReflectionHelper.setPrivateValue(GuiContainerCreative.class, null, 0, "tabPage");
                }
            }
        }
        if (creative && offered) {
            search((GuiContainerCreative) screen);
        }
    }

    /** Adds what matches to the search page, each time the game has filled it anew. */
    private static void search(GuiContainerCreative screen) {
        if (screen.func_147056_g() != CreativeTabs.tabAllSearch.getTabIndex()) {
            return;
        }
        // (the class of this container is closed to others)
        Container page = screen.inventorySlots;
        @SuppressWarnings("unchecked")
        Class<Container> kind = (Class<Container>) page.getClass();
        List<ItemStack> list = ReflectionHelper.getPrivateValue(kind, page, "itemList", "field_148330_a");
        for (ItemStack s : list) {
            if (OldItem.of(s) != null) {
                return;
            }
        }
        GuiTextField field = ReflectionHelper.getPrivateValue(GuiContainerCreative.class, screen, "searchField", "field_147062_A");
        String wanted = field.getText().toLowerCase(Locale.ROOT);
        boolean more = false;
        for (OldItem i : OldItem.values()) {
            ItemStack s = i.stack();
            for (Object line : s.getTooltip(Minecraft.getMinecraft().thePlayer, false)) {
                if (EnumChatFormatting.getTextWithoutFormattingCodes((String) line).toLowerCase(Locale.ROOT).contains(wanted)) {
                    more = list.add(s);
                    break;
                }
            }
        }
        if (more) {
            float at = ReflectionHelper.<Float, GuiContainerCreative>getPrivateValue(GuiContainerCreative.class, screen, "currentScroll", "field_147067_x");
            try {
                ReflectionHelper.findMethod(kind, page, new String[] {"scrollTo", "func_148329_a"}, float.class).invoke(page, at);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static final class Page extends CreativeTabs {
        Page() {
            super("olditems");
        }

        @Override
        public Item getTabIconItem() {
            return Items.cake;
        }

        @Override
        public ItemStack getIconItemStack() {
            return OldItem.CAKE_BLOCK.stack();
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void displayAllReleventItems(List list) {
            for (OldItem i : OldItem.values()) {
                list.add(i.stack());
            }
        }
    }
}