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
package com.b3dgs.snowcracy.townview;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.isometric.Bitmap;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownGround;

/**
 * The pictures of the town as they are in their files: each building without snow, under the snow, and its lights of
 * the night, then the trees and the rock, the lamps of the streets, what lives there, and the ground.
 */
final class TownPictures
{
    /** The folder of the pictures. */
    private static final String FOLDER = "images/town/";
    /** The end of the names. */
    private static final String EXTENSION = ".png";
    /** The end of the names of those under the snow. */
    private static final String COVERED = "-snow.png";
    /** The end of the names of the lights. */
    private static final String NIGHT = "-night.png";
    /** The ground. */
    static final ResourceKey GROUND_FILE = new ResourceKey("images/town/ground.png");
    /** The ground under the snow. */
    private static final ResourceKey GROUND_SNOW = new ResourceKey("images/town/ground-snow.png");
    /** The buildings. */
    private static final StructureType[] TYPES = StructureType.values();
    /** The number of buildings, trees and rocks. */
    private static final int BUILDINGS = TYPES.length + TownGround.ROCK;
    /** The number of buildings, trees, rocks and lamps of the streets. */
    static final int COUNT = BUILDINGS + 2;

    /** Each thing without snow. */
    private final List<Bitmap> plain = new ArrayList<>();
    /** Each thing under the snow. */
    private final List<Bitmap> snowy = new ArrayList<>();
    /** The lights of each building, <code>null</code> for what has none. */
    private final List<Bitmap> lights = new ArrayList<>();
    /** What lives there. */
    private final LifePictures life;
    /** The ground without snow. */
    private final Bitmap ground;
    /** The ground under the snow. */
    private final Bitmap snow;

    /**
     * Read the pictures.
     * 
     * @param resources The game resources.
     * @param pause Stops for a moment from time to time.
     */
    TownPictures(Resources resources, Pause pause)
    {
        super();
        for (int i = 0; i < COUNT; i++)
        {
            plain.add(Bitmap.read(resources, getFile(i, EXTENSION), pause));
            snowy.add(Bitmap.read(resources, getFile(i, COVERED), pause));
            final boolean lit = i < TYPES.length || i >= BUILDINGS;
            lights.add(lit ? Bitmap.read(resources, getFile(i, NIGHT), pause) : null);
        }
        life = new LifePictures(resources, pause);
        ground = Bitmap.read(resources, GROUND_FILE, pause);
        snow = Bitmap.read(resources, GROUND_SNOW, pause);
    }

    /**
     * Get a file.
     * 
     * @param index The index of the thing: the buildings, the trees, the rock, then the lamps.
     * @param end The end of its name.
     * @return The file.
     */
    private static ResourceKey getFile(int index, String end)
    {
        final int nature = index - TYPES.length + 1;
        final String name;
        if (nature <= 0)
        {
            name = TYPES[index].getName().replace('_', '-');
        }
        else if (index >= BUILDINGS)
        {
            name = "street-lamp-" + (index - BUILDINGS + 1);
        }
        else
        {
            name = nature == TownGround.ROCK ? "rock" : "tree-" + nature;
        }
        return new ResourceKey(FOLDER + name + end);
    }

    /**
     * Get the index of what grows on a cell.
     * 
     * @param nature What grows, from 1.
     * @return The index of its picture.
     */
    static int getNature(int nature)
    {
        return TYPES.length + nature - 1;
    }

    /**
     * Get the picture of a thing.
     * 
     * @param index Its index.
     * @param covered Whether it is under the snow.
     * @return The picture.
     */
    Bitmap get(int index, boolean covered)
    {
        return (covered ? snowy : plain).get(index);
    }

    /**
     * Get the lights of a building.
     * 
     * @param index Its index.
     * @return The lights, <code>null</code> for a tree or a rock.
     */
    Bitmap getLights(int index)
    {
        return lights.get(index);
    }

    /**
     * Get the index of the lamp of a street.
     * 
     * @param across Whether the street goes along the rows, and not along the columns.
     * @return The index of its picture.
     */
    static int getLamp(boolean across)
    {
        return across ? BUILDINGS + 1 : BUILDINGS;
    }

    /**
     * Get what lives in the town.
     * 
     * @return The pictures.
     */
    LifePictures getLife()
    {
        return life;
    }

    /**
     * Get the ground.
     * 
     * @param covered Whether it is under the snow.
     * @return The picture, with its cells side by side.
     */
    Bitmap getGround(boolean covered)
    {
        return covered ? snow : ground;
    }
}
