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
package com.b3dgs.snowcracy.hud;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.crowd.PictureSheet;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.school.Age;
import com.b3dgs.snowcracy.school.Course;

/**
 * The badges of the ski school, read when the first one is shown.
 */
final class BadgePictures
{
    /** The file: a column for each course, and for each age a row on skis then one on a snowboard. */
    private static final ResourceKey FILE = new ResourceKey("images/school/badges.png");
    /** On skis, or on a snowboard. */
    private static final int GEARS = 2;

    /** The game resources. */
    private final Resources resources;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The pictures, <code>null</code> before the first one is shown. */
    private PictureSheet sheet;

    /**
     * Create the pictures, without reading them.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     */
    BadgePictures(Resources resources, TextureStore textures)
    {
        super();
        this.resources = resources;
        this.textures = textures;
    }

    /**
     * Set the size.
     * 
     * @param side The side of a badge, in pixels.
     */
    void setSize(int side)
    {
        if (sheet == null)
        {
            sheet = new PictureSheet(new PictureFiles(resources, List.of(FILE), Pause.NONE).get(FILE),
                                     textures,
                                     Course.values().length,
                                     GEARS * Age.values().length);
        }
        sheet.setWidth(side);
    }

    /**
     * Draw a badge, once its size is set.
     * 
     * @param commands The frame.
     * @param course The course it ends.
     * @param age Who learns.
     * @param board Whether on a snowboard.
     * @param x The column of its middle, in pixels.
     * @param y The line under it, in pixels.
     * @param alpha How opaque it is, from 0 to 1.
     */
    void draw(CommandBuffer commands, Course course, Age age, boolean board, double x, double y, double alpha)
    {
        sheet.draw(commands, course.ordinal(), GEARS * age.ordinal() + (board ? 1 : 0), x, y, alpha);
    }

    /**
     * Release the texture.
     */
    void close()
    {
        if (sheet != null)
        {
            sheet.close();
        }
    }
}
