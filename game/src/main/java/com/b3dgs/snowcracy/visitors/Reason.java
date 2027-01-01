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
package com.b3dgs.snowcracy.visitors;

/**
 * What a visitor complains about the most.
 */
public enum Reason
{
    /** Nothing. */
    NONE("reason.none"),
    /** The runs are too hard. */
    HARD("reason.hard"),
    /** The runs are too easy. */
    EASY("reason.easy"),
    /** There are too few runs of the level. */
    VARIETY("reason.variety"),
    /** The lifts have long queues. */
    QUEUE("reason.queue"),
    /** The snow is bad. */
    SNOW("reason.snow"),
    /** The weather is bad. */
    WEATHER("reason.weather"),
    /** The lifts are too dear. */
    PRICE("reason.price"),
    /** Something is missing in the town. */
    SERVICES("reason.services"),
    /** The way to the resort is long. */
    ROAD("reason.road"),
    /** There was no equipment left to rent. */
    RENTAL("reason.rental"),
    /** There was no place left at the ski school. */
    SCHOOL("reason.school"),
    /** The snowpark has too little room. */
    PARK("reason.park"),
    /** The lifts that pull their skiers are tiring on a snowboard. */
    DRAG("reason.drag"),
    /** What happens in the resort spoils the day. */
    EVENT("reason.event"),
    /** Nothing is open. */
    CLOSED("reason.closed"),
    /** Somebody was hurt. */
    ACCIDENT("reason.accident");

    /** The key of its text in the strings files. */
    private final String key;

    /**
     * Create a reason.
     * 
     * @param key The key of its text in the strings files.
     */
    Reason(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }
}
