package gtnhtweaks.modules.hands.client;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;

import gtnhtweaks.modules.hands.HandsModule;

/**
 * The animations of the main hand, kept between frames: what the player does is followed every tick, the pose of the
 * hand is made every frame from all of them at once. The item switch is apart, in every ItemRenderer, as Backhand has
 * its own for the off hand.
 */
public final class HandAnimator {

    public static final HandAnimator INSTANCE = new HandAnimator();

    /** A swing that starts this many ticks after the last one ended goes on with the combo. */
    private static final int COMBO_WINDOW = 12;
    /** Ticks to blend digging, eating and falling in and out. */
    private static final float MINING_BLEND = 3, EATING_BLEND = 4, FALL_BLEND = 6;
    private static final int LANDING_TICKS = 9;

    private long ticks;

    // swings and combos
    private boolean wasSwinging;
    private int lastSwingInt;
    private ItemKind comboKind;
    private int comboIndex;
    private Clip clip;
    private long clipStart = Long.MIN_VALUE;

    // digging
    private float mining, prevMining;
    private long miningStart;
    private ItemKind miningKind = ItemKind.EMPTY;

    // eating and drinking
    private float eating, prevEating;
    private boolean drinking;
    private long eatingStart;

    // falling and landing
    private float fall, prevFall;
    private boolean water;
    private float lastFallDistance;
    private boolean wasOnGround = true;
    private long landingStart = Long.MIN_VALUE;
    private float landingDepth;

    // sprinting
    private float sprint, prevSprint;

    // looking at the item
    private long inspectStart = Long.MIN_VALUE;

    // per frame: lag of the view and the swing of hanging items
    private long lastFrame;
    private float lastYaw, lastPitch;
    private float lagYaw, lagPitch;
    private float swingRoll, swingRollSpeed, swingPitch, swingPitchSpeed;
    private boolean hadFrame;
    /** The speed of the turn of the view and the step of this frame, for the hanging items. */
    private float lastYawSpeed, lastPitchSpeed, lastStep;

    private HandAnimator() {}

    /** Starts looking at the held item, if nothing else is going on. */
    public void inspect() {
        if (HandsModule.inspect && mining == 0 && eating == 0) inspectStart = ticks;
    }

    // ---- every tick

    public void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP player = mc.thePlayer;
        if (player == null || mc.isGamePaused()) return;
        ticks++;
        ItemStack held = player.getCurrentEquippedItem();
        ItemKind kind = ItemKind.of(held);

        boolean digging = HandsModule.mining && mc.currentScreen == null
            && mc.gameSettings.keyBindAttack.getIsKeyPressed()
            && mc.objectMouseOver != null
            && mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
        prevMining = mining;
        if (digging && mining == 0) {
            miningStart = ticks;
            miningKind = kind;
        }
        if (digging) miningKind = kind;
        mining = approach(mining, digging ? 1 : 0, 1 / MINING_BLEND);

        // a new swing: the swing counter starts over
        boolean swinging = player.isSwingInProgress;
        boolean started = swinging && (!wasSwinging || player.swingProgressInt < lastSwingInt);
        wasSwinging = swinging;
        lastSwingInt = player.swingProgressInt;
        if (started && !digging && mining == 0 && HandsModule.attackCombos) startSwing(kind);

        boolean eatingNow = false;
        if (HandsModule.eating && player.getItemInUse() != null && player.getItemInUseCount() > 0) {
            EnumAction action = player.getItemInUse()
                .getItemUseAction();
            if (action == EnumAction.eat || action == EnumAction.drink) {
                eatingNow = true;
                if (eating == 0) eatingStart = ticks;
                drinking = action == EnumAction.drink;
            }
        }
        prevEating = eating;
        eating = approach(eating, eatingNow ? 1 : 0, 1 / EATING_BLEND);

        boolean falling = HandsModule.falling && !player.onGround
            && player.motionY < -0.4
            && player.fallDistance > 2.5F
            && !player.isInWater()
            && !player.capabilities.isFlying
            && !player.isOnLadder();
        if (falling && fall == 0) water = waterBelow(mc, player);
        prevFall = fall;
        fall = approach(fall, falling ? 1 : 0, 1 / FALL_BLEND);

        if (HandsModule.landing && player.onGround && !wasOnGround && lastFallDistance > 1.5F) {
            landingStart = ticks;
            landingDepth = Math.min(1, lastFallDistance / 8);
        }
        wasOnGround = player.onGround;
        lastFallDistance = player.fallDistance;

        prevSprint = sprint;
        sprint = approach(sprint, player.isSprinting() ? 1 : 0, 0.2F);

        // anything the hand does stops the look at the item
        if (started || digging || eatingNow) inspectStart = Long.MIN_VALUE;
    }

    private void startSwing(ItemKind kind) {
        boolean goesOn = kind == comboKind && clip != null && ticks - clipStart <= clip.ticks + COMBO_WINDOW;
        comboIndex = goesOn ? (comboIndex + 1) % 3 : 0;
        comboKind = kind;
        clip = Clips.ATTACKS[kind.ordinal()][comboIndex];
        clipStart = ticks;
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
    }

    /** Whether water comes before solid ground in the 16 blocks below the player. */
    private static boolean waterBelow(Minecraft mc, EntityClientPlayerMP player) {
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        int y = MathHelper.floor_double(player.boundingBox.minY);
        for (int dy = 0; dy < 16 && y - dy > 0; dy++) {
            Material material = mc.theWorld.getBlock(x, y - dy, z)
                .getMaterial();
            if (material == Material.water) return true;
            if (material.isSolid()) return false;
        }
        return false;
    }

    // ---- what replaces vanilla

    /** Whether the swing of vanilla is left out of this frame: a swing of the combo or digging draws it instead. */
    public boolean replacesSwing() {
        return HandsModule.attackCombos || mining > 0 || prevMining > 0;
    }

    /** Whether eating or drinking of vanilla is left out of this frame. */
    public boolean replacesEating() {
        return eating > 0 || prevEating > 0;
    }

    // ---- every frame

    /** Adds the pose of the main hand for the frame. */
    public void pose(float partialTicks, ItemStack held, Pose out) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP player = mc.thePlayer;
        if (player == null) return;
        float now = ticks + partialTicks;
        float frameSeconds = frameSeconds();

        // an item held upright in the fist; blocks stay as they are, an empty hand has nothing to hold
        ItemKind heldKind = ItemKind.of(held);
        if (HandsModule.upright && heldKind != ItemKind.EMPTY && heldKind != ItemKind.BLOCK) {
            out.x += HandsModule.holdX;
            out.y += HandsModule.holdY;
            out.z += HandsModule.holdZ;
            out.pitch += HandsModule.holdPitch;
            out.yaw += HandsModule.holdYaw;
            out.roll += HandsModule.holdRoll;
        }

        // the swing of the combo
        if (clip != null && HandsModule.attackCombos) {
            float time = (now - clipStart) / clip.ticks;
            if (time >= 0 && time < 1) clip.sample(time, HandsModule.attackStrength / 100F, out);
        }

        // digging, blended in with its raised pose and out to rest
        float miningWeight = smooth(lerp(prevMining, mining, partialTicks));
        if (miningWeight > 0) {
            Clip stroke = Clips.MINING[miningKind.ordinal()];
            float time = ((now - miningStart) / stroke.ticks) % 1;
            stroke.sample(time, miningWeight * HandsModule.attackStrength / 100F, out);
        }

        // eating and drinking: at the mouth, chewing or tilting the item
        float eatingWeight = smooth(lerp(prevEating, eating, partialTicks));
        if (eatingWeight > 0) {
            float t = now - eatingStart;
            out.add(drinking ? Clips.DRINK_HOLD : Clips.EAT_HOLD, eatingWeight);
            if (drinking) {
                out.pitch += (float) Math.sin(t * Math.PI / 10) * 8 * eatingWeight;
            } else {
                out.y += (float) Math.abs(Math.sin(t * Math.PI / 4)) * 0.035F * eatingWeight;
                out.roll += (float) Math.sin(t * Math.PI / 4) * 4 * eatingWeight;
            }
        }

        // falling, and the dip of a landing
        float fallWeight = smooth(lerp(prevFall, fall, partialTicks));
        if (fallWeight > 0) {
            out.add(water ? Clips.DIVE : Clips.FALL, fallWeight);
            out.roll += (float) Math.sin(now * 0.9) * 3 * fallWeight;
        }
        float landing = (now - landingStart) / LANDING_TICKS;
        if (landing >= 0 && landing < 1) {
            float dip = (float) Math.sin(landing * Math.PI) * (1 - landing) * landingDepth;
            out.y -= 0.16F * dip;
            out.pitch -= 10 * dip;
        }

        // looking at the item
        if (inspectStart != Long.MIN_VALUE) {
            float time = (now - inspectStart) / Clips.INSPECT.ticks;
            if (time >= 0 && time < 1) Clips.INSPECT.sample(time, 1, out);
            else inspectStart = Long.MIN_VALUE;
        }

        sway(player, partialTicks, now, frameSeconds, out);
        if (HandsModule.pendulum && hangs(held)) pendulum(player, frameSeconds, out);
    }

    private float frameSeconds() {
        long nanos = System.nanoTime();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1F, (nanos - lastFrame) / 1e9F);
        lastFrame = nanos;
        return seconds;
    }

    /** The steps, the turns of the view, the breath and the lean of sprinting. */
    private void sway(EntityClientPlayerMP player, float partialTicks, float now, float seconds, Pose out) {
        // the steps, as the view bobbing of vanilla measures them
        float walked = -(player.distanceWalkedModified
            + (player.distanceWalkedModified - player.prevDistanceWalkedModified) * partialTicks);
        float bob = player.prevCameraYaw + (player.cameraYaw - player.prevCameraYaw) * partialTicks;
        float step = Math.min(1, bob * 10);
        float sprinting = smooth(lerp(prevSprint, sprint, partialTicks));
        if (HandsModule.walkSway > 0) {
            float k = step * (1 + 0.4F * sprinting) * HandsModule.walkSway / 100F;
            float phase = (float) (walked * Math.PI);
            out.x += MathHelper.sin(phase) * 0.04F * k;
            out.y -= Math.abs(MathHelper.cos(phase)) * 0.05F * k;
            out.roll += MathHelper.sin(phase) * 4 * k;
            out.yaw += MathHelper.cos(phase) * 2 * k;
            float lean = sprinting * HandsModule.walkSway / 100F;
            out.pitch += 8 * lean;
            out.x += 0.03F * lean;
            out.y -= 0.04F * lean;
        }

        // the breath when standing
        if (HandsModule.idleSway > 0) {
            float k = (1 - step) * HandsModule.idleSway / 100F;
            float time = now / 20;
            out.y += (float) Math.sin(time * 1.6) * 0.012F * k;
            out.pitch += (float) Math.sin(time * 1.6) * 0.7F * k;
            out.x += (float) Math.cos(time * 0.8) * 0.005F * k;
        }

        // the hand lags behind a turn of the view and catches up
        float yaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * partialTicks;
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        float dYaw = yaw - lastYaw, dPitch = pitch - lastPitch;
        lastYaw = yaw;
        lastPitch = pitch;
        if (!hadFrame || Math.abs(dYaw) > 90 || Math.abs(dPitch) > 90) {
            // the first frame, or a teleport of the view
            hadFrame = true;
            dYaw = dPitch = 0;
        }
        float keep = seconds <= 0 ? 1 : (float) Math.exp(-seconds / 0.12);
        lagYaw = lagYaw * keep + dYaw;
        lagPitch = lagPitch * keep + dPitch;
        if (HandsModule.cameraSway > 0) {
            float k = HandsModule.cameraSway / 100F;
            out.yaw += clamp(-lagYaw * 0.6F, 12) * k;
            out.x += clamp(-lagYaw * 0.004F, 0.08F) * k;
            out.pitch += clamp(lagPitch * 0.5F, 10) * k;
            out.y += clamp(lagPitch * 0.003F, 0.06F) * k;
        }
        lastYawSpeed = seconds > 0 ? dYaw / seconds : 0;
        lastPitchSpeed = seconds > 0 ? dPitch / seconds : 0;
        lastStep = step * MathHelper.sin((float) (walked * Math.PI));
    }

    /** A hanging item swings as a pendulum, pushed by the turns of the view, the steps and the fall. */
    private void pendulum(EntityClientPlayerMP player, float seconds, Pose out) {
        if (seconds <= 0) {
            out.roll += swingRoll;
            out.pitch += swingPitch;
            return;
        }
        float targetRoll = clamp(-lastYawSpeed * 0.06F + lastStep * 10, 40);
        float targetPitch = clamp(lastPitchSpeed * 0.05F + (float) player.motionY * 60, 35);
        // an underdamped spring: it overshoots and swings a few times
        swingRollSpeed += ((targetRoll - swingRoll) * 70 - swingRollSpeed * 5) * seconds;
        swingRoll += swingRollSpeed * seconds;
        swingPitchSpeed += ((targetPitch - swingPitch) * 70 - swingPitchSpeed * 5) * seconds;
        swingPitch += swingPitchSpeed * seconds;
        out.roll += swingRoll;
        out.pitch += swingPitch;
    }

    private static boolean hangs(ItemStack held) {
        if (held == null || held.getItem() == null) return false;
        Object name = Item.itemRegistry.getNameForObject(held.getItem());
        if (name == null) return false;
        String lower = name.toString()
            .toLowerCase(java.util.Locale.ROOT);
        for (String part : HandsModule.pendulumItems) if (lower.contains(part)) return true;
        return false;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static float clamp(float value, float limit) {
        return Math.max(-limit, Math.min(limit, value));
    }
}
