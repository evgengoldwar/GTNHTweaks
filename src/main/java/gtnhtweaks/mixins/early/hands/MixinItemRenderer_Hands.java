package gtnhtweaks.mixins.early.hands;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import gtnhtweaks.modules.hands.HandsModule;
import gtnhtweaks.modules.hands.client.HandAnimator;
import gtnhtweaks.modules.hands.client.ItemSwitchMotion;
import gtnhtweaks.modules.hands.client.OffhandLantern;
import gtnhtweaks.modules.hands.client.Pose;

/**
 * The animations of the hands in first person, in the renderers of vanilla and Forge, which keep their swing, use and
 * multipass rendering: one pose is added around the grip after the lag of the camera and before the map, item and
 * empty hand. In the main hand the swing and the eating of vanilla are left out of the frame while the module draws
 * them, and put back after. With an item in the main hand the arm is drawn under it too, as with an empty hand.
 */
@Mixin(ItemRenderer.class)
public class MixinItemRenderer_Hands {

    @Shadow
    private float equippedProgress;
    @Shadow
    private float prevEquippedProgress;
    @Shadow
    private ItemStack itemToRender;

    // Per renderer, so Backhand's second ItemRenderer has its own switch and matrix scope.
    @Unique
    private final ItemSwitchMotion.Pose gtnhtweaks$switchPose = new ItemSwitchMotion.Pose();
    @Unique
    private final ItemSwitchMotion.Transition gtnhtweaks$switchTransition = new ItemSwitchMotion.Transition();
    @Unique
    private final Pose gtnhtweaks$pose = new Pose();
    @Unique
    private boolean gtnhtweaks$switchActive;
    @Unique
    private boolean gtnhtweaks$matrix;
    @Unique
    private boolean gtnhtweaks$swingSaved, gtnhtweaks$useSaved;
    @Unique
    private float gtnhtweaks$swing, gtnhtweaks$prevSwing;
    @Unique
    private int gtnhtweaks$useCount;

    @Unique
    private static boolean gtnhtweaks$animateSwitch() {
        return HandsModule.itemSwitching && HandsModule.itemSwitchStrength > 0;
    }

    @ModifyConstant(method = "updateEquippedItem", constant = @Constant(floatValue = 0.4F), require = 1)
    private float gtnhtweaks$equipSpeed(float vanilla) {
        return gtnhtweaks$animateSwitch() ? ItemSwitchMotion.step(HandsModule.itemSwitchSpeed) : vanilla;
    }

    @Inject(method = "updateEquippedItem", at = @At("RETURN"), require = 1)
    private void gtnhtweaks$trackSwitch(CallbackInfo ci) {
        if (gtnhtweaks$animateSwitch()) {
            gtnhtweaks$switchTransition.tick(prevEquippedProgress, equippedProgress);
        } else {
            gtnhtweaks$switchTransition.reset();
        }
    }

    /** Local 2 is the interpolated equip progress, immediately after the partialTicks argument. */
    @ModifyVariable(method = "renderItemInFirstPerson", at = @At(value = "STORE", ordinal = 0), index = 2, require = 1)
    private float gtnhtweaks$replaceEquip(float progress, float partialTicks) {
        gtnhtweaks$switchActive = false;
        if (!gtnhtweaks$animateSwitch()) return progress;
        gtnhtweaks$switchTransition
            .sample(progress, partialTicks, HandsModule.itemSwitchStrength, gtnhtweaks$switchPose);
        gtnhtweaks$switchActive = !gtnhtweaks$switchPose.isRest();
        // Suppress vanilla's vertical lowering in all three branches: item, empty hand and map.
        return 1F;
    }

    /**
     * The lantern of Et Futurum in the off hand of Backhand is drawn whole by {@link OffhandLantern}, as in Punchy!. If
     * Et Futurum's own held lantern pose took the stack first, the stack is null here and its pose is kept.
     */
    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"), cancellable = true, require = 1)
    private void gtnhtweaks$offhandLantern(float partialTicks, CallbackInfo ci) {
        if (!HandsModule.offhandLantern || gtnhtweaks$isMainHand() || !OffhandLantern.isLantern(itemToRender)) return;
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (player == null || player.isInvisible()) return;
        float equip = prevEquippedProgress + (equippedProgress - prevEquippedProgress) * partialTicks;
        if (OffhandLantern.render(player, itemToRender, partialTicks, equip)) ci.cancel();
    }

    @Unique
    private boolean gtnhtweaks$isMainHand() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.entityRenderer != null && mc.entityRenderer.itemRenderer == (Object) this;
    }

    /** After camera lag, before any map, item or empty-hand branch; no dependency on GL call redirects. */
    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;itemToRender:Lnet/minecraft/item/ItemStack;",
            ordinal = 0),
        require = 1)
    private void gtnhtweaks$begin(float partialTicks, CallbackInfo ci) {
        Pose pose = gtnhtweaks$pose.clear();
        if (gtnhtweaks$switchActive) {
            ItemSwitchMotion.Pose sw = gtnhtweaks$switchPose;
            pose.x += sw.x;
            pose.y += sw.y;
            pose.z += sw.z;
            pose.pitch += sw.pitch;
            pose.yaw += sw.yaw;
            pose.roll += sw.roll;
        }
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (player != null && gtnhtweaks$isMainHand()) {
            HandAnimator animator = HandAnimator.INSTANCE;
            animator.pose(partialTicks, itemToRender, pose);
            if (animator.replacesSwing()) {
                gtnhtweaks$swing = player.swingProgress;
                gtnhtweaks$prevSwing = player.prevSwingProgress;
                player.swingProgress = player.prevSwingProgress = 0;
                gtnhtweaks$swingSaved = true;
            }
            if (animator.replacesEating()) {
                AccessorEntityPlayer_Hands use = (AccessorEntityPlayer_Hands) player;
                gtnhtweaks$useCount = use.gtnhtweaks$getItemInUseCount();
                use.gtnhtweaks$setItemInUseCount(0);
                gtnhtweaks$useSaved = true;
            }
        }
        gtnhtweaks$matrix = !pose.isRest();
        if (!gtnhtweaks$matrix) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(pose.x, pose.y, pose.z);
        // Turn around the grip at vanilla's held-item origin, not around the camera.
        GL11.glTranslatef(0.56F, -0.52F, -0.72F);
        GL11.glRotatef(pose.roll, 0F, 0F, 1F);
        GL11.glRotatef(pose.yaw, 0F, 1F, 0F);
        GL11.glRotatef(pose.pitch, 1F, 0F, 0F);
        GL11.glTranslatef(-0.56F, 0.52F, 0.72F);
    }

    /**
     * The arm as vanilla draws an empty hand, without its swing, moved so its fist is at the grip of the item: inside
     * the pose of the hand, so it follows every animation.
     */
    @Unique
    private void gtnhtweaks$drawArm(EntityClientPlayerMP player) {
        Render render = RenderManager.instance.getEntityRenderObject(player);
        if (!(render instanceof RenderPlayer)) return;
        GL11.glPushMatrix();
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glTranslatef(0.64F + HandsModule.armX, -0.6F + HandsModule.armY, -0.72F + HandsModule.armZ);
        GL11.glRotatef(45F, 0F, 1F, 0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(player.getLocationSkin());
        GL11.glTranslatef(-1F, 3.6F, 3.5F);
        GL11.glRotatef(120F, 0F, 0F, 1F);
        GL11.glRotatef(200F, 1F, 0F, 0F);
        GL11.glRotatef(-135F, 0F, 1F, 0F);
        GL11.glTranslatef(5.6F, 0F, 0F);
        ((RenderPlayer) render).renderFirstPersonArm(player);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    /** Restore before RETURN hooks such as Backhand render the other hand. */
    @Inject(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/RenderHelper;disableStandardItemLighting()V"),
        require = 1)
    private void gtnhtweaks$end(float partialTicks, CallbackInfo ci) {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (HandsModule.showArm && player != null
            && itemToRender != null
            && itemToRender.getItem() != Items.filled_map
            && !player.isInvisible()
            && gtnhtweaks$isMainHand()) gtnhtweaks$drawArm(player);
        if (gtnhtweaks$swingSaved && player != null) {
            player.swingProgress = gtnhtweaks$swing;
            player.prevSwingProgress = gtnhtweaks$prevSwing;
        }
        if (gtnhtweaks$useSaved && player != null) {
            ((AccessorEntityPlayer_Hands) player).gtnhtweaks$setItemInUseCount(gtnhtweaks$useCount);
        }
        gtnhtweaks$swingSaved = gtnhtweaks$useSaved = false;
        if (!gtnhtweaks$matrix) return;
        GL11.glPopMatrix();
        gtnhtweaks$matrix = false;
    }
}
