package com.firelight.hoverboard.client;

import com.firelight.hoverboard.HoverboardEntity;
import net.minecraft.client.Minecraft;

/** Client-only helper, kept separate so the entity class never touches client classes directly. */
public class ClientSounds {
    public static void startLoop(HoverboardEntity board) {
        Minecraft.getInstance().getSoundManager().play(new HoverboardSoundInstance(board));
    }
}
