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
package com.b3dgs.snowcracy.resort;

/**
 * A lift, in a straight line between two stations.
 * 
 * @param name Its name.
 * @param type Its kind.
 * @param from The index of its bottom station.
 * @param to The index of its top station.
 * @param length The length of its cable, in meters.
 * @param rise The height it climbs, in meters.
 */
public record Lift(Text name, LiftType type, int from, int to, double length, double rise)
{
    // Values only.
}
