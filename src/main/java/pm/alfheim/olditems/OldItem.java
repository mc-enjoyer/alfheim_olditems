package pm.alfheim.olditems;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;

/**
 * The 27 items 1.7 took out: the number of 1.6.4, the item that stands in for it on the wire (as in
 * RustBukkit's rust/src/item/old.rs, which has the same list), and the name 1.6.4 showed (the key where it had no
 * translation) and what it drew: a flat picture of the sheet of blocks, or one of these blocks as a cube.
 */
enum OldItem {
    BED_BLOCK(26, 355, 152, "Bed", "bed_feet_top"),
    PISTON_HEAD(34, 33, "tile.null.name", "piston_top_normal"),
    PISTON_EXTENSION(36, 29, "tile.null.name", "piston_top_normal"),
    REDSTONE_WIRE(55, 331, "Redstone Dust", "redstone_dust_cross"),
    WHEAT_BLOCK(59, 295, 296, "Crops", "wheat_stage_0"),
    STANDING_SIGN(63, 323, 5, "Sign", "planks_oak"),
    WOODEN_DOOR_BLOCK(64, 324, 96, "Wooden Door", "door_wood_lower"),
    WALL_SIGN(68, 323, 5, "Sign", "planks_oak"),
    IRON_DOOR_BLOCK(71, 330, 42, "Iron Door", "door_iron_lower"),
    LIT_REDSTONE_ORE(74, 73, "Redstone Ore", Blocks.lit_redstone_ore),
    UNLIT_REDSTONE_TORCH(75, 76, "Redstone Torch", "redstone_torch_off"),
    REEDS_BLOCK(83, 338, "Sugar cane", "reeds"),
    CAKE_BLOCK(92, 354, 80, "Cake", Blocks.cake),
    UNPOWERED_REPEATER(93, 356, "tile.diode.name", "repeater_off"),
    POWERED_REPEATER(94, 356, "tile.diode.name", "repeater_on"),
    LOCKED_CHEST(95, 146, "Locked chest", new NoPicture()),
    PUMPKIN_STEM(104, 361, "tile.pumpkinStem.name", "pumpkin_stem_disconnected"),
    MELON_STEM(105, 362, "tile.pumpkinStem.name", "melon_stem_disconnected"),
    NETHER_WART_BLOCK(115, 372, "Nether Wart", "nether_wart_stage_0"),
    BREWING_STAND_BLOCK(117, 379, "tile.brewingStand.name", "brewing_stand"),
    CAULDRON_BLOCK(118, 380, "Cauldron", "cauldron_top"),
    LIT_REDSTONE_LAMP(124, 123, "Redstone Lamp", Blocks.lit_redstone_lamp),
    TRIPWIRE(132, 287, "Tripwire", "trip_wire"),
    FLOWER_POT_BLOCK(140, 390, "tile.flowerPot.name", "flower_pot"),
    /** Its picture is on the sheet of items. */
    SKULL_BLOCK(144, 397, "tile.skull.name", "skull_skeleton"),
    UNPOWERED_COMPARATOR(149, 404, "tile.comparator.name", "comparator_off"),
    POWERED_COMPARATOR(150, 404, "tile.comparator.name", "comparator_on");

    private static final String NOTE = "RustBukkitItem";

    final int number;
    final Item standIn;
    /**
     * The one that servers before RustBukkit 1.2.31 know, and the creative inventory offers: every server takes it,
     * and 64 of it fit in a stack here.
     */
    final Item before;
    /** One of these two is null. */
    final String picture;
    final Block cube;
    private final String title;

    OldItem(int number, int standIn, String title, Object look) {
        this(number, standIn, standIn, title, look);
    }

    OldItem(int number, int standIn, int before, String title, Object look) {
        this.number = number;
        this.standIn = Item.getItemById(standIn);
        this.before = Item.getItemById(before);
        this.title = title;
        picture = look instanceof String ? (String) look : null;
        cube = look instanceof Block ? (Block) look : null;
    }

    /** What this stack stands in for, or null. */
    static OldItem of(ItemStack s) {
        NBTTagCompound tag = s == null ? null : s.getTagCompound();
        if (tag == null || !tag.hasKey(NOTE, 10) || !tag.getCompoundTag(NOTE).hasKey("old", 99)) {
            return null;
        }
        int number = tag.getCompoundTag(NOTE).getShort("old");
        for (OldItem i : values()) {
            if (i.number == number && (i.standIn == s.getItem() || i.before == s.getItem())) {
                return i;
            }
        }
        return null;
    }

    /** One of it as the server sends it. */
    ItemStack stack() {
        NBTTagCompound note = new NBTTagCompound();
        note.setShort("old", (short) number);
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "\u00a7r" + title);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("display", display);
        tag.setTag(NOTE, note);
        ItemStack s = new ItemStack(before);
        s.setTagCompound(tag);
        return s;
    }

    /** The locked chest's block: 1.6.4 had no picture for it, and showed the one for that. */
    private static final class NoPicture extends Block {
        NoPicture() {
            super(Material.wood);
        }

        @Override
        public IIcon getIcon(int side, int data) {
            return null;
        }
    }
}