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

import java.util.Locale;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A short sound, played once: the paper and the pencil of the map under the hand of the player, and what the mountain
 * tells by itself.
 */
public enum Effect
{
    /** A button is pressed. */
    PRESS(true),
    /** A box is ticked, or something is chosen. */
    TICK(true),
    /** A point is placed on the map. */
    POINT(true),
    /** What is asked is not possible. */
    REFUSE(true),
    /** Something is removed or undone. */
    ERASE(true),
    /** Money moves. */
    COINS(true),
    /** The map is unfolded or turned. */
    UNFOLD(true),
    /** A lift is planned. */
    LIFT(true),
    /** A run is planned. */
    RUN(true),
    /** Snow cannons, a road or a building are planned. */
    BUILD(true),
    /** Something good or a proposal comes. */
    POSTCARD(false),
    /** A trouble comes. */
    TROUBLE(false),
    /** A lift breaks down. */
    BREAKDOWN(false),
    /** The bell of the village. */
    BELL(false),
    /** A rocket of the fireworks rises. */
    ROCKET(false),
    /** It opens high over the valley. */
    BURST(false),
    /** Its gold sparks fall. */
    CRACKLE(false),
    /** The people on the snow cheer. */
    CHEERS(false),
    /** An avalanche comes down far away. */
    AVALANCHE(false),
    /** A charge of a blasting line goes off. */
    BLAST(false),
    /** The winter starts. */
    SEASON_OPENS(false),
    /** The winter ends. */
    SEASON_ENDS(false);

    /** The folder of the files. */
    private static final String FOLDER = "sounds/effects/";

    /** Whether it answers to the player. */
    private final boolean answer;

    /**
     * Create the effect.
     * 
     * @param answer Whether it answers to the player.
     */
    Effect(boolean answer)
    {
        this.answer = answer;
    }

    /**
     * Get a file from the name of a sound.
     * 
     * @param folder The folder.
     * @param sound The sound.
     * @return The file.
     */
    static ResourceKey getFile(String folder, Enum<?> sound)
    {
        return new ResourceKey(folder + sound.name().toLowerCase(Locale.ENGLISH).replace('_', '-') + ".mp3");
    }

    /**
     * Get its file.
     * 
     * @return The file.
     */
    ResourceKey getFile()
    {
        return getFile(FOLDER, this);
    }

    /**
     * Tell whether it answers to the player.
     * 
     * @return <code>false</code> if the game tells something by itself.
     */
    boolean isAnswer()
    {
        return answer;
    }
}
