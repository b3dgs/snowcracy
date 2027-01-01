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
package com.b3dgs.snowcracy.daylight;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.BlendMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.viewer.GroundPicture;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Shows the hour over the map: the light on the mountain, and the sun, the moon and the stars in its sky. It changes
 * nothing in the game. The night is clearer while the player places something.
 */
public final class DayEffects // CHECKSTYLE IGNORE LINE: ClassDataAbstraction|TrailingComment
{
    /** How much of the night is left while the player places something. */
    static final double FAINT = 0.35;
    /** How fast it fades and comes back, in shares of what is left per second. */
    private static final double SPEED = 5;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The camera. */
    private final MapCamera camera;
    /** The hour. */
    private final DayClock clock = new DayClock();
    /** The sun and the moon. */
    private final Heavens heavens = new Heavens();
    /** The light. */
    private final Light light = new Light();
    /** The sky. */
    private final SkyLayer sky;
    /** The light on the mountain, with its values. */
    private final Material material;
    /** Whether the renderer has this shader. */
    private final boolean ready;
    /** The ground of each panel of the map, none without a map. */
    private final List<GroundPicture> grounds = new ArrayList<>();
    /** The direction the main face looks at. */
    private Exposure exposure;
    /** Whether the player needs to see the ground. */
    private boolean needed;
    /** How much of the night is shown. */
    private double strength = 1;

    /**
     * Create the effects.
     * 
     * @param renderer The renderer.
     * @param camera The camera of the map.
     */
    public DayEffects(RenderBackend renderer, MapCamera camera)
    {
        this(renderer, camera, new LightShader(), new SkyShader());
    }

    /**
     * Create the effects with their shaders.
     * 
     * @param renderer The renderer.
     * @param camera The camera of the map.
     * @param shader The shader of the light on the mountain.
     * @param heaven The shader of the sky.
     */
    DayEffects(RenderBackend renderer, MapCamera camera, LightShader shader, SkyShader heaven)
    {
        super();
        this.camera = camera;
        textures = renderer.getTextureStore();
        sky = new SkyLayer(renderer, heaven);
        renderer.registerShader(shader);
        ready = renderer.prepareShader(shader);
        material = new Material(shader);
    }

    /**
     * Show the hour over a map.
     * 
     * @param elevations The ground of the map.
     * @param face The direction its main face looks at.
     * @param days The days since the first one, with what is passed of this one.
     */
    public void open(Elevations elevations, Exposure face, double days)
    {
        close();
        exposure = face;
        unfold(elevations, camera, 0);
        clock.set(days);
        show(0);
    }

    /**
     * Look at another face of the mountain, where the sun and the moon are elsewhere in the sky.
     * 
     * @param face The direction the face looks at.
     */
    public void look(Exposure face)
    {
        exposure = face;
    }

    /**
     * Show the hour over another panel of the map, under the same sky.
     * 
     * @param elevations The ground of the panel.
     * @param place Where the panel is.
     * @param panel The number of the panel, 0 for the first one.
     */
    public void unfold(Elevations elevations, MapCamera place, int panel)
    {
        grounds.add(new GroundPicture(textures, elevations, place, panel, true));
    }

    /**
     * Forget the map.
     */
    public void close()
    {
        grounds.forEach(GroundPicture::close);
        grounds.clear();
    }

    /**
     * Let the night fade, or come back.
     * 
     * @param seen Whether the player needs to see the ground.
     */
    public void setFaint(boolean seen)
    {
        needed = seen;
    }

    /**
     * Follow the days.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param days The days since the first one, with what is passed of this one.
     * @param clouds The share of the sky under clouds, from 0 to 1.
     * @param flying Whether the days fly by: the light then stays the one of the middle of the day.
     */
    public void update(double seconds, double days, double clouds, boolean flying)
    {
        strength += ((needed ? FAINT : 1) - strength) * Math.min(1, SPEED * seconds);
        clock.update(seconds, days, flying);
        show(clouds);
    }

    /**
     * Get the light, for what else is over the map.
     * 
     * @return The light, always the same object.
     */
    public Light getLight()
    {
        return light;
    }

    /**
     * Draw the light on the mountain, and the sky behind it.
     * 
     * @param commands The frame.
     */
    public void draw(CommandBuffer commands)
    {
        for (int i = 0; i < grounds.size(); i++)
        {
            final GroundPicture ground = grounds.get(i);
            if (ground.isShown())
            {
                if (ready)
                {
                    material.setDetail(ground.getSlopes());
                    ground.draw(commands);
                    commands.material(material).blend(BlendMode.MULTIPLY);
                }
                sky.draw(commands, ground, camera.getCloseness());
            }
        }
    }

    /**
     * Take the light and the sky of the hour.
     * 
     * @param clouds The share of the sky under clouds, from 0 to 1.
     */
    private void show(double clouds)
    {
        final double depth = clock.getDepth() * strength;
        heavens.set(clock.getTime(), exposure);
        light.set(heavens, clouds, depth);
        sky.set(heavens, exposure, depth);
        for (int i = 0; i < Light.COLORS; i++)
        {
            set(LightShader.LIT.get(i), light.getLit(i));
            set(LightShader.SHADE.get(i), light.getShade(i));
        }
        set(LightShader.X, light.getSource().getX());
        set(LightShader.Y, light.getSource().getY());
        set(LightShader.Z, light.getSource().getZ());
        set(LightShader.REACH, light.getReach());
    }

    /**
     * Set a value of the light on the mountain.
     * 
     * @param name Its name.
     * @param value The value.
     */
    private void set(String name, double value)
    {
        material.setValue(name, (float) value);
    }
}
