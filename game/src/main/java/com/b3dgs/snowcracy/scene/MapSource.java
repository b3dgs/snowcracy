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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Gives the areas and their pictures, on a loading worker: what takes seconds.
 */
interface MapSource
{
    /** The areas of the game. */
    MapSource GAME = new MapSource()
    {
        @Override
        public PisteMap create(MapSettings settings, Start start)
        {
            return new PisteMap(new Terrain(settings), start);
        }

        @Override
        public MapView open(PisteMap map, int width, int height)
        {
            return map.createView(width, height);
        }
    };

    /**
     * Create an area.
     * 
     * @param settings What it is made from.
     * @param start What is on it.
     * @return The area.
     */
    PisteMap create(MapSettings settings, Start start);

    /**
     * Create the area of a neighbor.
     * 
     * @param map The area of the player.
     * @param neighbor The neighbor.
     * @return The area of the neighbor.
     */
    default PisteMap create(PisteMap map, Neighbor neighbor)
    {
        return map.createNeighbor(neighbor);
    }

    /**
     * Paint the view of an area.
     * 
     * @param map The area.
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @return The view.
     */
    MapView open(PisteMap map, int width, int height);
}
