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
package com.b3dgs.snowcracy.painting;

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Sun;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The trees of the area, from far to near. The forest is streaked along the way down and torn by gullies of snow, dense
 * and dark on the shaded sides, thin and dry in the light. It is planted once: a part of the picture looked at closer
 * has the same trees.
 */
final class Forest
{
    // CHECKSTYLE OFF: MagicNumber (weights of the forest, each read once beside what it weighs)

    /** The places where a tree may grow on a side of the area. */
    private static final double PLACES = 900;
    /** The rows of such places. */
    private static final int ROWS = 884;
    /** The places of a row. */
    private static final int COLUMNS = 864;
    /** The values of a tree: its place on the whole picture and from front to back, its size, look and tone. */
    private static final int VALUES = 7;

    /** Width where the trees of a panel of the map can pass over the fold, in pixels. */
    private static final double EDGE = 30;

    /** What is painted. */
    private final Subject subject;
    /** The ground. */
    private final Terrain terrain;
    /** The relief of the ski area. */
    private final Relief relief;
    /** The broad streaks. */
    private final Streaks streaks;
    /** The ground without trees. */
    private final Clearings clearings;
    /** The amount of forest, from 0 to 1. */
    private final double amount;
    /** The values of the trees, one tree after the other. */
    private float[] trees = new float[VALUES * 1024];
    /** The number of trees. */
    private int count;

    /**
     * Plant the forest.
     * 
     * @param subject What is painted, on the whole picture.
     * @param relief The relief of the ski area.
     * @param streaks The broad streaks.
     * @param beside The forest of the first panel of the map, <code>null</code> to plant it.
     */
    Forest(Subject subject, Relief relief, Streaks streaks, Forest beside)
    {
        super();
        this.subject = subject;
        terrain = subject.terrain();
        this.relief = relief;
        this.streaks = streaks;
        clearings = new Clearings(terrain, subject.resort());
        amount = terrain.getSettings().trees();
        plant();
        if (beside != null)
        {
            copyEdge(beside);
        }
    }

    /**
     * Copy the trees at the edge of the first panel of the map: a branch can pass over the fold.
     * 
     * @param beside The forest of the first panel.
     */
    private void copyEdge(Forest beside)
    {
        final double width = subject.panorama().getFullWidth();
        final double shift = terrain.getPanel() * width;
        for (int i = 0; i < beside.count; i++)
        {
            final double x = beside.getX(i) - shift;
            if (Math.abs(x - width / 2) < width / 2 + EDGE)
            {
                add(x,
                    beside.getY(i),
                    beside.getV(i),
                    beside.getSize(i),
                    beside.getLook(i),
                    beside.getTone(i),
                    beside.getDry(i));
            }
        }
    }

    /**
     * Get the number of trees.
     * 
     * @return The number of trees.
     */
    int size()
    {
        return count;
    }

    /**
     * Get the column of a tree.
     * 
     * @param tree The index of the tree.
     * @return The column on the whole picture.
     */
    float getX(int tree)
    {
        return trees[tree * VALUES];
    }

    /**
     * Get the line of the foot of a tree.
     * 
     * @param tree The index of the tree.
     * @return The line on the whole picture.
     */
    float getY(int tree)
    {
        return trees[tree * VALUES + 1];
    }

    /**
     * Get the place of a tree from front to back.
     * 
     * @param tree The index of the tree.
     * @return The place, in sides of the area.
     */
    float getV(int tree)
    {
        return trees[tree * VALUES + 2];
    }

    /**
     * Get the height of a tree.
     * 
     * @param tree The index of the tree.
     * @return The height, in pixels of the front of a picture of the reference size.
     */
    float getSize(int tree)
    {
        return trees[tree * VALUES + 3];
    }

    /**
     * Get the look of a tree.
     * 
     * @param tree The index of the tree.
     * @return The look, from 0 to 1.
     */
    float getLook(int tree)
    {
        return trees[tree * VALUES + 4];
    }

    /**
     * Get how bright a tree is.
     * 
     * @param tree The index of the tree.
     * @return The factor of its colors, under 0 in the shade.
     */
    float getTone(int tree)
    {
        return trees[tree * VALUES + 5];
    }

    /**
     * Get how dry a tree is.
     * 
     * @param tree The index of the tree.
     * @return The share, from 0 to 1.
     */
    float getDry(int tree)
    {
        return trees[tree * VALUES + 6];
    }

    /**
     * Plant the trees.
     */
    private void plant()
    {
        final RandomSource random = new RandomSource(terrain.getSettings().seed() * 131 + 77);
        final Grid grid = relief.heights().grid();
        for (int i = 0; i < ROWS * COLUMNS && amount > 0; i++)
        {
            terrain.getPause().take(i, COLUMNS);
            final int row = i / COLUMNS;
            final double u = 0.02 + (i % COLUMNS + random.nextDouble()) / PLACES;
            final double v = 0.985 - (row - random.nextDouble()) / PLACES;
            final double chance = random.nextDouble();
            final double height = random.nextDouble();
            final double look = random.nextDouble();
            final int cell = grid.getNearestIndex(u * (grid.getWidth() - 1), v * (grid.getHeight() - 1));
            if (!clearings.isClear(cell) && terrain.getLake().getValues()[cell] <= 0)
            {
                plant(new Place(u, v, terrain.getFirstU(u, v), cell), chance, height, look);
            }
        }
    }

    /**
     * Plant a tree if one grows at a place.
     * 
     * @param place The place.
     * @param chance A random share, from 0 to 1: the tree grows if the forest is denser.
     * @param height A random share for its height, from 0 to 1.
     * @param look A random share for its shape and colors, from 0 to 1.
     */
    private void plant(Place place, double chance, double height, double look)
    {
        final Noise noise = terrain.getNoise();
        final double u = place.u;
        final double v = place.v;
        final double mapU = place.mapU;
        final double shade = getShade(place.cell);
        final double detail = noise.getFractal(mapU * 31 + 5, v * 31, 2);
        final double altitude = relief.heights().grid().getValues()[place.cell];
        final double band = Maths.smooth(terrain.getTreeLine() + 90,
                                         terrain.getTreeLine() - 260,
                                         altitude + 230 * noise.get(mapU * 17, v * 17) + 150 * detail);
        final double dense = getDensity(place, detail, shade) * band;
        if (dense < 0.02 || !isVisible(u, v))
        {
            return;
        }
        final double density = dense * getTear(place, dense);
        if (chance <= density * 0.9)
        {
            final boolean sunny = relief.shadows().getValues()[place.cell] < 0.25 && shade < 0.25;
            final double stand = 0.5 + 0.5 * noise.get(mapU * 44 + 12, v * 44);
            final double dry = Maths.smooth(0.25, 0.85, 0.6 * stand + 0.4 * chance / Math.max(0.05, density));
            final double tone = 0.62 + 0.36 * stand + 0.34 * look;
            add(subject.panorama().getX(u, v),
                subject.panorama().getY(u, v),
                v,
                (3.6 + 4.6 * height * height + 1.2 * look) * (0.72 + 0.4 * band),
                look,
                sunny ? tone : -tone,
                dry);
        }
    }

    /**
     * Add a tree.
     * 
     * @param values Its values.
     */
    private void add(double... values)
    {
        if ((count + 1) * VALUES > trees.length)
        {
            trees = Arrays.copyOf(trees, trees.length * 2);
        }
        for (int i = 0; i < VALUES; i++)
        {
            trees[count * VALUES + i] = (float) values[i];
        }
        count++;
    }

    /**
     * Get how much a cell is turned away from the light.
     * 
     * @param cell The index of the cell.
     * @return The slope away from the light, in meters per meter.
     */
    private double getShade(int cell)
    {
        final Sun light = terrain.getSun();
        return -(relief.softX().getValues()[cell] * light.x() + relief.softY().getValues()[cell] * light.y())
               / light.getGroundLength();
    }

    /**
     * Get the slope of a cell.
     * 
     * @param cell The index of the cell.
     * @return The slope, in meters per meter.
     */
    private double getSlope(int cell)
    {
        return Maths.length(relief.slopeX().getValues()[cell], relief.slopeY().getValues()[cell]);
    }

    /**
     * Get how dense the forest is, before the gullies.
     * 
     * @param place The place.
     * @param detail The noise of the edges of the forest.
     * @param shade How much it is turned away from the light.
     * @return The density, from 0 to 1.
     */
    private double getDensity(Place place, double detail, double shade)
    {
        final Noise noise = terrain.getNoise();
        final double slope = getSlope(place.cell);
        final double limit = Maths.mix(0.5, -0.24, amount);
        final double patch = Maths.smooth(limit - 0.16,
                                          limit + 0.2,
                                          noise.getFractal(place.mapU * 6.5 + 3, place.v * 6.5 + 9, 3)
                                                       + 0.45 * detail
                                                       - 0.42 * Maths.clamp(shade, -0.5, 0.5)
                                                       + 0.25 * Maths.smooth(0.1, 0.45, slope));
        final double ground = Maths.smooth(0.05, 0.17, slope) * (1 - Maths.smooth(0.8, 1.15, slope));
        final boolean low = relief.heights().grid().getValues()[place.cell] < terrain.getBase() + 90;
        final double copse = low ? Maths.smooth(0.16,
                                                0.34,
                                                noise.getFractal(place.mapU * 17 + 2, place.v * 17 + 7, 2))
                                   * 0.8
                                 : 0;
        return Math.max(patch * ground, copse * (0.3 + 1.4 * amount));
    }

    /**
     * Get how much the gullies and the water leave of the forest: the steeper the ground, the clearer the streaks.
     * 
     * @param place The place.
     * @param density The density of the forest, from 0 to 1.
     * @return The share left, from 0 to 1.
     */
    private double getTear(Place place, double density)
    {
        final Panorama panorama = subject.panorama();
        final double streak = streaks.get((int) panorama.getX(place.u, place.v), (int) panorama.getY(place.u, place.v));
        final double torn = 0.5 * terrain.getNoise().getFractal(place.mapU * 58 + 1, place.v * 58 + 2, 2)
                            + density
                            - 0.62
                            - 1.15 * streak * Maths.smooth(0.08, 0.3, getSlope(place.cell));
        return Maths.smooth(-0.55, 0.08, torn)
               * (1 - 0.8 * Maths.smooth(7.2, 9, terrain.getFlow().getValues()[place.cell]));
    }

    /**
     * Tell whether a tree is seen, away from the edges of the picture.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return <code>true</code> if it is.
     */
    private boolean isVisible(double u, double v)
    {
        final Panorama panorama = subject.panorama();
        final double y = panorama.getY(u, v);
        return y >= 12 && panorama.isVisible(u, v);
    }

    /**
     * A place where a tree may grow.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param mapU The place from left to right on the first panel of the map.
     * @param cell The index of the nearest cell of the ground.
     */
    private record Place(double u, double v, double mapU, int cell)
    {
        // Values only.
    }
}
