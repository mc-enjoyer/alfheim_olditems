package pm.alfheim.olditems;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

/** Draws stand-ins as 1.6.4 drew what they stand for. Every other stack is left to the game. */
final class Look implements IItemRenderer {
    @Override
    public boolean handleRenderType(ItemStack s, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP && OldItem.of(s) != null;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack s, ItemRendererHelper helper) {
        if (type == ItemRenderType.ENTITY && helper != ItemRendererHelper.BLOCK_3D) {
            return true;
        }
        OldItem i = OldItem.of(s);
        return i != null && i.cube != null;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack s, Object... data) {
        OldItem i = OldItem.of(s);
        if (i == null) {
            return;
        }
        GL11.glPushMatrix();
        if (i.cube != null) {
            bind(TextureMap.locationBlocksTexture);
            if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                // (Forge moved by half a block for models that begin at a corner)
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            }
            ((RenderBlocks) data[0]).renderBlockAsItem(i.cube, 0, 1.0F);
        } else {
            flat(type, s, i);
        }
        GL11.glPopMatrix();
    }

    private static void flat(ItemRenderType type, ItemStack s, OldItem i) {
        ResourceLocation sheet = i == OldItem.SKULL_BLOCK ? TextureMap.locationItemsTexture : TextureMap.locationBlocksTexture;
        IIcon p = ((TextureMap) Minecraft.getMinecraft().getTextureManager().getTexture(sheet)).getAtlasSprite(i.picture);
        bind(sheet);
        Tessellator t = Tessellator.instance;
        if (type == ItemRenderType.INVENTORY) {
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            t.startDrawingQuads();
            t.addVertexWithUV(0, 16, 0, p.getMinU(), p.getMaxV());
            t.addVertexWithUV(16, 16, 0, p.getMaxU(), p.getMaxV());
            t.addVertexWithUV(16, 0, 0, p.getMaxU(), p.getMinV());
            t.addVertexWithUV(0, 0, 0, p.getMinU(), p.getMinV());
            t.draw();
            GL11.glPopAttrib();
            return;
        }
        if (type == ItemRenderType.ENTITY) {
            Block b = Block.getBlockFromItem(s.getItem());
            if (s.getItem() instanceof net.minecraft.item.ItemBlock && RenderBlocks.renderItemIn3d(b.getRenderType())) {
                // (made half as large for the block of the stand-in)
                GL11.glScalef(2.0F, 2.0F, 2.0F);
            }
            GL11.glTranslatef(-0.5F, -0.25F, 0.03125F);
        }
        ItemRenderer.renderItemIn2D(t, p.getMaxU(), p.getMinV(), p.getMinU(), p.getMaxV(), p.getIconWidth(), p.getIconHeight(), 0.0625F);
    }

    private static void bind(ResourceLocation sheet) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(sheet);
    }
}