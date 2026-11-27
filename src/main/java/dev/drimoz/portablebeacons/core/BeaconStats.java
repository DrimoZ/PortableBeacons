package dev.drimoz.portablebeacons.core;

import net.minecraft.resources.ResourceKey;

import java.util.Map;
import java.util.Set;

/**
 * A beacon tier's stats after its augments have been applied. Produced by {@link BeaconResolver} and
 * consumed by the ticking logic, the GUI and the tooltip alike, so the number the player reads is
 * always the number the server charges.
 *
 * @param effectSlots      configurable effect slots
 * @param augmentSlots     unlocked augment slots
 * @param range            aura radius in blocks
 * @param fuelCapacity     buffer size in fuel units
 * @param maxAmplifier     highest amplifier any effect may reach
 * @param fuelMultiplier   global factor on consumption (Efficiency lowers it)
 * @param allowedAuraModes aura modes the player may pick
 * @param effectAmplifierBonus per effect, levels added to {@code maxAmplifier} by targeted augments
 * @param effectCostMultipliers per effect, factors on its cost from targeted augments
 * @param solarChargePerSecond fuel units gained per second under open daylight sky
 * @param lingerSeconds        seconds added to every effect the beacon applies
 * @param lastStandLevel       Resistance level granted when the carrier drops low; 0 for none
 * @param markHostiles         1 makes monsters in reach glow, 2 slows them too; 0 for none
 * @param ignoresEffectCaps    the tier's {@code ignore_effect_caps}: effects' own ceilings do not apply
 */
public record BeaconStats(
        int effectSlots,
        int augmentSlots,
        double range,
        int fuelCapacity,
        int maxAmplifier,
        double fuelMultiplier,
        double auraCostMultiplier,
        int freeEffectSlots,
        double movingCostMultiplier,
        double stillCostMultiplier,
        Set<AuraMode> allowedAuraModes,
        boolean hideParticles,
        boolean hideIcon,
        Map<ResourceKey<BeaconEffectDef>, Integer> effectAmplifierBonus,
        Map<ResourceKey<BeaconEffectDef>, Double> effectCostMultipliers,
        double solarChargePerSecond,
        int lingerSeconds,
        int lastStandLevel,
        int markHostiles,
        boolean ignoresEffectCaps
) {
    public BeaconStats {
        effectAmplifierBonus = Map.copyOf(effectAmplifierBonus);
        effectCostMultipliers = Map.copyOf(effectCostMultipliers);
    }

    /** Stats with no per-effect adjustment, which is what a beacon without targeted augments has. */
    public BeaconStats(int effectSlots, int augmentSlots, double range, int fuelCapacity, int maxAmplifier,
                       double fuelMultiplier, double auraCostMultiplier, int freeEffectSlots,
                       double movingCostMultiplier, double stillCostMultiplier, Set<AuraMode> allowedAuraModes,
                       boolean hideParticles, boolean hideIcon) {
        this(effectSlots, augmentSlots, range, fuelCapacity, maxAmplifier, fuelMultiplier, auraCostMultiplier,
                freeEffectSlots, movingCostMultiplier, stillCostMultiplier, allowedAuraModes, hideParticles,
                hideIcon, Map.of(), Map.of(), 0.0, 0, 0, 0, false);
    }

    /**
     * These stats under a server's rules: every cost scaled by {@code costFactor}, and the aura's
     * reach capped at {@code rangeCap} - 0 for no cap.
     *
     * <p>Applied after the augments, never before, so a cap is a cap: a Range augment cannot carry a
     * beacon past it, and the screen shows the capped figure because it reads these same stats.
     */
    public BeaconStats withServerRules(double costFactor, double rangeCap) {
        double cappedRange = rangeCap > 0.0 ? Math.min(range, rangeCap) : range;
        return new BeaconStats(effectSlots, augmentSlots, cappedRange, fuelCapacity, maxAmplifier,
                fuelMultiplier * Math.max(0.0, costFactor), auraCostMultiplier, freeEffectSlots,
                movingCostMultiplier, stillCostMultiplier, allowedAuraModes, hideParticles, hideIcon,
                effectAmplifierBonus, effectCostMultipliers, solarChargePerSecond, lingerSeconds,
                lastStandLevel, markHostiles, ignoresEffectCaps);
    }

    /** The level ceiling for one effect: the beacon's, plus whatever a targeted augment adds. */
    public int maxAmplifierFor(ResourceKey<BeaconEffectDef> effect) {
        return Math.clamp(maxAmplifier + effectAmplifierBonus.getOrDefault(effect, 0), 0, MAX_AMPLIFIER);
    }

    /**
     * The level one effect can actually be set to on this beacon: the beacon's ceiling, and the
     * effect's own unless the tier waives it. One method because the screen, the resolver and
     * sanitize each worked this out inline - four copies that a waiver would have to reach alike.
     */
    public int amplifierCap(BeaconEffectDef def, ResourceKey<BeaconEffectDef> effect) {
        return ignoresEffectCaps ? maxAmplifierFor(effect) : Math.min(def.maxAmplifier(), maxAmplifierFor(effect));
    }

    public double costMultiplierFor(ResourceKey<BeaconEffectDef> effect) {
        return effectCostMultipliers.getOrDefault(effect, 1.0);
    }
    /**
     * The most effect slots a beacon can ever have, however generous the tier and the augments.
     *
     * <p>Lives here rather than in the screen because it is not only a drawing limit: an effect
     * beyond what the screen lays out would still be resolved, charged and kept by sanitize — paid
     * for and invisible. The cap belongs where the number is decided, so the two cannot disagree.
     */
    public static final int MAX_EFFECT_SLOTS = 8;

    /**
     * The highest amplifier anything may reach - level X. One ceiling for the codecs, the resolver
     * and the menu, so a datapack that raises an effect's cap is not silently clamped somewhere else.
     */
    public static final int MAX_AMPLIFIER = 9;

    /**
     * Augment slots a beacon carries; a tier unlocks up to this many. The container layout puts fuel
     * first precisely so this can grow without moving anyone's saved augments.
     */
    public static final int MAX_AUGMENT_SLOTS = 8;

    public boolean allows(AuraMode mode) {
        return allowedAuraModes.contains(mode);
    }
}
