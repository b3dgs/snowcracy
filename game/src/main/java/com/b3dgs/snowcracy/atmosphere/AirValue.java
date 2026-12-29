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
package com.b3dgs.snowcracy.atmosphere;

/**
 * What the player sees of the air. The heights are shares of the rise of the area, from its lowest ground.
 */
enum AirValue
{
    /** The share of the sky under clouds. */
    CLOUDS,
    /** How dark the clouds are, from 0 to 1. */
    DARKNESS,
    /** How much the distance fades, from 0 to 1. */
    HAZE,
    /** How thick the fog of the valley is, from 0 to 1. */
    VALLEY,
    /** The height of the top of the fog of the valley. */
    VALLEY_TOP,
    /** How thick the clouds on the summits are, from 0 to 1. */
    SUMMITS,
    /** The height of the bottom of the clouds on the summits. */
    SUMMITS_BOTTOM,
    /** What falls, against a day of heavy snow. */
    FALL,
    /** The temperature at the level of the sea, in degrees Celsius. */
    SEA,
    /** The strongest gusts, in kilometers per hour. */
    GUSTS
}
