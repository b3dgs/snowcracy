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

import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioDecoders;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.snowcracy.season.Season;

/**
 * All that is heard: the music, what is around the player, and the effects, as loud as the player wants. It changes
 * nothing in the game, and the game goes on the same without any sound.
 */
public final class Soundscape
{
    /** The time between two looks at what is around the player, in seconds. */
    private static final double PERIOD = 0.25;
    /** What is heard of what is around while the player places something. */
    private static final double FAINT = 0.35;
    /** The importance of an effect the game plays by itself. */
    private static final int NEWS = 80;
    /** The importance of an answer to the player. */
    private static final int ANSWER = 60;

    /** Plays the sounds. */
    private final Audio audio;
    /** The volumes. */
    private final VolumeControl control;
    /** The short sounds. */
    private final SoundBank bank;
    /** Plays what is around the player. */
    private final Backdrop backdrop;
    /** Plays the music. */
    private final Jukebox jukebox;
    /** Follows the days. */
    private final DayWatch watch = new DayWatch(this::play);
    /** Hears what is around the player. */
    private final Listener listener = new Listener();
    /** The time since the last look around, in seconds. */
    private double elapsed;

    /**
     * Create what is heard, silent until {@link #update(double, Season, boolean, double, boolean)}.
     * 
     * @param context What the launcher gives the game.
     */
    public Soundscape(GameContext context)
    {
        super();
        audio = context.getAudio();
        control = new VolumeControl(context);
        final AudioDecoders decoders = PausedDecoder.createDecoders();
        bank = new SoundBank(context, decoders);
        backdrop = new Backdrop(audio, bank);
        jukebox = new Jukebox(context, decoders);
    }

    /**
     * Get the volumes, to change them before {@link #save()}.
     * 
     * @return The volumes.
     */
    public Volumes getVolumes()
    {
        return control.getVolumes();
    }

    /**
     * Hear the volumes as they are now, and keep them for the next time.
     */
    public void save()
    {
        control.save();
    }

    /**
     * Play an effect once.
     * 
     * @param effect The effect, <code>null</code> for none.
     */
    public void play(Effect effect)
    {
        final ShortSound sound = effect == null ? null : bank.get(effect);
        if (sound != null)
        {
            audio.play(sound, effect.isAnswer() ? ANSWER : NEWS);
        }
    }

    /**
     * Follow the days and the player.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param season The days, <code>null</code> while none pass.
     * @param town Whether the town is shown, rather than the map.
     * @param near How close the player looks, from 0 for the whole map to 1.
     * @param busy Whether the player places something.
     */
    public void update(double seconds, Season season, boolean town, double near, boolean busy)
    {
        bank.update();
        watch.update(season);
        elapsed += seconds;
        if (elapsed >= PERIOD)
        {
            if (season == null)
            {
                backdrop.update(null, 0, elapsed);
            }
            else
            {
                backdrop.update(listener.look(season, town, near), busy ? FAINT : 1, elapsed);
                jukebox.update(Mood.of(town, season.isWinter(), season.isNight()),
                               control.getVolumes().isOn(Channel.MUSIC),
                               elapsed);
            }
            elapsed = 0;
        }
    }

    /**
     * Stop the music and what is around the player. The effects being heard end by themselves.
     */
    public void close()
    {
        jukebox.close();
        bank.close();
    }

    /**
     * Get the last piece of music chosen.
     * 
     * @return The piece, <code>null</code> before the first one.
     */
    Tune getTune()
    {
        return jukebox.getTune();
    }
}
