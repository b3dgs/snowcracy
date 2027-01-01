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

package com.b3dgs.snowcracy.avalancheview;

import java.util.List;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.viewer.SmoothShader;

/**
 * The pictures of the avalanches.
 */
final class SlidePictures
{
    /** The pictures with several looks have this number of them, beside each other. */
    static final int LOOKS = 4;
    /** The pictures of a charge that goes off. */
    static final int BLASTS = 8;
    /** The light of what shines by itself. */
    static final int BRIGHT = 0xFFFFFFFF;
    /** The folder of the files. */
    private static final String FOLDER = "images/avalanche/";
    /** The file of each picture, in the order of {@link Kind}. */
    static final List<ResourceKey> FILES = List.of(new ResourceKey(FOLDER + "crown.png"),
                                                   new ResourceKey(FOLDER + "track.png"),
                                                   new ResourceKey(FOLDER + "debris.png"),
                                                   new ResourceKey(FOLDER + "powder.png"),
                                                   new ResourceKey(FOLDER + "blast.png"),
                                                   new ResourceKey(FOLDER + "carrier.png"));
    /** The least that can be seen. */
    private static final double SEEN = 0.01;
    /** The center of a picture, as a share of its size. */
    private static final double CENTER = 0.5;

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** Mixes the pixels of the pictures drawn larger. */
    private final Material smooth;
    /** The texture of each picture. */
    private final int[] ids = new int[FILES.size()];
    /** The width of a look of each picture, in pixels. */
    private final int[] widths = new int[FILES.size()];
    /** The height of each picture, in pixels. */
    private final int[] heights = new int[FILES.size()];
    /** The light of the hour. */
    private int light;

    /**
     * Create the pictures.
     * 
     * @param renderer The renderer.
     * @param files The files of the pictures, read.
     */
    SlidePictures(RenderBackend renderer, PictureFiles files)
    {
        super();
        textures = renderer.getTextureStore();
        smooth = SmoothShader.createMaterial(renderer);
        for (final Kind kind : Kind.values())
        {
            final int index = kind.ordinal();
            final PixelBuffer pixels = files.get(FILES.get(index));
            ids[index] = textures.create(pixels.getWidth(), pixels.getHeight(), pixels.copyPixels());
            widths[index] = pixels.getWidth() / kind.looks;
            heights[index] = pixels.getHeight();
        }
    }

    /**
     * Take the light of the hour.
     * 
     * @param tint Its color, opaque.
     */
    void setLight(int tint)
    {
        light = tint;
    }

    /**
     * Draw a picture.
     * 
     * @param commands The frame.
     * @param kind The picture.
     * @param look Which of its looks.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param width Its width, in pixels.
     * @param height Its height, in pixels.
     * @param angle How it is turned, in degrees counter-clockwise.
     * @param alpha How opaque it is, from 0 to 1.
     */
    void draw(CommandBuffer commands, // CHECKSTYLE IGNORE LINE: ParameterNumber|TrailingComment
              Kind kind,
              int look,
              double x,
              double y,
              double width,
              double height,
              double angle,
              double alpha)
    {
        final double reach = Math.max(width, height);
        final boolean inside = x > -reach && x < commands.getLogicalWidth() + reach
                               && y > -reach && y < commands.getLogicalHeight() + reach;
        if (inside && alpha > SEEN)
        {
            final int index = kind.ordinal();
            final int wide = widths[index];
            final int high = heights[index];
            commands.add(ids[index], look * wide, 0, wide, high)
                    .pivot((float) (wide * CENTER), (float) (high * CENTER))
                    .position((float) x, (float) y)
                    .scale((float) (width / wide), (float) (height / high))
                    .rotation((float) angle)
                    .tint(light)
                    .alpha((float) Math.min(1, alpha))
                    .material(smooth);
        }
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        for (final int texture : ids)
        {
            textures.release(texture);
        }
    }

    /**
     * What is drawn.
     */
    enum Kind
    {
        /** Where the snow broke. */
        CROWN(1),
        /** The snow swept on the way. */
        TRACK(LOOKS),
        /** The snow stopped at the bottom. */
        DEBRIS(LOOKS),
        /** The cloud. */
        POWDER(LOOKS),
        /** A charge that goes off, from the flash to the last of the smoke. */
        BLAST(BLASTS),
        /** What takes the charges along the cable. */
        CARRIER(1);

        /** The number of looks beside each other. */
        private final int looks;

        /**
         * Create a picture.
         * 
         * @param looks The number of looks beside each other.
         */
        Kind(int looks)
        {
            this.looks = looks;
        }
    }
}
