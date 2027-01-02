package pm.alfheim.olditems;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Facing;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.lwjgl.opengl.GL11;

/**
 * Old items once they are placed. A locked chest is a chest or a trapped chest with a bit of its data set, and is
 * drawn as 1.6.4 did: a whole block without a picture. It may be placed beside any other. And the client, which puts down the stand-in's block until the server
 * answers, puts down the right one at once: a lamp that is lit, a torch that is not, a chest that is locked.
 */
final class Placed extends TileEntitySpecialRenderer {
    /** The bit of a chest's data that says it is locked (RustBukkit's rust/src/item/old.rs). */
    private static final int LOCKED = 8;
    /** Further than anybody reaches. */
    private static final int REACH = 7;

    private final TileEntitySpecialRenderer chests;
    /** What was put down in this tick's clicks, if it was one of these: the stand-in's block. */
    private Block standIn;
    /** And what the server will put there. */
    private Block meant;
    private final Set<Long> before = new HashSet<Long>();
    private int x, y, z;

    private Placed(TileEntitySpecialRenderer chests) {
        this.chests = chests;
    }

    /** Takes the place of what draws chests, which goes on drawing all others. */
    @SuppressWarnings("unchecked")
    static Placed install() {
        TileEntityRendererDispatcher all = TileEntityRendererDispatcher.instance;
        Map<Class<?>, TileEntitySpecialRenderer> map = all.mapSpecialRenderers;
        Placed p = new Placed(map.get(TileEntityChest.class));
        p.func_147497_a(all);
        map.put(TileEntityChest.class, p);
        return p;
    }

    private static boolean locked(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return (b == Blocks.trapped_chest || b == Blocks.chest) && (w.getBlockMetadata(x, y, z) & LOCKED) != 0;
    }

    /**
     * The game takes a locked chest in the hand for a trapped one: it would not ask the server to put it beside two
     * others, or show it when it is put against one. Here the server is asked, and its answer is what is shown.
     */
    @SubscribeEvent
    public void click(PlayerInteractEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        MovingObjectPosition at = mc.objectMouseOver;
        // (in single player the server's half of the game tells of its clicks here too)
        if (e.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || e.entityPlayer != mc.thePlayer || at == null || at.hitVec == null
                || OldItem.of(mc.thePlayer.getHeldItem()) != OldItem.LOCKED_CHEST) {
            return;
        }
        World w = mc.theWorld;
        int bx = e.x + Facing.offsetsXForSide[e.face], by = e.y + Facing.offsetsYForSide[e.face], bz = e.z + Facing.offsetsZForSide[e.face];
        if (!locked(w, e.x, e.y, e.z) && Blocks.trapped_chest.canPlaceBlockAt(w, bx, by, bz)) {
            return;
        }
        e.setCanceled(true);
        // (the slot may have changed in this very tick)
        mc.thePlayer.sendQueue.addToSendQueue(new C09PacketHeldItemChange(mc.thePlayer.inventory.currentItem));
        mc.thePlayer.sendQueue.addToSendQueue(new C08PacketPlayerBlockPlacement(e.x, e.y, e.z, e.face, mc.thePlayer.getHeldItem(),
                (float) at.hitVec.xCoord - e.x, (float) at.hitVec.yCoord - e.y, (float) at.hitVec.zCoord - e.z));
        mc.thePlayer.swingItem();
    }

    @Override
    public void renderTileEntityAt(TileEntity t, double x, double y, double z, float partial) {
        // (the chest in the hand is in no world)
        if (t.getWorld() == null || !locked(t.getWorld(), t.xCoord, t.yCoord, t.zCoord)) {
            chests.renderTileEntityAt(t, x, y, z, partial);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        IIcon none = ((TextureMap) mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture)).getAtlasSprite("missingno");
        double u = none.getMinU(), u1 = none.getMaxU(), v = none.getMinV(), v1 = none.getMaxV();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        Tessellator q = Tessellator.instance;
        q.startDrawingQuads();
        // (each side as bright as the game has the sides of a block)
        shade(q, 0.5F);
        q.addVertexWithUV(0, 0, 1, u, v1);
        q.addVertexWithUV(0, 0, 0, u, v);
        q.addVertexWithUV(1, 0, 0, u1, v);
        q.addVertexWithUV(1, 0, 1, u1, v1);
        shade(q, 1.0F);
        q.addVertexWithUV(1, 1, 1, u1, v1);
        q.addVertexWithUV(1, 1, 0, u1, v);
        q.addVertexWithUV(0, 1, 0, u, v);
        q.addVertexWithUV(0, 1, 1, u, v1);
        shade(q, 0.8F);
        q.addVertexWithUV(0, 1, 0, u1, v);
        q.addVertexWithUV(1, 1, 0, u, v);
        q.addVertexWithUV(1, 0, 0, u, v1);
        q.addVertexWithUV(0, 0, 0, u1, v1);
        q.addVertexWithUV(0, 1, 1, u, v);
        q.addVertexWithUV(0, 0, 1, u, v1);
        q.addVertexWithUV(1, 0, 1, u1, v1);
        q.addVertexWithUV(1, 1, 1, u1, v);
        shade(q, 0.6F);
        q.addVertexWithUV(0, 1, 1, u1, v);
        q.addVertexWithUV(0, 1, 0, u, v);
        q.addVertexWithUV(0, 0, 0, u, v1);
        q.addVertexWithUV(0, 0, 1, u1, v1);
        q.addVertexWithUV(1, 0, 1, u, v1);
        q.addVertexWithUV(1, 0, 0, u1, v1);
        q.addVertexWithUV(1, 1, 0, u1, v);
        q.addVertexWithUV(1, 1, 1, u, v);
        q.draw();
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void shade(Tessellator q, float f) {
        q.setColorOpaque_F(f, f, f);
    }

    @Override
    public void onWorldChange(World w) {
        chests.onWorldChange(w);
    }

    /** The outline of what is looked at goes around the whole block too. */
    @SubscribeEvent
    public void outline(DrawBlockHighlightEvent e) {
        MovingObjectPosition at = e.target;
        EntityPlayer p = e.player;
        if (e.subID != 0 || at.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || !locked(p.worldObj, at.blockX, at.blockY, at.blockZ)) {
            return;
        }
        e.setCanceled(true);
        double x = at.blockX - (p.lastTickPosX + (p.posX - p.lastTickPosX) * e.partialTicks);
        double y = at.blockY - (p.lastTickPosY + (p.posY - p.lastTickPosY) * e.partialTicks);
        double z = at.blockZ - (p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * e.partialTicks);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LINE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(0.0F, 0.0F, 0.0F, 0.4F);
        GL11.glLineWidth(2.0F);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);
        RenderGlobal.drawOutlinedBoundingBox(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1).expand(0.002, 0.002, 0.002), -1);
        GL11.glPopAttrib();
    }

    /** Clicks are between the two halves of a tick, and nothing is drawn there. */
    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        World w = mc.theWorld;
        EntityPlayer p = mc.thePlayer;
        if (event.phase == TickEvent.Phase.START) {
            standIn = null;
            if (w == null || p == null) {
                return;
            }
            OldItem i = OldItem.of(p.getHeldItem());
            if (i == null) {
                return;
            }
            switch (i) {
                case LIT_REDSTONE_LAMP:
                    standIn = Blocks.redstone_lamp;
                    meant = Blocks.lit_redstone_lamp;
                    break;
                case UNLIT_REDSTONE_TORCH:
                    standIn = Blocks.redstone_torch;
                    meant = Blocks.unlit_redstone_torch;
                    break;
                case POWERED_REPEATER:
                    standIn = Blocks.unpowered_repeater;
                    meant = Blocks.powered_repeater;
                    break;
                case POWERED_COMPARATOR:
                    standIn = Blocks.unpowered_comparator;
                    meant = Blocks.powered_comparator;
                    break;
                case LIT_REDSTONE_ORE:
                    standIn = Blocks.redstone_ore;
                    meant = Blocks.lit_redstone_ore;
                    break;
                case LOCKED_CHEST:
                    standIn = meant = Blocks.trapped_chest;
                    break;
                default:
                    return;
            }
            x = (int) Math.floor(p.posX);
            y = (int) Math.floor(p.posY);
            z = (int) Math.floor(p.posZ);
            before.clear();
            for (int dx = -REACH; dx <= REACH; dx++) {
                for (int dy = -REACH; dy <= REACH; dy++) {
                    for (int dz = -REACH; dz <= REACH; dz++) {
                        if (w.getBlock(x + dx, y + dy, z + dz) == standIn) {
                            before.add(key(dx, dy, dz));
                        }
                    }
                }
            }
            return;
        }
        MovingObjectPosition at = mc.objectMouseOver;
        if (standIn == null || w == null || at == null || at.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return;
        }
        // (in the place of grass or snow, or beside what was clicked)
        put(w, at.blockX, at.blockY, at.blockZ);
        put(w, at.blockX + Facing.offsetsXForSide[at.sideHit], at.blockY + Facing.offsetsYForSide[at.sideHit], at.blockZ + Facing.offsetsZForSide[at.sideHit]);
    }

    private void put(World w, int bx, int by, int bz) {
        int dx = bx - x, dy = by - y, dz = bz - z;
        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) > REACH || before.contains(key(dx, dy, dz)) || w.getBlock(bx, by, bz) != standIn) {
            return;
        }
        int data = w.getBlockMetadata(bx, by, bz);
        if (meant == standIn) {
            w.setBlockMetadataWithNotify(bx, by, bz, data | LOCKED, 2);
        } else {
            w.setBlock(bx, by, bz, meant, data, 2);
        }
    }

    private static long key(int dx, int dy, int dz) {
        return ((dx + REACH) * 64L + dy + REACH) * 64L + dz + REACH;
    }
}
