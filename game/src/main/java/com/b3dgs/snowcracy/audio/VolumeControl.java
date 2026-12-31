/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.snowcracy.audio;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.MixerGroup;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.SavedDocument;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveCodec;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Applies the volumes of the player, and keeps them for the next time, apart from the resort.
 */
final class VolumeControl
{
    /** The file of the volumes. */
    static final ResourceKey KEY = new ResourceKey("sound.json");
    /** The time a volume takes to change, in seconds. */
    private static final double FADE = 0.2;

    /** Plays the sounds. */
    private final Audio audio;
    /** The volumes. */
    private final Volumes volumes;
    /** Saves the volumes. */
    private final SavedDocument<Volumes> document;

    /**
     * Read the volumes and apply them.
     * 
     * @param context What the launcher gives the game.
     */
    VolumeControl(GameContext context)
    {
        super();
        audio = context.getAudio();
        document = new SavedDocument<>(context.getSaves(), KEY, new Codec(), new Volumes(), context.getOptions().log());
        volumes = document.get();
        apply(0);
    }

    /**
     * Get the volumes.
     * 
     * @return The volumes.
     */
    Volumes getVolumes()
    {
        return volumes;
    }

    /**
     * Apply the volumes as they are now, and keep them.
     */
    void save()
    {
        apply(FADE);
        document.set(volumes);
        document.save();
    }

    /**
     * Apply the volumes.
     * 
     * @param seconds The time it takes, in seconds.
     */
    private void apply(double seconds)
    {
        audio.getGroup(MixerGroup.MUSIC).fade(volumes.getGain(Channel.MUSIC), seconds);
        audio.getGroup(MixerGroup.EFFECTS).fade(volumes.getGain(Channel.SOUNDS), seconds);
        audio.getGroup(MixerGroup.UI).fade(volumes.getGain(Channel.SOUNDS), seconds);
    }

    /**
     * Reads and writes the volumes.
     */
    private static final class Codec implements SaveCodec<Volumes>
    {
        /**
         * Create the codec.
         */
        Codec()
        {
            super();
        }

        @Override
        public byte[] encode(Volumes value)
        {
            final StateWriter file = new StateWriter();
            value.write(file);
            return file.end();
        }

        @Override
        public Volumes decode(ResourceKey key, byte[] data)
        {
            final Volumes read = new Volumes();
            read.read(new StateReader(new JsonReader().read(data, key.path()).asObject()));
            return read;
        }
    }
}
