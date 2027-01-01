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
package com.b3dgs.snowcracy.fleetview;

import java.util.List;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.render.BlendMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.viewer.SmoothShader;

/**
 * The pictures of a snow groomer: the machine from eight sides, the light of its lamps and the one of its beacon.
 */
final class GroomerPictures
{
    /** The file of the machine. */
    private static final ResourceKey MACHINE_FILE = new ResourceKey("images/groomers/groomer.png");
    /** The file of the light before it. */
    private static final ResourceKey BEAM_FILE = new ResourceKey("images/groomers/beam.png");
    /** The file of the light around it. */
    private static final ResourceKey GLOW_FILE = new ResourceKey("images/evening/glow.png");
    /** The files of the pictures, to read before. */
    static final List<ResourceKey> FILES = List.of(MACHINE_FILE, BEAM_FILE, GLOW_FILE);
    /** The sides the machine is drawn from, clockwise from the right. */
    private static final int SIDES = 8;
    /** The side of a picture of the machine, in pixels. */
    private static final int MACHINE_SIDE = 96;
    /** The line where it stands on the snow, in shares of the picture. */
    private static final double FOOT = 2.0 / 3;
    /** The side of the light around it, in pixels. */
    private static final int GLOW_SIDE = 128;
    /** The color of the lamps. */
    private static final int LAMP = 0xFFFFF0C8;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** Mixes the pixels of the pictures drawn larger. */
    private final Material smooth;
    /** The texture of the machine. */
    private final int machine;
    /** The texture of the light before it. */
    private final int beam;
    /** The size of this light, in pixels. */
    private final int beamWidth;
    /** Its height, in pixels. */
    private final int beamHeight;
    /** The texture of the light around it. */
    private final int glow;

    /**
     * Create the pictures.
     * 
     * @param renderer The renderer.
     * @param files The files of the pictures, read.
     */
    GroomerPictures(RenderBackend renderer, PictureFiles files)
    {
        super();
        textures = renderer.getTextureStore();
        smooth = SmoothShader.createMaterial(renderer);
        machine = create(files.get(MACHINE_FILE));
        final PixelBuffer light = files.get(BEAM_FILE);
        beam = create(light);
        beamWidth = light.getWidth();
        beamHeight = light.getHeight();
        glow = create(files.get(GLOW_FILE));
    }

    /**
     * Give a picture to the renderer.
     * 
     * @param pixels Its pixels.
     * @return The texture.
     */
    private int create(PixelBuffer pixels)
    {
        return textures.create(pixels.getWidth(), pixels.getHeight(), pixels.copyPixels());
    }

    /**
     * Get the picture of the machine for the way it goes.
     * 
     * @param headX Where it goes from left to right.
     * @param headY Where it goes from top to bottom.
     * @return The index of the picture, clockwise from the right.
     */
    static int getSide(double headX, double headY)
    {
        return Math.floorMod((int) Math.round(Maths.angle(headY, headX) / (2 * Math.PI) * SIDES), SIDES);
    }

    /**
     * Draw the machine.
     * 
     * @param commands The frame.
     * @param spot Where it goes.
     * @param turned Whether its tracks turned a little.
     * @param x The column where it stands, in pixels.
     * @param y The line where it stands, in pixels.
     * @param side How wide its picture is, in pixels.
     * @param alpha How opaque it is, from 0 to 1.
     */
    void drawMachine(CommandBuffer commands,
                     Spot spot,
                     boolean turned,
                     double x,
                     double y,
                     double side,
                     double alpha)
    {
        final float scale = (float) (side / MACHINE_SIDE);
        commands.add(machine,
                     getSide(spot.headX, spot.headY) * MACHINE_SIDE,
                     turned ? MACHINE_SIDE : 0,
                     MACHINE_SIDE,
                     MACHINE_SIDE)
                .position((float) (x - side / 2), (float) (y - side * FOOT))
                .scale(scale, scale)
                .alpha((float) alpha)
                .material(smooth);
    }

    /**
     * Add the light of the lamps to what is drawn.
     * 
     * @param commands The frame.
     * @param spot Where the machine goes.
     * @param x The column of the lamps, in pixels.
     * @param y The line of the lamps, in pixels.
     * @param length How far they light, in pixels.
     * @param alpha How strong they are, from 0 to 1.
     */
    void drawBeam(CommandBuffer commands, Spot spot, double x, double y, double length, double alpha)
    {
        final float scale = (float) (length / beamWidth);
        commands.add(beam, 0, 0, beamWidth, beamHeight)
                .pivot(0F, (float) (beamHeight / 2.0))
                .position((float) x, (float) y)
                .scale(scale, scale)
                .rotation((float) Math.toDegrees(Maths.angle(-spot.headY, spot.headX)))
                .tint(LAMP)
                .alpha((float) alpha)
                .blend(BlendMode.ADDITIVE)
                .material(smooth);
    }

    /**
     * Add a soft light to what is drawn.
     * 
     * @param commands The frame.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param side How wide it is, in pixels.
     * @param color Its color, opaque.
     * @param alpha How strong it is, from 0 to 1.
     */
    void drawGlow(CommandBuffer commands, double x, double y, double side, int color, double alpha)
    {
        final float scale = (float) (side / GLOW_SIDE);
        commands.add(glow, 0, 0, GLOW_SIDE, GLOW_SIDE)
                .position((float) (x - side / 2), (float) (y - side / 2))
                .scale(scale, scale)
                .tint(color)
                .alpha((float) alpha)
                .blend(BlendMode.ADDITIVE)
                .material(smooth);
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        textures.release(machine);
        textures.release(beam);
        textures.release(glow);
    }
}
