package moze_intel.projecte.rendering;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import moze_intel.projecte.gameObjs.tiles.DMPedestalTile;
import moze_intel.projecte.rendering.model.ModelPedestal;
import moze_intel.projecte.utils.Constants;

public class PedestalRenderer extends TileEntitySpecialRenderer {

    private final ModelPedestal model = new ModelPedestal();
    private RenderItem ghostItemRenderer;
    /** Shared by all pedestals and reused between frames. Belongs to one world, see {@link #hoverFor(World)}. */
    private EntityItem hover;

    public PedestalRenderer() {
        ghostItemRenderer = new RenderItem() {

            @Override
            public boolean shouldBob() {
                return false;
            }
        };
        ghostItemRenderer.setRenderManager(RenderManager.instance);
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Returns the shared item entity, making a new one when the world is not the one it was made for. */
    private EntityItem hoverFor(World world) {
        if (hover == null || hover.worldObj != world) {
            hover = new EntityItem(world);
        }
        return hover;
    }

    /**
     * Drops the shared entity together with its world. Tile entity renderers are only told about a new world while one
     * is being rendered, so without this the last world would stay reachable from here after leaving it.
     */
    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        // Also posted from the server thread for server worlds: those never match, so nothing is written from there
        EntityItem current = hover;
        if (current != null && current.worldObj == event.world) {
            hover = null;
        }
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f1) {
        if (te instanceof DMPedestalTile) {
            DMPedestalTile pedestal = ((DMPedestalTile) te);

            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glPushMatrix();
            bindTexture(Constants.PEDESTAL_MODELTEX_LOCATION);
            GL11.glTranslatef((float) x + 0.5F, (float) y + 1.5F, (float) z + 0.5F);
            GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
            model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
            GL11.glPopMatrix();

            GL11.glPushMatrix();
            GL11.glTranslatef((float) x + 0.5F, (float) y + 1.0F, (float) z + 0.5F);
            ItemStack stack = pedestal.getItemStack();
            if (stack != null) {
                // Everything the item renderer reads is set again here, so one pedestal cannot leak into the next
                EntityItem item = hoverFor(pedestal.getWorldObj());
                item.hoverStart = 0.0F;
                item.age = 0;
                item.setEntityItemStack(stack);
                ghostItemRenderer.doRender(item, 0, 0, 0, 0, 0);
            }

            GL11.glPopMatrix();
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }
}
