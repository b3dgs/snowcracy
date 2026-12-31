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

import java.util.function.ToDoubleFunction;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * A sound that goes on around the player as long as its cause does.
 */
public enum Ambience
{
    /** The wind on the ridges. */
    WIND(Around::getWind),
    /** The gusts of a storm. */
    GALE(Around::getGale),
    /** The rain. */
    RAIN(Around::getRainfall),
    /** The birds of a mild day. */
    BIRDS(Around::getBirds),
    /** The crickets of a summer night. */
    CRICKETS(Around::getCrickets),
    /** The stream that melts. */
    BROOK(Around::getBrook),
    /** The cables and the pulleys of the lifts. */
    LIFTS(Around::getCables),
    /** The skiers on the runs. */
    SKIERS(Around::getSkis),
    /** The people in the streets. */
    CROWD(Around::getVoices),
    /** The snow cannons at work. */
    CANNONS(Around::getFans);

    /** The folder of the files. */
    private static final String FOLDER = "sounds/ambience/";

    /** How loud it is from what is around. */
    private final ToDoubleFunction<Around> level;

    /**
     * Create the ambience.
     * 
     * @param level How loud it is from what is around.
     */
    Ambience(ToDoubleFunction<Around> level)
    {
        this.level = level;
    }

    /**
     * Get how loud it is.
     * 
     * @param around What is around the player.
     * @return The level, from 0 for nothing to 1.
     */
    double getLevel(Around around)
    {
        return level.applyAsDouble(around);
    }

    /**
     * Get its file.
     * 
     * @return The file.
     */
    ResourceKey getFile()
    {
        return Effect.getFile(FOLDER, this);
    }
}
