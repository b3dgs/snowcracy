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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.SmoothShader;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Shows the weather of the day over the map: the fog and the clouds on the mountain, the snow, the rain and the wind in
 * front of it. It changes nothing in the game. It fades while the player places something, to let the ground be seen.
 */
public final class WeatherEffects
{
    /** How much of the weather is shown while the player places something. */
    static final double FAINT = 0.35;
    /** How fast it fades and comes back, in shares of what is left per second. */
    private static final double SPEED = 5;

    /** How fast the weather changes when the days fly by, against the usual: each is read, and nothing blinks. */
    private static final double SLOWER = 0.5;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The air. */
    private final Air air = new Air();
    /** The view. */
    private final WeatherView view;
    /** The camera. */
    private final MapCamera camera;
    /** The light of the hour. */
    private final Light light;
    /** The fog. */
    private final FogLayer fog;
    /** The pictures of the snow, of the rain and of the wind. */
    private final WeatherPicture[] pictures;
    /** What falls, the farthest first. */
    private final FallLayer[] falls;
    /** The wind. */
    private final GustLayer gusts;
    /** Whether the player needs to see the ground. */
    private boolean needed;
    /** Whether the days fly by. */
    private boolean flying;
    /** How much of the weather is shown. */
    private double strength = 1;

    /**
     * Create the effects.
     * 
     * @param images The pictures.
     * @param renderer The renderer.
     * @param camera The camera of the map.
     * @param light The light of the hour, which changes while it is used.
     */
    public WeatherEffects(WeatherImages images, RenderBackend renderer, MapCamera camera, Light light)
    {
        super();
        this.camera = camera;
        this.light = light;
        textures = renderer.getTextureStore();
        view = new WeatherView(camera);
        fog = new FogLayer(renderer, WeatherPicture.of(textures, images.fog()));
        final WeatherPicture flakes = WeatherPicture.ofColumns(textures, images.flakes());
        final WeatherPicture rain = WeatherPicture.ofColumns(textures, images.rain());
        final WeatherPicture wind = WeatherPicture.ofRows(textures, images.wind());
        pictures = new WeatherPicture[]
        {
            flakes, rain, wind
        };
        final Material smooth = SmoothShader.createMaterial(renderer);
        final FallKind[] kinds = FallKind.values();
        falls = new FallLayer[kinds.length];
        for (int i = 0; i < kinds.length; i++)
        {
            falls[i] = new FallLayer(kinds[i], kinds[i].isSnow() ? flakes : rain, smooth, view, air, textures);
        }
        gusts = new GustLayer(wind, smooth, view, air, textures);
    }

    /**
     * Take the size of the display.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    public void setFrame(int width, int height)
    {
        view.setFrame(width, height);
    }

    /**
     * Show the weather over a map.
     * 
     * @param ground The ground of the map.
     * @param today The weather, seen at once.
     */
    public void open(Elevations ground, Weather today)
    {
        fog.open(ground, camera);
        view.setGround(ground);
        air.clear();
        air.setWeather(today);
        for (final FallLayer fall : falls)
        {
            fall.clear();
        }
    }

    /**
     * Show the weather over another panel of the map.
     * 
     * @param ground The ground of the panel.
     * @param place Where the panel is.
     * @param panel The number of the panel, 0 for the first one.
     */
    public void unfold(Elevations ground, MapCamera place, int panel)
    {
        fog.unfold(ground, place, panel);
        view.setGround(ground, place, panel);
    }

    /**
     * Forget the map.
     */
    public void close()
    {
        fog.close();
        view.setGround(null);
    }

    /**
     * Release the pictures, once for all.
     */
    public void release()
    {
        close();
        fog.release();
        gusts.close();
        for (final FallLayer fall : falls)
        {
            fall.close();
        }
        for (final WeatherPicture picture : pictures)
        {
            textures.release(picture.texture());
        }
    }

    /**
     * Let the weather fade, or come back.
     * 
     * @param ground Whether the player needs to see the ground.
     */
    public void setFaint(boolean ground)
    {
        needed = ground;
    }

    /**
     * Show the weather of a place instead of the one of the map.
     * 
     * @param altitude The altitude of the place, in meters, not a number on the map.
     */
    public void setInside(double altitude)
    {
        view.setInside(altitude);
    }

    /**
     * Show one day after another for a while when the days fly by, each changing slowly into the next one.
     * 
     * @param fast Whether they do.
     */
    public void setFlying(boolean fast)
    {
        if (flying && !fast)
        {
            air.hurry();
        }
        flying = fast;
    }

    /**
     * Take the snow on the ground: the wind takes it from there.
     * 
     * @param altitude The altitude from which there is some, in meters.
     */
    public void setSnowLine(double altitude)
    {
        fog.setSnowLine(altitude);
    }

    /**
     * Move the weather, also when the days are stopped.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param today The weather of the day.
     */
    public void update(double seconds, Weather today)
    {
        air.setWeather(today);
        air.update(flying ? seconds * SLOWER : seconds);
        strength += ((needed ? FAINT : 1) - strength) * Math.min(1, SPEED * seconds);
        view.update();
        fog.update(seconds, air.get(AirValue.GUSTS));
        for (final FallLayer fall : falls)
        {
            fall.update(seconds);
        }
        gusts.update(seconds);
    }

    /**
     * Draw what is on the mountain, under the runs, the lifts and the names.
     * 
     * @param commands The frame.
     */
    public void drawFog(CommandBuffer commands)
    {
        fog.draw(commands, air, light, strength);
    }

    /**
     * Draw the part of the fog and of the blowing snow that is in front of the runs, the lifts and the skiers.
     * 
     * @param commands The frame.
     */
    public void drawVeil(CommandBuffer commands)
    {
        fog.drawVeil(commands, air, light, strength);
    }

    /**
     * Draw what is in front of the map.
     * 
     * @param commands The frame.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    public void drawFall(CommandBuffer commands, double alpha)
    {
        final int tint = light.getTint();
        for (final FallLayer fall : falls)
        {
            fall.draw(commands, alpha, strength, tint);
        }
        gusts.draw(commands, alpha, strength, tint);
    }

    /**
     * Get the clouds of the day.
     * 
     * @return The share of the sky under them, from 0 to 1.
     */
    public double getClouds()
    {
        return air.get(AirValue.CLOUDS);
    }

    /**
     * Get the number of flakes, drops and gusts.
     * 
     * @return The count.
     */
    int getCount()
    {
        int count = gusts.getCount();
        for (final FallLayer fall : falls)
        {
            count += fall.getCount();
        }
        return count;
    }
}
