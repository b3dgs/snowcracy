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

import java.util.Arrays;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.painting.Painting;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The first area of the game for the tests: its ground is made once, and its view is not painted.
 */
public final class TestArea
{
    /** The seed of the area. */
    public static final long SEED = 38;
    /** The ground. */
    public static final Terrain TERRAIN = new Terrain(MapSettings.of(SEED));
    /** The color of the views, opaque. */
    private static final int COLOR = 0xFFF0F6FF;

    /**
     * Create an area.
     * 
     * @param start What is on it.
     * @return The area.
     */
    public static PisteMap create(Start start)
    {
        return new PisteMap(TERRAIN, start);
    }

    /**
     * Create the view of an area, plain instead of painted.
     * 
     * @param map The area.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The view.
     */
    public static MapView open(PisteMap map, int width, int height)
    {
        return open(map, width, height, () ->
        {
            // Nothing to count.
        });
    }

    /**
     * Create the view of an area, plain instead of painted.
     * 
     * @param map The area.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @param listener Told when a tile is painted.
     * @return The view.
     */
    public static MapView open(PisteMap map, int width, int height, Runnable listener)
    {
        final Terrain terrain = map.getTerrain();
        return new MapView(new Panorama(terrain, width, height),
                           terrain.getSettings().exposure(),
                           paint(width, height),
                           (zoom, left, top, side) ->
                           {
                               listener.run();
                               return paint(side, side);
                           });
    }

    /**
     * Create the days of an area.
     * 
     * @param map The area.
     * @param built Whether what is on it is already built.
     * @return The days.
     */
    public static Season createSeason(PisteMap map, boolean built)
    {
        return new Season(SeasonRules.load(Game.createResources()),
                          map.getTerrain(),
                          map.getEditor(),
                          built ? 1 : 0);
    }

    /**
     * Paint one color.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The painting.
     */
    private static Painting paint(int width, int height)
    {
        final int[] ground = new int[width * height];
        Arrays.fill(ground, COLOR);
        return Painting.of(width, ground);
    }

    /**
     * Private constructor.
     */
    private TestArea()
    {
        throw new UnsupportedOperationException();
    }
}
