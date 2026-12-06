package moze_intel.projecte.events;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.items.ItemMode;
import moze_intel.projecte.gameObjs.items.PhilosophersStone;
import moze_intel.projecte.utils.HighlightBoxes;
import moze_intel.projecte.utils.MetaBlock;
import moze_intel.projecte.utils.WorldTransmutations;

@SideOnly(Side.CLIENT)
public class TransmutationRenderingEvent {

    private final HighlightBoxes renderList = new HighlightBoxes();
    /** Reused for every position of the scan; never handed out. */
    private final MetaBlock scratch = new MetaBlock((Block) null);
    private double playerX;
    private double playerY;
    private double playerZ;
    private MetaBlock transmutationResult;

    // What renderList was built from; it is rebuilt when any of these differ
    private World listWorld;
    private int listTick;
    private int listX;
    private int listY;
    private int listZ;
    private int listMode;
    private int listCharge;
    private int listSide;
    private Block listBlock;
    private int listMeta;
    private int clientTicks;

    /**
     * Same phase as mc1.12 ProjectE ({@code RenderGameOverlayEvent.Pre} + {@link ElementType#CROSSHAIRS}).
     * Do not wrap in {@code glPushAttrib(ENABLE_BIT|LIGHTING_BIT)}: pop restores stale lighting after
     * {@link RenderHelper#disableStandardItemLighting()} and can leave the preview under-lit or in the wrong space.
     * Match {@link net.minecraft.client.gui.inventory.GuiContainer} slot GL setup for
     * {@link RenderItem#renderItemIntoGUI}.
     */
    @SubscribeEvent
    public void preDrawHud(RenderGameOverlayEvent.Pre event) {
        if (event.type != ElementType.CROSSHAIRS || transmutationResult == null) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);
        GL11.glEnable(GL11.GL_LIGHTING);
        RenderItem.getInstance()
            .renderItemIntoGUI(mc.fontRenderer, mc.getTextureManager(), transmutationResult.toItemStack(), 0, 0);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL11.GL_COLOR_MATERIAL);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * Not {@code DrawBlockHighlightEvent}: that only fires while the crosshair is on a block, and the crosshair
     * passes through liquids, so there would be no preview over a lake with no solid block in reach.
     */
    @SubscribeEvent
    public void onOverlay(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        // Unlike the block highlight, this event also fires with the GUI hidden (F1)
        if (player == null || mc.gameSettings.hideGUI) {
            transmutationResult = null;
            return;
        }
        World world = player.worldObj;
        ItemStack stack = player.getHeldItem();

        if (stack == null || stack.getItem() != ObjHandler.philosStone) {
            if (transmutationResult != null) {
                transmutationResult = null;
            }

            return;
        }

        playerX = player.lastTickPosX + (player.posX - player.lastTickPosX) * (double) event.partialTicks;
        playerY = player.lastTickPosY + (player.posY - player.lastTickPosY) * (double) event.partialTicks;
        playerZ = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * (double) event.partialTicks;

        // Match server PhilosophersStone: liquid trace first so preview/AOE are not locked to the solid behind
        // water/lava.
        MovingObjectPosition mop = mc.objectMouseOver;
        MovingObjectPosition liquidTrace = PhilosophersStone.traceIncludeLiquids(stack, world, player);
        if (liquidTrace != null && liquidTrace.typeOfHit == MovingObjectType.BLOCK
            && !PhilosophersStone.isAtEyes(world, player, liquidTrace)) {
            Block hit = world.getBlock(liquidTrace.blockX, liquidTrace.blockY, liquidTrace.blockZ);
            if (hit.getMaterial()
                .isLiquid()) {
                MetaBlock liquidCell = new MetaBlock(world, liquidTrace.blockX, liquidTrace.blockY, liquidTrace.blockZ);
                if (WorldTransmutations.getWorldTransmutation(liquidCell, player.isSneaking()) != null) {
                    mop = liquidTrace;
                }
            }
        }

        if (mop != null && mop.typeOfHit == MovingObjectType.BLOCK) {
            ForgeDirection orientation = ForgeDirection.getOrientation(mop.sideHit);
            MetaBlock current = new MetaBlock(world, mop.blockX, mop.blockY, mop.blockZ);
            transmutationResult = WorldTransmutations.getWorldTransmutation(current, player.isSneaking());

            if (transmutationResult != null) {
                ItemMode item = (ItemMode) stack.getItem();
                byte charge = item.getCharge(stack);
                byte mode = item.getMode(stack);
                int side = 0;

                if (mode == 1) {
                    side = orientation.offsetY != 0 ? 0 : orientation.offsetX != 0 ? 1 : 2;
                } else if (mode == 2) {
                    String dir = Direction.directions[MathHelper
                        .floor_double((double) ((player.rotationYaw * 4F) / 360F) + 0.5D) & 3];
                    side = orientation.offsetX != 0 ? 0
                        : orientation.offsetZ != 0 ? 1 : dir.equals("NORTH") || dir.equals("SOUTH") ? 0 : 1;
                }

                if (!isListCurrent(world, mop, current, mode, charge, side)) {
                    rebuildList(world, mop, current, mode, charge, side);
                }

                drawAll();
            }
        } else if (transmutationResult != null) {
            transmutationResult = null;
        }
    }

    /**
     * Blocks of the client world only change while the client ticks (packets and clicks are both handled there),
     * so between two ticks the list stays valid for the same target, mode and charge.
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        clientTicks++;
        if (Minecraft.getMinecraft().theWorld == null) {
            // Do not keep a world alive from the menu
            listWorld = null;
        }
    }

    private boolean isListCurrent(World world, MovingObjectPosition mop, MetaBlock current, int mode, int charge,
        int side) {
        return listWorld == world && listTick == clientTicks
            && listX == mop.blockX
            && listY == mop.blockY
            && listZ == mop.blockZ
            && listMode == mode
            && listCharge == charge
            && listSide == side
            && listBlock == current.getBlock()
            && listMeta == current.getMeta();
    }

    private void rebuildList(World world, MovingObjectPosition mop, MetaBlock current, int mode, int charge, int side) {
        renderList.clear();

        switch (mode) {
            case 0: {
                for (int x = mop.blockX - charge; x <= mop.blockX + charge; x++)
                    for (int y = mop.blockY - charge; y <= mop.blockY + charge; y++)
                        for (int z = mop.blockZ - charge; z <= mop.blockZ + charge; z++) {
                            addBlockToRenderList(world, current, x, y, z);
                        }

                break;
            }
            case 1: {
                if (side == 0) {
                    for (int x = mop.blockX - charge; x <= mop.blockX + charge; x++)
                        for (int z = mop.blockZ - charge; z <= mop.blockZ + charge; z++) {
                            addBlockToRenderList(world, current, x, mop.blockY, z);
                        }
                } else if (side == 1) {
                    for (int y = mop.blockY - charge; y <= mop.blockY + charge; y++)
                        for (int z = mop.blockZ - charge; z <= mop.blockZ + charge; z++) {
                            addBlockToRenderList(world, current, mop.blockX, y, z);
                        }
                } else {
                    for (int x = mop.blockX - charge; x <= mop.blockX + charge; x++)
                        for (int y = mop.blockY - charge; y <= mop.blockY + charge; y++) {
                            addBlockToRenderList(world, current, x, y, mop.blockZ);
                        }
                }

                break;
            }
            case 2: {
                if (side == 0) {
                    for (int z = mop.blockZ - charge; z <= mop.blockZ + charge; z++) {
                        addBlockToRenderList(world, current, mop.blockX, mop.blockY, z);
                    }
                } else {
                    for (int x = mop.blockX - charge; x <= mop.blockX + charge; x++) {
                        addBlockToRenderList(world, current, x, mop.blockY, mop.blockZ);
                    }
                }

                break;
            }
        }

        listWorld = world;
        listTick = clientTicks;
        listX = mop.blockX;
        listY = mop.blockY;
        listZ = mop.blockZ;
        listMode = mode;
        listCharge = charge;
        listSide = side;
        listBlock = current.getBlock();
        listMeta = current.getMeta();
    }

    private void drawAll() {
        // Alpha test + typical GUI ref (e.g. 0.1) discards low-alpha fragments; translucent fill would not blend
        // correctly.
        boolean alphaTestWasOn = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        // Put these back as found; other mods draw in the same event after this
        boolean lightingWasOn = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blendWasOn = GL11.glIsEnabled(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);

        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(false);
            GL11.glColor4f(1.0f, 1.0f, 1.0f, ProjectEConfig.pulsatingOverlay ? getPulseProportion() * 0.60f : 0.35f);

            if (!renderList.isEmpty()) {
                // One draw for every box. No colour is given to the Tessellator, so the glColor4f above applies,
                // and the quads keep their order, so the blending is the same as with one draw per face.
                final Tessellator tessellator = Tessellator.instance;
                tessellator.startDrawingQuads();
                renderList.emitQuads(playerX, playerY, playerZ, new HighlightBoxes.VertexSink() {

                    @Override
                    public void addVertex(double x, double y, double z) {
                        tessellator.addVertex(x, y, z);
                    }
                });
                tessellator.draw();
            }

            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_CULL_FACE);
            if (lightingWasOn) {
                GL11.glEnable(GL11.GL_LIGHTING);
            }
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            if (!blendWasOn) {
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        } finally {
            if (alphaTestWasOn) {
                GL11.glEnable(GL11.GL_ALPHA_TEST);
            }
        }
    }

    private void addBlockToRenderList(World world, MetaBlock current, int x, int y, int z) {
        scratch.setBlock(world.getBlock(x, y, z));
        scratch.setMeta(world.getBlockMetadata(x, y, z));
        if (WorldTransmutations.matchesTarget(scratch, current)) {
            renderList.add(x, y, z);
        }
    }

    private float getPulseProportion() {
        return (float) (0.5F * Math.sin(System.currentTimeMillis() / 350.0) + 0.5F);
    }
}
