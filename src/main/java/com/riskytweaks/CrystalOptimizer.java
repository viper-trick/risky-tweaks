package com.riskytweaks;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/**
 * Removes a crystal on the client as soon as the player hits it, instead of one round trip later.
 * If the server does not remove it too, it is put back.
 */
public final class CrystalOptimizer {
    private static Setting<Boolean> setting;
    private static final List<Hidden> HIDDEN = new ArrayList<>();

    private static final class Hidden {
        final EndCrystal crystal;
        final ClientLevel level;
        int ticksLeft;

        Hidden(EndCrystal crystal, ClientLevel level, int ticksLeft) {
            this.crystal = crystal;
            this.level = level;
            this.ticksLeft = ticksLeft;
        }
    }

    private CrystalOptimizer() {}

    static void register(AddonContext addon) {
        setting = addon.toggle("crystal_optimizer", "Crystal Optimizer", false)
            .tooltip("An End Crystal disappears the moment you hit it, without waiting for the server. "
                + "It comes back if the server did not accept the hit.")
            .enabledWhen(() -> RiskyTweaks.canUse(Feature.CRYSTAL_OPTIMIZER));
    }

    /** After the attack was sent to the server. */
    public static void afterAttack(LocalPlayer player, Entity target) {
        if (!(target instanceof EndCrystal crystal) || crystal.isRemoved()) return;
        if (!setting.get() || !RiskyTweaks.canUse(Feature.CRYSTAL_OPTIMIZER)) return;
        if (!(crystal.level() instanceof ClientLevel level) || !canBreak(player)) return;
        HIDDEN.add(new Hidden(crystal, level, waitTicks(player)));
        level.removeEntity(crystal.getId(), Entity.RemovalReason.DISCARDED);
    }

    /** The server removed these entities, so hiding them was right. */
    public static void onServerRemoved(it.unimi.dsi.fastutil.ints.IntList ids) {
        if (!HIDDEN.isEmpty()) HIDDEN.removeIf(h -> ids.contains(h.crystal.getId()));
    }

    static void tick() {
        if (HIDDEN.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        HIDDEN.removeIf(h -> {
            if (h.level != level) return true;
            if (--h.ticksLeft > 0) return false;
            putBack(h);
            return true;
        });
    }

    static void clear() {
        HIDDEN.clear();
    }

    private static void putBack(Hidden hidden) {
        EndCrystal old = hidden.crystal;
        if (hidden.level.getEntity(old.getId()) != null) return;
        EndCrystal crystal = new EndCrystal(hidden.level, old.getX(), old.getY(), old.getZ());
        crystal.setId(old.getId());
        crystal.setUUID(old.getUUID());
        crystal.setShowBottom(old.showsBottom());
        crystal.setBeamTarget(old.getBeamTarget());
        crystal.time = old.time;
        hidden.level.addEntity(crystal);
    }

    /** Half a second plus twice the ping, so a slow connection does not make crystals flicker. */
    private static int waitTicks(LocalPlayer player) {
        PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
        int ping = info == null ? 0 : Math.clamp(info.getLatency(), 0, 2000);
        return 10 + ping * 2 / 50;
    }

    /**
     * A hit without damage (Weakness and no weapon) does not break a crystal. The attack damage
     * attribute is not sent to the client, so it is worked out from the item and the effects.
     */
    private static boolean canBreak(LocalPlayer player) {
        double[] damage = {1.0};
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE.unwrapKey().orElseThrow())
                && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) damage[0] += modifier.amount();
        });
        MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
        MobEffectInstance weakness = player.getEffect(MobEffects.WEAKNESS);
        if (strength != null) damage[0] += 3.0 * (strength.getAmplifier() + 1);
        if (weakness != null) damage[0] -= 4.0 * (weakness.getAmplifier() + 1);
        return damage[0] > 0;
    }
}
