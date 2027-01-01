package com.skylark193.lava_infused_redux.fe;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * Per-face Forge Energy role for generators and batteries, cycled in-world by
 * sneak-right-clicking a face or clicking the face row in the GUI's side configuration
 * fly-out. One value per side, persisted with the block entity.
 *
 * <ul>
 *   <li>{@link #INPUT}: the face accepts energy pushed into it (up to the tier's
 *       transfer rate); pushing out of this face is refused.</li>
 *   <li>{@link #OUTPUT}: the face supplies energy — the machine pushes into adjacent
 *       handlers (cables, batteries, other mods' machines) each tick, and adjacent
 *       handlers may also extract through it; pushing energy <i>into</i> this face is
 *       refused.</li>
 *   <li>{@link #OFF}: the face exposes no energy handler at all.</li>
 *   <li>{@link #IN_OUT}: the face both accepts pushes and lets neighbours extract.
 *       Batteries default to this. Safeguard: a block's own per-tick push only ever
 *       uses pure {@link #OUTPUT} faces, so an IN_OUT face receives and answers
 *       extraction but never actively feeds the network it sits on.</li>
 * </ul>
 *
 * <p><b>Generators only ever use {@link #OUTPUT} and {@link #OFF}</b> — a generator is
 * a source, never a sink; its faces refuse every incoming insert regardless of mode
 * (saved INPUT/IN_OUT faces are normalised to OUTPUT on load).</p>
 *
 * <p>Ordinal order is load-bearing: the per-face config is packed two bits per side
 * (see {@link #pack}), so the four modes must keep these four
 * ordinals. Existing saved blocks keep working unchanged.</p>
 */
public enum EnergyIoMode {
    INPUT,
    OUTPUT,
    OFF,
    IN_OUT;

    /** The next mode in the battery click cycle: INPUT → OUTPUT → IN_OUT → OFF → INPUT. */
    public EnergyIoMode next() {
        return switch (this) {
            case INPUT -> OUTPUT;
            case OUTPUT -> IN_OUT;
            case IN_OUT -> OFF;
            case OFF -> INPUT;
        };
    }

    /**
     * The generator click cycle: OUTPUT → OFF → OUTPUT. Generators are sources only, so
     * the input-side modes are never offered (any legacy INPUT/IN_OUT face lands back on
     * OUTPUT from here).
     */
    public EnergyIoMode outputOnlyNext() {
        return this == OUTPUT ? OFF : OUTPUT;
    }

    /** True when this face may receive energy from a neighbour. */
    public boolean canAccept() {
        return this == INPUT || this == IN_OUT;
    }

    /** True when a neighbour may extract energy through this face. */
    public boolean canGive() {
        return this == OUTPUT || this == IN_OUT;
    }

    /** True when the block itself pushes energy out through this face each tick. */
    public boolean isPushFace() {
        return this == OUTPUT;
    }

    public Component displayName() {
        return Component.translatable("lava_infused_redux.fe.io." + name().toLowerCase(Locale.ROOT));
    }

    /** Decode one face's mode out of a packed six-face config (see {@link #pack}). */
    public static EnergyIoMode fromPacked(final int packed, final int faceOrdinal) {
        return values()[(packed >> (2 * faceOrdinal)) & 3];
    }

    /** Pack six per-face modes (array indexed by {@code Direction.ordinal()}) into one int. */
    public static int pack(final EnergyIoMode[] modes) {
        int packed = 0;
        for (int i = 0; i < modes.length; i++) {
            packed |= modes[i].ordinal() << (2 * i);
        }
        return packed;
    }

    /** Restore a packed six-face config into {@code into} (indexed by {@code Direction.ordinal()}). */
    public static void unpack(final int packed, final EnergyIoMode[] into) {
        for (int i = 0; i < into.length; i++) {
            into[i] = fromPacked(packed, i);
        }
    }

    /** The packed value of a fresh six-face config with every face set to {@code mode}. */
    public static int packAll(final EnergyIoMode mode) {
        return pack(new EnergyIoMode[]{mode, mode, mode, mode, mode, mode});
    }
}
