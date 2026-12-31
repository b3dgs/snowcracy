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
 * What the opinion of a day is made of.
 */
public enum Concern
{
    /** The runs fit the level. */
    LEVEL,
    /** There are many runs of the level. */
    VARIETY,
    /** The queues at the lifts are short. */
    QUEUE,
    /** The snow is good. */
    SNOW,
    /** The weather is fine. */
    WEATHER,
    /** The lifts are not too dear for what is open. */
    PRICE,
    /** The town has what is looked for: meals, food, skis, lessons and leisure. */
    SERVICES,
    /** The way to the resort is short: no queue on the road, a place to park, no wait for a shuttle. */
    ROAD
}
