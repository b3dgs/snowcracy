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
 * A cross-country ski trail: a groomed loop on gentle ground.
 * 
 * @param name The name.
 * @param path The line: its last point is its first one.
 * @param length The length, in meters.
 * @param climb What a lap goes up, every rise added, in meters.
 */
public record NordicTrail(Text name, Path path, double length, double climb)
{
    /** Its color on the map: darker than the one of the green runs, and never without the white between its tracks. */
    public static final int COLOR = 0xFF00724C;
}
