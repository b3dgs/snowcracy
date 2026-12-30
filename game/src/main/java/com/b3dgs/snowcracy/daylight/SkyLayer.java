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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.viewer.GroundPicture;

/**
 * The sky behind the mountain, half a turn wide: with the south on the left of the map, the sun comes in at noon on the
 * left and sets in front of the viewer.
 */
final class SkyLayer
{
    /** The degrees from the left to the right of the picture: a bit less than what is in front of the viewer. */
    static final double WIDTH = 176;
    /** The horizon, in heights of the picture: it is behind the ranges. */
    static final double HORIZON = 0.225;
    /** The room over the horizon for the highest place, in heights of the picture. */
    private static final double ROOM = 0.2;
    /** How fast the lines come close to each other up there, in degrees. */
    private static final double BEND = 17;
    /** The middle of the picture, in widths of it. */
    private static final double MIDDLE = 0.5;
    /** The degrees of a quarter of a turn. */
    private static final double QUARTER = 90;
    /** The degrees of the pole over the horizon. */
    private static final double POLE = 45.5;
    /** The place of the pole under the horizon when the viewer looks at the south, in heights of the picture. */
    private static final double BELOW = 0.8;

    /** The shader with its values. */
    private final Material material;
    /** Whether the renderer has the shader. */
    private final boolean ready;
    /** The column of the sun, in widths of a panel. */
    private double sunColumn;
    /** The column of the moon, in widths of a panel. */
    private double moonColumn;
    /** The column of the pole, in widths of a panel. */
    private double poleColumn;
    /** The line of the sun, in heights of the picture. */
    private double sunLine;
    /** The line of the moon. */
    private double moonLine;
    /** The line of the point the stars turn around. */
    private double poleLine;

    /**
     * Get the line of a place of the sky.
     * 
     * @param height Its height over the horizon, in degrees.
     * @return The line, in heights of the picture.
     */
    static double getLine(double height)
    {
        final double up = height > 0 ? 1 - Maths.exp(-height / BEND) : height / BEND;
        return HORIZON - ROOM * up;
    }

    /**
     * Create the layer.
     * 
     * @param renderer The renderer.
     * @param shader The shader.
     */
    SkyLayer(RenderBackend renderer, SkyShader shader)
    {
        super();
        renderer.registerShader(shader);
        ready = renderer.prepareShader(shader);
        material = new Material(shader);
    }

    /**
     * Take the sky of an hour.
     * 
     * @param heavens The sun and the moon.
     * @param exposure The direction the main face looks at.
     * @param depth How much of the night is shown, from 0 to 1.
     */
    void set(Heavens heavens, Exposure exposure, double depth)
    {
        final Body star = heavens.getSun();
        final Body moon = heavens.getMoon();
        sunColumn = getColumn(star);
        set(SkyShader.HEIGHT, star.getHeight() / QUARTER);
        moonColumn = getColumn(moon);
        setLimb(star, moon);
        // From the south the stars turn around a pole that is under the ground, the other way.
        final boolean south = exposure == Exposure.NORTH;
        final double turn = south ? heavens.getTurn() : -heavens.getTurn();
        poleColumn = MIDDLE + (south ? 0 : exposure.getNorthX() * QUARTER / WIDTH);
        set(SkyShader.TURN_COS, Maths.cos(turn));
        set(SkyShader.TURN_SIN, Maths.sin(turn));
        set(SkyShader.DEPTH, depth);
        sunLine = getLine(star.getHeight());
        moonLine = getLine(moon.getHeight());
        poleLine = south ? BELOW : getLine(POLE);
    }

    /**
     * Draw the sky over a panel of the map. The sun, the moon and the stars are the same over all the panels: each one
     * shows its part.
     * 
     * @param commands The frame.
     * @param ground The ground of the panel.
     * @param closeness How close the map is.
     */
    void draw(CommandBuffer commands, GroundPicture ground, double closeness)
    {
        if (ready)
        {
            final double ratio = (double) ground.getGround().getHeight() / ground.getGround().getWidth();
            set(SkyShader.SUN_X, sunColumn - ground.getPanel());
            set(SkyShader.MOON_X, moonColumn - ground.getPanel());
            set(SkyShader.POLE_X, poleColumn - ground.getPanel());
            set(SkyShader.SUN_Y, sunLine * ratio);
            set(SkyShader.MOON_Y, moonLine * ratio);
            set(SkyShader.POLE_Y, poleLine * ratio);
            set(SkyShader.HORIZON, HORIZON * ratio);
            set(SkyShader.SIZE, 1 / Math.sqrt(closeness));
            ground.draw(commands);
            commands.material(material);
        }
    }

    /**
     * Get the column of a body.
     * 
     * @param body The body.
     * @return The column, in widths of the picture: out of it behind the viewer.
     */
    private static double getColumn(Body body)
    {
        return MIDDLE + body.getSide() / WIDTH;
    }

    /**
     * Turn the lit side of the moon to the sun.
     * 
     * @param star The sun.
     * @param moon The moon.
     */
    private void setLimb(Body star, Body moon)
    {
        final double flat = Math.max(0.001, Maths.length(moon.getX(), moon.getY()));
        final double rightX = moon.getY() / flat;
        final double rightY = -moon.getX() / flat;
        final double ahead = star.getX() * moon.getX() + star.getY() * moon.getY() + star.getZ() * moon.getZ();
        final double up = (star.getZ() - ahead * moon.getZ()) / flat;
        set(SkyShader.LIMB_X, star.getX() * rightX + star.getY() * rightY);
        set(SkyShader.LIMB_Y, up);
        set(SkyShader.LIMB_Z, -ahead);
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
