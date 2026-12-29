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
package com.b3dgs.snowcracy.map;

import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.MapPainter;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortPlanner;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A random ski area with its resort, which draws its piste map at any size. It takes seconds to create and to paint,
 * and touches nothing of the engine: a loading worker does both.
 */
public final class PisteMap
{
    /** The width of the view the resort is planned with, in pixels: the resort is the same on every display. */
    private static final int PLAN_WIDTH = 1920;
    /** The height of the view the resort is planned with, in pixels. */
    private static final int PLAN_HEIGHT = 1200;

    /** The ground. */
    private final Terrain terrain;
    /** The resort. */
    private final Resort resort;

    /**
     * Create a ski area. The same settings always give the same one.
     * 
     * @param settings What the player chose.
     */
    public PisteMap(MapSettings settings)
    {
        super();
        terrain = new Terrain(settings);
        resort = new ResortPlanner(terrain, new Panorama(terrain, PLAN_WIDTH, PLAN_HEIGHT)).plan();
    }

    /**
     * Get the resort.
     * 
     * @return The resort.
     */
    public Resort getResort()
    {
        return resort;
    }

    /**
     * Paint the map.
     * 
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @param overlay Draws the runs, the lifts and the names.
     * @return The pixels, row by row, opaque.
     */
    public int[] paint(int width, int height, MapOverlay overlay)
    {
        final Panorama panorama = new Panorama(terrain, width, height);
        final int[] pixels = new MapPainter(terrain, panorama, resort, 0).paint();
        overlay.draw(panorama, resort, terrain.getSettings().exposure(), pixels);
        return pixels;
    }
}
