package gtnhtweaks.modules.hands.client;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.common.Loader;
import gtnhtweaks.GTNHTweaks;
import gtnhtweaks.common.model.EyeSpace;
import gtnhtweaks.modules.hands.HandsModule;

/**
 * The lantern of Et Futurum Requiem in the off hand of Backhand, drawn in first person as in Punchy!: the left arm
 * comes in from the bottom left corner, the lantern hangs from the fist by its chain and swings as a pendulum, pushed
 * by the turns of the view, the steps, the strafing and the punches.
 * <p>
 * Backhand draws the off hand with its own ItemRenderer, mirrored: this draws in the space of the right hand, and the
 * mirror brings it to the left. The model of the lantern is drawn by Et Futurum itself, found by reflection.
 */
public final class OffhandLantern {

    private static final String LANTERN_BLOCK = "ganymedes01.etfuturum.blocks.BlockLantern";
    private static final String LANTERN_RENDERER = "ganymedes01.etfuturum.client.renderer.block.BlockLanternRenderer";

    /** The fist in the space of the arm drawn by renderFirstPersonArm: its rotation point and the hand, in blocks. */
    private static final float FIST_X = -0.43F, FIST_Y = 0.66F, FIST_Z = 0F;
    /** The top of the chain of the model of Et Futurum, which hangs from the fist. */
    private static final float TOP_X = 0.5F, TOP_Y = 0.6875F, TOP_Z = 0.5F;
    /** How hard the lantern is pulled back under the fist, how fast its swing dies down, and the most it swings. */
    private static final float STIFFNESS = 40, DAMPING = 2.6F, LIMIT = 0.85F;
    /** Looking down, the part of the pitch the lantern follows away from the screen down, and the most (degrees). */
    private static final float PITCH_FOLLOW = 0.35F, PITCH_MOST = 25;

    private static boolean looked;
    private static Method drawModel;
    private static final RenderBlocks RENDER_BLOCKS = new RenderBlocks();

    /** The swing, toward the right of the screen and toward the eyes, as fractions of the hanging length. */
    private static float side, back, sideSpeed, backSpeed;
    /** Smoothed motion of the player: positions change once a tick only. */
    private static float velocityX, velocityZ, turning, tipping;
    private static double lastX, lastZ;
    private static float lastYaw, lastPitch, lastSwing, lastWalk;
    private static long lastTime;
    private static boolean started;

    private OffhandLantern() {}

    /** Whether the stack is a lantern of Et Futurum, and it can be drawn. */
    public static boolean isLantern(ItemStack stack) {
        if (stack == null || stack.getItem() == null || !find()) return false;
        Block block = Block.getBlockFromItem(stack.getItem());
        for (Class<?> type = block == null ? null : block.getClass(); type != null
            && type != Block.class; type = type.getSuperclass()) {
            if (LANTERN_BLOCK.equals(type.getName())) return true;
        }
        return false;
    }

    private static boolean find() {
        if (!looked) {
            looked = true;
            if (Loader.isModLoaded("etfuturum")) {
                try {
                    drawModel = Class.forName(LANTERN_RENDERER)
                        .getMethod("drawLanternModel", RenderBlocks.class, Block.class, int.class);
                } catch (ReflectiveOperationException | LinkageError e) {
                    GTNHTweaks.LOG.info(
                        "The lantern model of Et Futurum Requiem was not found, the lantern in the "
                            + "off hand is drawn by Backhand");
                }
            }
        }
        return drawModel != null;
    }

    /**
     * Draws the arm and the lantern in place of the off hand renderer.
     *
     * @param equip the equip progress of the renderer, 0 lowered out of view to 1 raised
     * @return false if nothing was drawn and the renderer must draw as usual
     */
    public static boolean render(EntityClientPlayerMP player, ItemStack lantern, float partialTicks, float equip) {
        Render render = RenderManager.instance.getEntityRenderObject(player);
        if (!(render instanceof RenderPlayer)) return false;
        Minecraft mc = Minecraft.getMinecraft();
        float swingProgress = player.getSwingProgress(partialTicks);
        update(player, partialTicks, swingProgress);

        // as vanilla: the item light turned with the view, the lag of the arm, the light of the place
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        GL11.glPushMatrix();
        GL11.glRotatef(pitch, 1F, 0F, 0F);
        GL11.glRotatef(
            player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * partialTicks,
            0F,
            1F,
            0F);
        RenderHelper.enableStandardItemLighting();
        GL11.glPopMatrix();
        float armPitch = player.prevRenderArmPitch + (player.renderArmPitch - player.prevRenderArmPitch) * partialTicks;
        float armYaw = player.prevRenderArmYaw + (player.renderArmYaw - player.prevRenderArmYaw) * partialTicks;
        GL11.glRotatef((player.rotationPitch - armPitch) * 0.1F, 1F, 0F, 0F);
        GL11.glRotatef((player.rotationYaw - armYaw) * 0.1F, 0F, 1F, 0F);
        int light = mc.theWorld.getLightBrightnessForSkyBlocks(
            MathHelper.floor_double(player.posX),
            MathHelper.floor_double(player.posY),
            MathHelper.floor_double(player.posZ),
            0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GL11.glColor4f(1F, 1F, 1F, 1F);

        // the empty hand of vanilla with its punch, lower and out to the corner as in Punchy!
        GL11.glPushMatrix();
        float swingSine = MathHelper.sin(swingProgress * (float) Math.PI);
        float swingRoot = MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI);
        GL11.glTranslatef(
            -swingRoot * 0.3F,
            MathHelper.sin(MathHelper.sqrt_float(swingProgress) * (float) Math.PI * 2F) * 0.4F,
            -swingSine * 0.4F);
        GL11.glTranslatef(
            0.64F + HandsModule.lanternX,
            -0.6F + HandsModule.lanternY - (1F - equip) * 0.6F,
            -0.72F + HandsModule.lanternZ);
        GL11.glRotatef(45F, 0F, 1F, 0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glRotatef(swingRoot * 70F, 0F, 1F, 0F);
        GL11.glRotatef(-MathHelper.sin(swingProgress * swingProgress * (float) Math.PI) * 20F, 0F, 0F, 1F);
        mc.getTextureManager()
            .bindTexture(player.getLocationSkin());
        GL11.glTranslatef(-1F, 3.6F, 3.5F);
        GL11.glRotatef(120F, 0F, 0F, 1F);
        GL11.glRotatef(200F, 1F, 0F, 0F);
        GL11.glRotatef(-135F, 0F, 1F, 0F);
        GL11.glTranslatef(5.6F, 0F, 0F);
        ((RenderPlayer) render).renderFirstPersonArm(player);

        GL11.glTranslatef(FIST_X, FIST_Y, FIST_Z);
        drawLantern(lantern, pitch);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
        RenderHelper.disableStandardItemLighting();
        return true;
    }

    /** Hangs the lantern from the current origin, down the screen tilted by the swing, and draws it lit. */
    private static void drawLantern(ItemStack lantern, float pitch) {
        Block block = Block.getBlockFromItem(lantern.getItem());
        double time = Minecraft.getSystemTime() / 1000.0;
        float x = side + 0.02F * (float) Math.sin(time * 1.3), z = back + 0.015F * (float) Math.sin(time * 0.9 + 1);
        // looking down it hangs a little toward the world below, away from the eyes
        double tip = Math.toRadians(Math.max(-PITCH_MOST, Math.min(PITCH_MOST, pitch * PITCH_FOLLOW)));
        float y = (float) (-Math.cos(tip) - z * Math.sin(tip));
        z = (float) (z * Math.cos(tip) - Math.sin(tip));

        // the way up the chain, in the space of the arm: the model's +y is turned onto it
        EyeSpace eye = EyeSpace.current();
        float[] down = eye.direction(x, y, z);
        float length = (float) Math.sqrt(down[0] * down[0] + down[1] * down[1] + down[2] * down[2]);
        if (length <= 0) return;
        float ux = -down[0] / length, uy = -down[1] / length, uz = -down[2] / length;
        float axis = (float) Math.sqrt(ux * ux + uz * uz);
        if (axis > 1e-5F) {
            GL11.glRotatef((float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, uy)))), uz / axis, 0, -ux / axis);
        } else if (uy < 0) {
            GL11.glRotatef(180, 1, 0, 0);
        }
        // a corner a little toward the eyes, as it turns on its chain
        float[] toEye = EyeSpace.current()
            .point(0, 0, 0);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(toEye[0], toEye[2])) + 25F, 0F, 1F, 0F);
        float size = HandsModule.lanternSize;
        GL11.glScalef(size, size, size);
        GL11.glTranslatef(-TOP_X, -TOP_Y, -TOP_Z);

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        // the mirror of Backhand turns the faces around
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_F(1F, 1F, 1F);
        t.setBrightness(0x00F000F0);
        try {
            drawModel.invoke(null, RENDER_BLOCKS, block, 0);
        } catch (ReflectiveOperationException | RuntimeException e) {
            GTNHTweaks.LOG.warn("Failed to draw the lantern of Et Futurum Requiem, it is drawn by Backhand now", e);
            drawModel = null;
        }
        t.draw();
        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
        if (lighting) GL11.glEnable(GL11.GL_LIGHTING);
    }

    /** Steps the pendulum to the current frame. */
    private static void update(EntityClientPlayerMP player, float partialTicks, float swingProgress) {
        long now = System.nanoTime();
        float walk = player.prevDistanceWalkedModified
            + (player.distanceWalkedModified - player.prevDistanceWalkedModified) * partialTicks;
        float dt = (now - lastTime) / 1e9F;
        if (!started || dt > 1F) {
            // first drawn, or drawn again after a while: hanging still
            started = true;
            side = back = sideSpeed = backSpeed = velocityX = velocityZ = turning = tipping = 0;
            lastX = player.posX;
            lastZ = player.posZ;
            lastYaw = player.rotationYaw;
            lastPitch = player.rotationPitch;
            lastSwing = swingProgress;
            lastWalk = walk;
            lastTime = now;
            return;
        }
        if (dt <= 0) return;
        dt = Math.min(dt, 0.05F);
        lastTime = now;
        float strength = HandsModule.lanternSwing;

        float smooth = 1 - (float) Math.exp(-dt * 8);
        velocityX += ((float) (player.posX - lastX) / dt - velocityX) * smooth;
        velocityZ += ((float) (player.posZ - lastZ) / dt - velocityZ) * smooth;
        turning += (MathHelper.wrapAngleTo180_float(player.rotationYaw - lastYaw) / dt - turning) * smooth;
        tipping += ((player.rotationPitch - lastPitch) / dt - tipping) * smooth;
        lastX = player.posX;
        lastZ = player.posZ;
        lastYaw = player.rotationYaw;
        lastPitch = player.rotationPitch;

        // turning right it lags to the left, strafing too; walking forward it trails toward the eyes
        double yaw = Math.toRadians(player.rotationYaw);
        float lookX = (float) -Math.sin(yaw), lookZ = (float) Math.cos(yaw);
        float forward = velocityX * lookX + velocityZ * lookZ;
        float sideways = velocityX * -lookZ + velocityZ * lookX;
        float wantedSide = clamp((-sideways * 0.06F - turning * 0.003F) * strength, LIMIT);
        float wantedBack = clamp((forward * 0.05F + tipping * 0.002F) * strength, LIMIT);

        // every step knocks it a little to the side, each foot the other way
        float stepped = walk - lastWalk;
        lastWalk = walk;
        if (stepped > 0) sideSpeed += MathHelper.cos(walk * (float) Math.PI) * stepped * 9F * strength;
        // a punch throws it forward and to the side
        if (swingProgress > 0 && lastSwing == 0) {
            backSpeed -= 1.6F * strength;
            sideSpeed += 0.8F * strength;
        }
        lastSwing = swingProgress;

        backSpeed += ((wantedBack - back) * STIFFNESS - backSpeed * DAMPING) * dt;
        sideSpeed += ((wantedSide - side) * STIFFNESS - sideSpeed * DAMPING) * dt;
        back = clamp(back + backSpeed * dt, LIMIT);
        side = clamp(side + sideSpeed * dt, LIMIT);
    }

    private static float clamp(float value, float limit) {
        return Math.max(-limit, Math.min(limit, value));
    }
}
