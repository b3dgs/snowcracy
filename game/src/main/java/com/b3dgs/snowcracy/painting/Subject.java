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
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What is painted.
 * 
 * @param terrain The ground.
 * @param panorama The view.
 * @param resort The resort.
 * @param snowLine The altitude under which the ground is bare, in meters, 0 for snow everywhere.
 */
record Subject(Terrain terrain, Panorama panorama, Resort resort, double snowLine)
{
    /**
     * Tell whether there is snow at an altitude.
     * 
     * @param altitude The altitude, in meters.
     * @return <code>true</code> if there is.
     */
    boolean isSnowy(double altitude)
    {
        return snowLine <= 0 || altitude > snowLine;
    }

    /**
     * Get the side the shadows fall on.
     * 
     * @return -1 on the left, 1 on the right.
     */
    int getShadowSide()
    {
        return -terrain.getSun().getSide();
    }
}
