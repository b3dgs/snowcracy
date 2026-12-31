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

import java.util.List;

/**
 * What the next piece of music has to suit. Each mood has two pieces at least, played in turn.
 */
public enum Mood
{
    /** The winter, when the lifts run. */
    WINTER(Tune.FIRST_TRACKS, Tune.BUSY_SLOPES),
    /** The winter, once the lifts are closed. */
    NIGHT(Tune.LAMPLIGHT, Tune.FIRST_TRACKS),
    /** The seasons without skiers. */
    GREEN(Tune.GREEN_SEASON, Tune.LAMPLIGHT),
    /** The town in winter. */
    TOWN(Tune.VILLAGE_SQUARE, Tune.LAMPLIGHT),
    /** The town in the other seasons. */
    GREEN_TOWN(Tune.VILLAGE_SQUARE, Tune.GREEN_SEASON);

    /** The pieces that suit it. */
    private final List<Tune> tunes;

    /**
     * Create the mood.
     * 
     * @param tunes The pieces that suit it, the first one first.
     */
    Mood(Tune... tunes)
    {
        this.tunes = List.of(tunes);
    }

    /**
     * Choose the next piece.
     * 
     * @param last The last one, <code>null</code> for none.
     * @return The first piece that suits and is not the last one.
     */
    Tune choose(Tune last)
    {
        return tunes.get(tunes.get(0) == last ? 1 : 0);
    }

    /**
     * Get the mood of a moment.
     * 
     * @param town Whether the town is shown.
     * @param winter Whether it is winter.
     * @param night Whether the lifts are closed for the night.
     * @return The mood.
     */
    static Mood of(boolean town, boolean winter, boolean night)
    {
        final Mood mood;
        if (winter)
        {
            final Mood day = town ? TOWN : WINTER;
            mood = night ? NIGHT : day;
        }
        else
        {
            mood = town ? GREEN_TOWN : GREEN;
        }
        return mood;
    }
}
