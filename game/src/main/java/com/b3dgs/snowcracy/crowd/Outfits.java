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
package com.b3dgs.snowcracy.crowd;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The pictures of the skiers, in the size they are shown at.
 */
public final class Outfits
{
    /** The outfits of the adults. */
    public static final int ADULTS = 6;
    /** The outfits of the children, after the ones of the adults. */
    public static final int CHILDREN = 2;
    /** The outfit of the instructors of the ski school, after the ones of the children. */
    private static final int INSTRUCTORS = 1;
    /** The pose down to the left. */
    public static final int LEFT = 0;
    /** The pose down to the right. */
    public static final int RIGHT = 1;
    /** The pose of those who wait or are pulled up. */
    public static final int STANDING = 2;
    /** The pose on a chair. */
    public static final int SITTING = 3;
    /** The poses. */
    private static final int POSES = 4;
    /** On skis. */
    public static final int SKIS = 0;
    /** On a snowboard. */
    public static final int BOARD = 1;
    /** What the equipment changes: skis, or a snowboard. */
    private static final int GEARS = 2;
    /** The file. */
    private static final ResourceKey FILE = new ResourceKey("images/visitors/skiers.png");

    /** The pictures. */
    private final PictureSheet sheet;

    /**
     * Load the pictures.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @throws java.io.UncheckedIOException If they cannot be read.
     */
    public Outfits(Resources resources, TextureStore textures)
    {
        super();
        sheet = new PictureSheet(resources, textures, FILE, GEARS * POSES, ADULTS + CHILDREN + INSTRUCTORS);
    }

    /**
     * Set the size.
     * 
     * @param size The side of a picture, in pixels.
     */
    public void setSize(int size)
    {
        sheet.setWidth(size);
    }

    /**
     * Draw a skier or a snowboarder.
     * 
     * @param commands The frame.
     * @param outfit The outfit.
     * @param pose The pose.
     * @param gear The equipment.
     * @param x The column of its middle, in pixels.
     * @param y The line under it, in pixels.
     * @param alpha How opaque it is, from 0 to 1.
     */
    public void draw(CommandBuffer commands, int outfit, int pose, int gear, double x, double y, double alpha)
    {
        sheet.draw(commands, gear * POSES + pose, outfit, x, y, alpha);
    }

    /**
     * Release the texture.
     */
    public void close()
    {
        sheet.close();
    }
}
