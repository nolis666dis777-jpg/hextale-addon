package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Engine hum that follows the board: quiet when empty, louder and higher-pitched when ridden and fast. */
public class HoverboardSoundInstance extends AbstractTickableSoundInstance {
    private static final float IDLE_VOLUME = 0.12f, IDLE_PITCH = 0.65f;
    private static final float RIDE_VOLUME = 0.40f, RIDE_PITCH = 0.85f;

    private final HoverboardEntity board;

    public HoverboardSoundInstance(HoverboardEntity board) {
        super(FirelightHoverboard.HOVER_LOOP.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.board = board;
        this.looping = true;
        this.delay = 0;
        this.volume = IDLE_VOLUME;
        this.pitch = IDLE_PITCH;
        this.x = board.getX();
        this.y = board.getY();
        this.z = board.getZ();
    }

    @Override
    public void tick() {
        if (board.isRemoved()) {
            stop();
            return;
        }
        this.x = board.getX();
        this.y = board.getY();
        this.z = board.getZ();

        boolean ridden = !board.getPassengers().isEmpty();
        float speed = (float) Math.min(1.8, board.visualSpeed);
        float targetVolume = ridden ? RIDE_VOLUME + speed * 0.35f : IDLE_VOLUME;
        float targetPitch = ridden ? RIDE_PITCH + speed * 0.45f : IDLE_PITCH;
        this.volume += (targetVolume - this.volume) * 0.12f; // smooth changes, no sudden jumps
        this.pitch += (targetPitch - this.pitch) * 0.12f;
    }
}
