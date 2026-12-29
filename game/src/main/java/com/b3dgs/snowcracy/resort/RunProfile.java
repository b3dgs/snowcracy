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
 * The measures of a run.
 * 
 * @param length Its length on the snow, in meters.
 * @param drop The height it goes down, in meters.
 * @param averageSlope Its mean slope, in percent.
 * @param steepestSlope The slope of its steepest 150 meters, in percent.
 * @param climb The highest climb on its way, in meters.
 */
public record RunProfile(double length, double drop, double averageSlope, double steepestSlope, double climb)
{
    /**
     * Get the level the steepness suggests.
     * 
     * @return The level.
     */
    public Grade getSuggestedGrade()
    {
        return Grade.of(steepestSlope);
    }
}
