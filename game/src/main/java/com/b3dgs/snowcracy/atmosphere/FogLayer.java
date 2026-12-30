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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.viewer.GroundPicture;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * The fog and the clouds over the mountain: one picture, computed by the graphics card.
 */
final class FogLayer
{
    /** How far the clouds go in a second without wind, in widths of their picture. */
    private static final double SLOWEST = 0.004;
    /** How much farther they go for each kilometer per hour of wind. */
    private static final double WIND = 0.00035;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The clouds. */
    private final WeatherPicture clouds;
    /** The shader with its values. */
    private final Material material;
    /** Whether the renderer has the shader. */
    private final boolean ready;
    /** The ground of each panel of the map, none without a map. */
    private final List<GroundPicture> grounds = new ArrayList<>();
    /** How far the wind carried the clouds. */
    private double drift;

    /**
     * Create the layer.
     * 
     * @param renderer The renderer.
     * @param clouds The clouds.
     */
    FogLayer(RenderBackend renderer, WeatherPicture clouds)
    {
        this(renderer, clouds, new FogShader());
    }

    /**
     * Create the layer with its shader.
     * 
     * @param renderer The renderer.
     * @param clouds The clouds.
     * @param shader The shader.
     */
    FogLayer(RenderBackend renderer, WeatherPicture clouds, FogShader shader)
    {
        super();
        this.clouds = clouds;
        textures = renderer.getTextureStore();
        renderer.registerShader(shader);
        ready = renderer.prepareShader(shader);
        material = new Material(shader);
        material.setDetail(clouds.texture());
    }

    /**
     * Show the fog over a map.
     * 
     * @param elevations The ground.
     * @param camera The camera.
     */
    void open(Elevations elevations, MapCamera camera)
    {
        close();
        unfold(elevations, camera, 0);
    }

    /**
     * Show the fog over another panel of the map.
     * 
     * @param elevations The ground of the panel.
     * @param camera Where the panel is.
     * @param panel The number of the panel, 0 for the first one.
     */
    void unfold(Elevations elevations, MapCamera camera, int panel)
    {
        grounds.add(new GroundPicture(textures, elevations, camera, panel, false));
    }

    /**
     * Forget the map.
     */
    void close()
    {
        grounds.forEach(GroundPicture::close);
        grounds.clear();
    }

    /**
     * Release the clouds.
     */
    void release()
    {
        close();
        textures.release(clouds.texture());
    }

    /**
     * Let the wind carry the clouds.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param gusts The gusts, in kilometers per hour.
     */
    void update(double seconds, double gusts)
    {
        drift += seconds * (SLOWEST + WIND * gusts);
        drift -= Math.floor(drift);
    }

    /**
     * Draw the fog.
     * 
     * @param commands The frame.
     * @param air The air.
     * @param light The light of the hour.
     * @param strength How much of it is shown, from 0 to 1.
     */
    void draw(CommandBuffer commands, Air air, Light light, double strength)
    {
        if (!ready || grounds.isEmpty() || !isSeen(air))
        {
            return;
        }
        set(FogShader.CLOUDS, air.get(AirValue.CLOUDS));
        set(FogShader.DARKNESS, air.get(AirValue.DARKNESS));
        set(FogShader.HAZE, air.get(AirValue.HAZE) * strength);
        set(FogShader.VALLEY, air.get(AirValue.VALLEY) * strength);
        set(FogShader.VALLEY_TOP, air.get(AirValue.VALLEY_TOP));
        set(FogShader.SUMMITS, air.get(AirValue.SUMMITS) * strength);
        set(FogShader.SUMMITS_BOTTOM, air.get(AirValue.SUMMITS_BOTTOM));
        set(FogShader.DRIFT, drift);
        set(FogShader.REACH, light.getReach());
        for (int i = 0; i < Light.COLORS; i++)
        {
            set(FogShader.LIT.get(i), light.getLit(i));
            set(FogShader.SHADE.get(i), light.getShade(i));
        }
        for (int i = 0; i < grounds.size(); i++)
        {
            if (grounds.get(i).isShown())
            {
                set(FogShader.PANEL, grounds.get(i).getPanel());
                grounds.get(i).draw(commands);
                commands.material(material);
            }
        }
    }

    /**
     * Tell whether there is something to see.
     * 
     * @param air The air.
     * @return <code>false</code> under a clear sky.
     */
    private static boolean isSeen(Air air)
    {
        final double least = 1.0 / 256;
        return air.get(AirValue.CLOUDS) > least || air.get(AirValue.VALLEY) > least;
    }

    /**
     * Set a value of the shader.
     * 
     * @param name Its name.
     * @param value The value.
     */
    private void set(String name, double value)
    {
        material.setValue(name, (float) value);
    }
}
