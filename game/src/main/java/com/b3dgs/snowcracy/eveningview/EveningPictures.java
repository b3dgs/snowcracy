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
package com.b3dgs.snowcracy.eveningview;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.render.BlendMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.viewer.SmoothShader;

/**
 * The pictures of the evening: a soft light, a spark and a torch.
 */
final class EveningPictures
{
    /** The frames of the flame of a torch, beside each other. */
    static final int FLAMES = 6;
    /** The side of the light, in pixels. */
    private static final int GLOW = 128;
    /** The side of a spark, in pixels. */
    private static final int STAR = 32;
    /** The width of a torch, in pixels. */
    private static final int TORCH_WIDTH = 48;
    /** Its height, in pixels. */
    private static final int TORCH_HEIGHT = 64;
    /** The least that can be seen. */
    private static final double SEEN = 0.01;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** Mixes the pixels of the pictures drawn larger. */
    private final Material smooth;
    /** The texture of the light. */
    private final int glowTexture;
    /** The texture of a spark. */
    private final int starTexture;
    /** The texture of the torches. */
    private final int torchTexture;

    /**
     * Read the pictures.
     * 
     * @param renderer The renderer.
     * @param resources The game resources.
     */
    EveningPictures(RenderBackend renderer, Resources resources)
    {
        super();
        textures = renderer.getTextureStore();
        smooth = SmoothShader.createMaterial(renderer);
        glowTexture = create(resources, "glow.png");
        starTexture = create(resources, "star.png");
        torchTexture = create(resources, "torch.png");
    }

    /**
     * Read a picture.
     * 
     * @param resources The game resources.
     * @param name The name of the file.
     * @return The texture.
     * @throws UncheckedIOException If it cannot be read.
     */
    private int create(Resources resources, String name)
    {
        try (InputStream input = resources.open(new ResourceKey("images/evening/" + name)))
        {
            final PixelBuffer pixels = new PngDecoder().decode(input);
            return textures.create(pixels.getWidth(), pixels.getHeight(), pixels.copyPixels());
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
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
        draw(commands, glowTexture, GLOW, x, y, side, color, alpha);
    }

    /**
     * Add a spark to what is drawn.
     * 
     * @param commands The frame.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param side How wide it is, in pixels.
     * @param color Its color, opaque.
     * @param alpha How strong it is, from 0 to 1.
     */
    void drawStar(CommandBuffer commands, double x, double y, double side, int color, double alpha)
    {
        draw(commands, starTexture, STAR, x, y, side, color, alpha);
    }

    /**
     * Add a picture to what is drawn.
     * 
     * @param commands The frame.
     * @param texture The picture, a square.
     * @param size Its side, in its pixels.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param side How wide it is drawn, in pixels.
     * @param color Its color, opaque.
     * @param alpha How strong it is, from 0 to 1.
     */
    private void draw(CommandBuffer commands,
                      int texture,
                      int size,
                      double x,
                      double y,
                      double side,
                      int color,
                      double alpha)
    {
        final double half = side / 2;
        final boolean inside = x > -half && x < commands.getLogicalWidth() + half
                               && y > -half && y < commands.getLogicalHeight() + half;
        if (inside && alpha > SEEN)
        {
            final float scale = (float) (side / size);
            commands.add(texture, 0, 0, size, size)
                    .position((float) (x - half), (float) (y - half))
                    .scale(scale, scale)
                    .tint(color)
                    .alpha((float) Math.min(1, alpha))
                    .blend(BlendMode.ADDITIVE)
                    .material(smooth);
        }
    }

    /**
     * Draw a torch.
     * 
     * @param commands The frame.
     * @param flame The frame of its flame.
     * @param x The column of its foot, in pixels.
     * @param y The line of its foot, in pixels.
     * @param height How high it is, in pixels.
     */
    void drawTorch(CommandBuffer commands, int flame, double x, double y, double height)
    {
        final float scale = (float) (height / TORCH_HEIGHT);
        commands.add(torchTexture, flame * TORCH_WIDTH, 0, TORCH_WIDTH, TORCH_HEIGHT)
                .position((float) (x - height * TORCH_WIDTH / TORCH_HEIGHT / 2), (float) (y - height))
                .scale(scale, scale)
                .material(smooth);
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        textures.release(glowTexture);
        textures.release(starTexture);
        textures.release(torchTexture);
    }
}
