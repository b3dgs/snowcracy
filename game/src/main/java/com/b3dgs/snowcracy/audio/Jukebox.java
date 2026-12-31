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

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.audio.Audio;
import com.b3dgs.lionengine.audio.AudioDecoders;
import com.b3dgs.lionengine.audio.LongSound;
import com.b3dgs.lionengine.audio.LongSoundLoader;
import com.b3dgs.lionengine.composition.GameContext;

/**
 * Plays the music: a piece that suits the moment, then only the mountain for a while, then another piece. A piece is
 * never cut by a change of the mood, and the next one follows it.
 */
final class Jukebox
{
    /** The time before the first piece, in seconds. */
    static final double START = 3;
    /** The time without music after a piece, in seconds. */
    static final double REST = 45;
    /** The time before a piece that the player does not want is over, once it is not heard, in seconds. */
    static final double FADE = 1;

    /** Plays the music. */
    private final Audio audio;
    /** Reads the pieces. */
    private final LongSoundLoader loader;
    /** What the launcher gives the game. */
    private final GameContext context;
    /** Told what fails. */
    private final Log log;
    /** The piece played or being read, <code>null</code> for none. */
    private LongSound piece;
    /** The piece being read, <code>null</code> for none. */
    private AsyncHandle<LongSound> next;
    /** The last piece chosen, <code>null</code> for none. */
    private Tune tune;
    /** The time before the next piece, in seconds. */
    private double wait = START;
    /** The time since the player wants no music, in seconds. */
    private double quiet;

    /**
     * Create the music, not heard yet.
     * 
     * @param context What the launcher gives the game.
     * @param decoders Read the files.
     */
    Jukebox(GameContext context, AudioDecoders decoders)
    {
        super();
        this.context = context;
        audio = context.getAudio();
        log = context.getOptions().log();
        loader = new LongSoundLoader(context.getOptions().shaders(), decoders);
    }

    /**
     * Go on with the piece, or choose the next one.
     * 
     * @param mood What the next piece has to suit.
     * @param asked Whether the player wants music.
     * @param seconds The time since the last call, in seconds.
     */
    void update(Mood mood, boolean asked, double seconds)
    {
        if (next != null)
        {
            start(asked);
        }
        else if (piece != null)
        {
            follow(asked, seconds);
        }
        else
        {
            // The player who wants music again hears it at once.
            wait = asked ? wait - seconds : 0;
            if (asked && wait <= 0)
            {
                choose(mood);
            }
        }
    }

    /**
     * Follow the piece until it ends or is not wanted any more.
     * 
     * @param asked Whether the player wants music.
     * @param seconds The time since the last call, in seconds.
     */
    private void follow(boolean asked, double seconds)
    {
        quiet = asked ? 0 : quiet + seconds;
        if (!piece.isPlaying())
        {
            end(REST);
        }
        else if (quiet > FADE)
        {
            end(0);
        }
    }

    /**
     * Get the last piece chosen.
     * 
     * @return The piece, <code>null</code> before the first one.
     */
    Tune getTune()
    {
        return tune;
    }

    /**
     * Stop the music.
     */
    void close()
    {
        if (next != null)
        {
            next.cancel();
            next = null;
        }
        if (piece != null)
        {
            end(START);
        }
    }

    /**
     * Read a piece that suits the moment.
     * 
     * @param mood The mood.
     */
    private void choose(Mood mood)
    {
        tune = mood.choose(tune);
        piece = loader.stream(tune.getFile());
        piece.setListener((sound, failure) ->
        {
            if (failure != null)
            {
                log.log(LogLevel.WARNING, "The music stopped: " + sound.getKey(), failure);
            }
        });
        next = piece.prepareAsync(context.getPlatform().getWorkerPool(), context.getWiring().getInbox());
    }

    /**
     * Play the piece once it is read.
     * 
     * @param asked Whether the player still wants music.
     */
    private void start(boolean asked)
    {
        if (next.getState() == AsyncState.READY)
        {
            next = null;
            if (asked)
            {
                audio.play(piece);
            }
            else
            {
                end(0);
            }
        }
        else if (next.getState() != AsyncState.PENDING)
        {
            log.log(LogLevel.WARNING, "The music cannot be heard: " + piece.getKey(), next.getFailure());
            next = null;
            end(REST);
        }
    }

    /**
     * Forget the piece.
     * 
     * @param rest The time before the next one, in seconds.
     */
    private void end(double rest)
    {
        piece.release();
        piece = null;
        quiet = 0;
        wait = rest;
    }
}
