package com.firelight.hoverboard;

import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

/** The zapper's look: pink smoke. */
public final class ZapperFx {
    private ZapperFx() {}

    /** A big soft puff of pink smoke: the muzzle puff and the impact cloud. */
    public static final DustParticleOptions PINK_SMOKE = new DustParticleOptions(new Vector3f(1.0f, 0.34f, 0.76f), 2.6f);
    /** The thinner pink smoke the bolt leaves along its path. */
    public static final DustParticleOptions PINK_TRAIL = new DustParticleOptions(new Vector3f(1.0f, 0.30f, 0.72f), 1.5f);
    /** Teal flecks, from the paint on the barrel. */
    public static final DustParticleOptions TEAL_FLECK = new DustParticleOptions(new Vector3f(0.25f, 0.90f, 0.80f), 1.0f);
}
