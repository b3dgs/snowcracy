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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.snowcracy.atmosphere.WeatherEffects;
import com.b3dgs.snowcracy.atmosphere.WeatherImages;
import com.b3dgs.snowcracy.daylight.DayEffects;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * What is around the mountain of the scene: the hour and the weather, which share their light and their clouds.
 */
final class Surroundings
{
    /** The hour over the map. */
    private final DayEffects day;
    /** The weather over the map. */
    private final WeatherEffects weather;
    /**
     * Whether the map was drawn once. The fog comes in the second frame: the first one already costs the most, and the
     * graphics card, or the processor of a browser without one, prepares the shader of the fog when it first draws it.
     */
    private boolean drawn;

    /** The direction the area looks at. */
    private Exposure face;

    /**
     * Create the surroundings.
     * 
     * @param images The pictures of the weather.
     * @param renderer The renderer.
     * @param camera The camera of the map.
     */
    Surroundings(WeatherImages images, RenderBackend renderer, MapCamera camera)
    {
        super();
        day = new DayEffects(renderer, camera);
        weather = new WeatherEffects(images, renderer, camera, day.getLight());
    }

    /**
     * Show the area that is ready.
     * 
     * @param loader Gives the area.
     * @param width The width of the display, in pixels.
     * @param height The height of the display, in pixels.
     */
    void open(MapLoader loader, int width, int height)
    {
        final Season season = loader.getSeason();
        face = loader.getMap().getTerrain().getSettings().exposure();
        weather.setFrame(width, height);
        weather.open(loader.getElevations(), season.getWeather(0));
        day.open(loader.getElevations(), face, season.getTime());
    }

    /**
     * Show another panel of the map.
     * 
     * @param elevations The ground of the panel.
     * @param place Where the panel is.
     * @param panel The number of the panel, 0 for the first one.
     */
    void unfold(Elevations elevations, MapCamera place, int panel)
    {
        weather.unfold(elevations, place, panel);
        day.unfold(elevations, place, panel);
    }

    /**
     * Look at the area, or at the opposite valley.
     * 
     * @param opposite Whether the other side of the map is shown.
     */
    void turn(boolean opposite)
    {
        day.look(opposite ? face.getOpposite() : face);
    }

    /**
     * Follow the days.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param season The days.
     * @param placing Whether the player places something, and needs to see the ground.
     * @param inside The altitude of the place shown instead of the map, in meters, not a number on the map.
     */
    void update(double seconds, Season season, boolean placing, double inside)
    {
        weather.setInside(inside);
        weather.setFaint(placing);
        weather.setFlying(season.isFlying());
        weather.setSnowLine(season.getSnowpack().getLine(face));
        weather.update(seconds, season.getWeather(0));
        day.setFaint(placing);
        day.update(seconds, season.getTime(), weather.getClouds(), season.isFlying());
    }

    /**
     * Get the light of the hour.
     * 
     * @return The light, always the same object.
     */
    Light getLight()
    {
        return day.getLight();
    }

    /**
     * Draw what is on the mountain, under the runs, the lifts and the names.
     * 
     * @param commands The frame.
     */
    void drawBehind(CommandBuffer commands)
    {
        day.draw(commands);
        if (drawn)
        {
            weather.drawFog(commands);
        }
    }

    /**
     * Draw the part of the fog and of the blowing snow that is in front of the runs, the lifts and the skiers.
     * 
     * @param commands The frame.
     */
    void drawVeil(CommandBuffer commands)
    {
        if (drawn)
        {
            weather.drawVeil(commands);
        }
        drawn = true;
    }

    /**
     * Draw what is in front of the map.
     * 
     * @param commands The frame.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    void drawFront(CommandBuffer commands, double alpha)
    {
        weather.drawFall(commands, alpha);
    }

    /**
     * Forget the area.
     */
    void close()
    {
        weather.close();
        day.close();
    }

    /**
     * Release the pictures, once for all.
     */
    void release()
    {
        weather.release();
        day.close();
    }
}
