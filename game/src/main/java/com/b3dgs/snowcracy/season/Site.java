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
package com.b3dgs.snowcracy.season;

import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A place where the snow and the temperature are measured.
 * 
 * @param altitude The altitude, in meters.
 * @param exposure The exposure.
 */
public record Site(double altitude, Exposure exposure)
{
    /**
     * Get the place of a station.
     * 
     * @param station The station.
     * @param terrain The ground.
     * @return The place.
     */
    static Site of(Station station, Terrain terrain)
    {
        return new Site(station.altitude(), terrain.getExposure(station.x(), station.y()));
    }

    /**
     * Get the place of the highest station, or of the summit without any lift.
     * 
     * @param resort The resort.
     * @param terrain The ground.
     * @return The place.
     */
    static Site ofTop(Resort resort, Terrain terrain)
    {
        if (resort.lifts().isEmpty())
        {
            return new Site(terrain.getBase() + terrain.getRise(), terrain.getSettings().exposure());
        }
        Station top = resort.stations().get(0);
        for (final Station station : resort.stations())
        {
            if (station.altitude() > top.altitude())
            {
                top = station;
            }
        }
        return of(top, terrain);
    }
}
