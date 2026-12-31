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

import java.util.Arrays;

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.ShortSound;

/**
 * Plays the ambiences, each as loud as what is around the player asks. They come and go slowly.
 */
final class Backdrop
{
    /** The time a sound takes to come or to go, in seconds. */
    static final double FADE = 1.5;
    /** The most important sounds: an effect never takes their place. */
    private static final int PRIORITY = 90;
    /** The change of a level that cannot be heard. */
    private static final double SMALL = 0.02;
    /** The ambiences. */
    private static final Ambience[] SOUNDS = Ambience.values();

    /** Plays the sounds. */
    private final Audio audio;
    /** The sounds. */
    private final SoundBank bank;
    /** The voice of each sound. */
    private final int[] voices = new int[SOUNDS.length];
    /** The time since each sound went silent, in seconds. */
    private final double[] silences = new double[SOUNDS.length];

    /**
     * Create the ambiences, not heard yet.
     * 
     * @param audio Plays the sounds.
     * @param bank The sounds.
     */
    Backdrop(Audio audio, SoundBank bank)
    {
        super();
        this.audio = audio;
        this.bank = bank;
        Arrays.fill(voices, AudioBackend.NO_VOICE);
    }

    /**
     * Follow what is around the player.
     * 
     * @param around What is around, <code>null</code> for nothing.
     * @param share What is heard of it, from 0 to 1.
     * @param seconds The time since the last call, in seconds.
     */
    void update(Around around, double share, double seconds)
    {
        for (int i = 0; i < SOUNDS.length; i++)
        {
            final ShortSound sound = bank.get(SOUNDS[i]);
            if (sound != null)
            {
                follow(i, sound, around == null ? 0 : share * SOUNDS[i].getLevel(around), seconds);
            }
        }
    }

    /**
     * Follow the level of a sound.
     * 
     * @param index The index of the sound.
     * @param sound The sound.
     * @param level Its level.
     * @param seconds The time since the last call, in seconds.
     */
    private void follow(int index, ShortSound sound, double level, double seconds)
    {
        final boolean heard = level >= SMALL;
        final boolean playing = voices[index] != AudioBackend.NO_VOICE && audio.isPlaying(voices[index]);
        if (heard)
        {
            silences[index] = 0;
            if (!playing)
            {
                sound.setGain(0);
                voices[index] = audio.play(sound, PRIORITY);
            }
            if (Math.abs(sound.getGain() - level) >= SMALL)
            {
                sound.fade(level, FADE);
            }
        }
        else if (playing)
        {
            if (sound.getGain() > 0)
            {
                sound.fade(0, FADE);
            }
            silences[index] += seconds;
            if (silences[index] > FADE)
            {
                audio.stop(voices[index]);
                voices[index] = AudioBackend.NO_VOICE;
            }
        }
    }
}
