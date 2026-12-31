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
package com.b3dgs.snowcracy.parkview;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.isometric.Bitmap;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The pictures of the snowpark as they are in their files: each thing in the snow and in the grass, the riders with
 * their shadow, and the ground.
 */
final class ParkPictures
{
    /** The folder of the pictures. */
    private static final String FOLDER = "images/park/";
    /** The end of the names. */
    private static final String EXTENSION = ".png";
    /** The name of the ground. */
    private static final String GROUND = "ground";
    /** The end of the names of those without snow. */
    private static final String BARE_NAME = "-bare";

    /** Each thing in the grass. */
    private final List<Bitmap> bare = new ArrayList<>();
    /** Each thing in the snow. */
    private final List<Bitmap> snowy = new ArrayList<>();
    /** The riders. */
    private final Bitmap riders;
    /** The shadow of a rider. */
    private final Bitmap shadow;
    /** The ground in the grass. */
    private final Bitmap grass;
    /** The ground in the snow. */
    private final Bitmap snow;

    /**
     * Read the pictures.
     * 
     * @param resources The game resources.
     * @param pause Stops for a moment from time to time.
     */
    ParkPictures(Resources resources, Pause pause)
    {
        super();
        for (final Decor decor : Decor.values())
        {
            final String name = decor.name().toLowerCase(Locale.ENGLISH).replace('_', '-');
            bare.add(read(resources, name + BARE_NAME, pause));
            snowy.add(read(resources, name, pause));
        }
        riders = read(resources, "riders", pause);
        shadow = read(resources, "shadow", pause);
        grass = read(resources, GROUND + BARE_NAME, pause);
        snow = read(resources, GROUND, pause);
    }

    /**
     * Read a picture.
     * 
     * @param resources The game resources.
     * @param name Its name.
     * @param pause Stops for a moment from time to time.
     * @return The picture.
     */
    private static Bitmap read(Resources resources, String name, Pause pause)
    {
        return Bitmap.read(resources, new ResourceKey(FOLDER + name + EXTENSION), pause);
    }

    /**
     * Get the picture of a thing.
     * 
     * @param index Its index in {@link Decor}.
     * @param covered Whether it is in the snow.
     * @return The picture.
     */
    Bitmap get(int index, boolean covered)
    {
        return (covered ? snowy : bare).get(index);
    }

    /**
     * Get the riders.
     * 
     * @return The picture, one row for each outfit.
     */
    Bitmap getRiders()
    {
        return riders;
    }

    /**
     * Get the shadow of a rider.
     * 
     * @return The picture.
     */
    Bitmap getShadow()
    {
        return shadow;
    }

    /**
     * Get the ground.
     * 
     * @param covered Whether it is in the snow.
     * @return The picture, with its cells side by side.
     */
    Bitmap getGround(boolean covered)
    {
        return covered ? snow : grass;
    }
}
