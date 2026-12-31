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
package com.b3dgs.snowcracy.terrain;

import java.util.function.ToDoubleFunction;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Field;
import com.b3dgs.snowcracy.numeric.Grid;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The ground of a ski area: a square of {@value #SIZE} meters seen from its front, and the ranges behind it.
 *
 * <p>
 * A place is given in meters, <code>x</code> to the right and <code>y</code> away from the viewer, or in sides of the
 * area, <code>u</code> and <code>v</code>, as in {@link Field}.
 * </p>
 */
public final class Terrain
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the mountain, each read once beside what it shapes)

    /** The side of the area, in meters. */
    public static final double SIZE = 10_000;
    /** Columns and rows of the ground. */
    private static final int GRID = 512;
    /** Distance between two cells, in meters. */
    private static final double CELL = SIZE / (GRID - 1);
    /** Passes of the slides that soften the steepest sides. */
    private static final int SLIDES = 36;
    /** Chance of a lake. */
    private static final double LAKE_EDGE = 0.65;

    /**
     * Get how much a place belongs to the ranges behind the area.
     * 
     * @param v The place from front to back.
     * @return The share, 0 in the area and 1 at its back.
     */
    static double getBack(double v)
    {
        return Maths.smooth(0.88, 0.99, v);
    }

    /** Cuts the computation of the map into slices. */
    private final Pause pause = new Pause();
    /** The settings of the area. */
    private final MapSettings settings;
    /** The fold with the first panel of the map, <code>null</code> on this one. */
    private final Fold fold;
    /** The ridge with the opposite valley this ground is in, <code>null</code> without one. */
    private final Ridge ridge;
    /** The side the sun turns to when both are lit the same way. */
    private final int sunSide;
    /** The noise of what is laid on the ground, the same on all the panels of the map. */
    private final Noise noise;
    /** The shape of the massif. */
    private final Massif massif;
    /** The ranges behind the area. */
    private final FarRanges ranges;
    /** The direction of the sun. */
    private final Sun sun;
    /** The altitude of the lowest ground, in meters. */
    private final double base;
    /** The altitude of the highest point, the far ranges included, in meters. */
    private final double highest;
    /** The height of the highest summit over it, in meters. */
    private final double rise;
    /** The altitude where the forest ends, in meters. */
    private final double treeLine;
    /** The altitudes of the area, in meters. */
    private final Field near = Field.ofArea(new Grid(GRID, GRID));
    /** The altitudes of the ranges behind it, in meters. */
    private final Field far;
    /** The lake: 1 in the water. */
    private final Grid lake = new Grid(GRID, GRID);
    /** The water of each cell, high along the valley lines. */
    private final Grid flow;

    /**
     * Create the ground.
     * 
     * @param settings The settings of the area.
     */
    public Terrain(MapSettings settings)
    {
        this(settings, null, null);
    }

    /**
     * Create the ground of a panel that goes on from another one: with the same lowest ground, the same light, the same
     * forest and the same ranges behind it.
     * 
     * @param settings The settings of the area; its highest summit follows from the first panel.
     * @param fold The fold with the first panel.
     */
    public Terrain(MapSettings settings, Fold fold)
    {
        this(settings, fold, null);
    }

    /**
     * Create the ground of the opposite valley, behind the ridge of another one: with the same summits, the same lowest
     * ground, the same forest and the same sun.
     * 
     * @param settings The settings of the area; its highest summit follows from the first side.
     * @param ridge The ridge.
     */
    public Terrain(MapSettings settings, Ridge ridge)
    {
        this(settings, null, ridge);
    }

    /**
     * Create the ground.
     * 
     * @param settings The settings of the area.
     * @param fold The fold with the first panel, <code>null</code> without one.
     * @param ridge The ridge with the first side, <code>null</code> without one.
     */
    private Terrain(MapSettings settings, Fold fold, Ridge ridge)
    {
        super();
        this.settings = settings;
        this.fold = fold;
        this.ridge = ridge;
        final Terrain first = fold == null ? null : fold.getFirst();
        final Terrain back = ridge == null ? null : ridge.first();
        final Terrain known = back == null ? first : back;
        final RandomSource random = Measures.createRandom(settings);
        final Noise shape = createNoise(settings);
        noise = first == null ? shape : first.noise;
        final Measures drawn = Measures.draw(settings, random);
        rise = keep(back, drawn.rise(), ground -> ground.rise);
        base = keep(known, drawn.base(), ground -> ground.base);
        treeLine = keep(known, drawn.treeLine(), ground -> ground.treeLine);
        massif = new Massif(settings, shape, random, rise, fold, ridge);
        ranges = first == null ? new FarRanges(noise, random, rise * drawn.ranges(), pause) : first.ranges;
        final int side = random.nextDouble() < 0.5 ? 1 : -1;
        sunSide = (int) keep(known, side, ground -> ground.sunSide);
        sun = first == null ? Sun.of(settings.exposure(), sunSide) : first.sun;
        far = createFar(getMapRise() * 0.16);
        final RiverErosion rivers = new RiverErosion(massif, far, shape, pause);
        flow = rivers.getFlow().resize(GRID);
        pause.take();
        final Grid ground = rivers.getGround().resize(GRID);
        pause.take();
        shape(ground.blur(1), shape, random);
        highest = Math.max(getHighest(near), getHighest(far));
    }

    /**
     * Create the noise of an area.
     * 
     * @param settings The settings of the area.
     * @return The noise.
     */
    static Noise createNoise(MapSettings settings)
    {
        return new Noise(settings.getGroundSeed() * 31 + 0x5bd1e995L);
    }

    /**
     * Keep a figure of another ground.
     * 
     * @param known The other ground, <code>null</code> without one.
     * @param drawn The figure without another ground.
     * @param figure Gives the figure.
     * @return The figure.
     */
    private static double keep(Terrain known, double drawn, ToDoubleFunction<Terrain> figure)
    {
        return known == null ? drawn : figure.applyAsDouble(known);
    }

    /**
     * Create the ranges behind the area, which go on from those of the first panel.
     * 
     * @param floor The height of the valley before them, in meters.
     * @return Their altitudes, in meters.
     */
    private Field createFar(double floor)
    {
        return fold == null ? ranges.build(floor) : ranges.build(floor, fold, fold.getFirst().far, base);
    }

    /**
     * Give the ground its last shape: the slides, the village, the fold, the lake and the altitudes.
     * 
     * @param ground The ground the rivers left.
     * @param noise The noise of the slides.
     * @param random The random numbers of the area.
     */
    private void shape(Grid ground, Noise noise, RandomSource random)
    {
        slide(fill(ground.getValues(), noise));
        flattenVillage();
        pause.take();
        if (fold != null)
        {
            FarRanges.fold(near, fold.getFirst().near, fold, base);
            FarRanges.fold(Field.ofArea(flow), Field.ofArea(fold.getFirst().flow), fold, 0);
        }
        if (ridge != null)
        {
            join(near, ridge.first().near, base);
            join(Field.ofArea(flow), Field.ofArea(ridge.first().flow), 0);
        }
        final Relief relief = settings.area().getRelief();
        if (relief != null)
        {
            relief.lakes().forEach(place -> new Lake(place, random).dig(near, lake.getValues()));
        }
        else if (random.nextDouble() < LAKE_EDGE)
        {
            Lake.dig(massif, random, near, lake.getValues());
        }
        pause.take();
        raise(near.grid().getValues());
        raise(far.grid().getValues());
    }

    /**
     * Turn the ground at the ridge into the one of the first side.
     * 
     * @param field The ground, changed.
     * @param other The ground of the first side.
     * @param more What the ground of the first side has more, in meters.
     */
    private void join(Field field, Field other, double more)
    {
        final int width = field.grid().getWidth();
        final float[] values = field.grid().getValues();
        for (int i = 0; i < values.length; i++)
        {
            pause.take(i, width);
            final double u = field.getU(i % width);
            final double v = field.getV(i / width);
            final double share = ridge.getShare(u, v);
            if (share > 0)
            {
                final double height = other.get(Ridge.getOtherU(u), Ridge.getOtherV(v)) - more;
                values[i] = (float) Maths.mix(values[i], height, share);
            }
        }
    }

    /**
     * Get the shape of the massif.
     * 
     * @return The shape.
     */
    Massif getMassif()
    {
        return massif;
    }

    /**
     * Get the altitude of the highest point of some ground.
     * 
     * @param ground The ground.
     * @return The altitude, in meters.
     */
    private static double getHighest(Field ground)
    {
        double top = 0;
        for (final float altitude : ground.grid().getValues())
        {
            top = Math.max(top, altitude);
        }
        return top;
    }

    /**
     * Get the settings of the area.
     * 
     * @return The settings.
     */
    public MapSettings getSettings()
    {
        return settings;
    }

    /**
     * Get the pauses of what computes the map from this ground.
     * 
     * @return The pauses.
     */
    public Pause getPause()
    {
        return pause;
    }

    /**
     * Get the noise of the area, to vary what is laid on it. It is read at the place on the first panel of the map.
     * 
     * @return The noise.
     * @see #getFirstU(double, double)
     */
    public Noise getNoise()
    {
        return noise;
    }

    /**
     * Get the place on the first panel of the map, to read what is the same on all the panels.
     * 
     * @param u The place from left to right, in sides of the area.
     * @param v The place from front to back, in sides of the area.
     * @return The place from left to right on the first panel.
     */
    public double getFirstU(double u, double v)
    {
        return fold == null ? u : fold.getFirstU(u, v);
    }

    /**
     * Get the place of this panel on the map.
     * 
     * @return The number of panels from the first one, positive to the right.
     */
    public int getPanel()
    {
        return fold == null ? 0 : fold.getSide();
    }

    /**
     * Tell whether this ground is the one of an opposite valley.
     * 
     * @return <code>true</code> if it shares its ridge with another one.
     */
    public boolean isOpposite()
    {
        return ridge != null;
    }

    /**
     * Get the place of the ridge.
     * 
     * @param u The place from left to right.
     * @return The place from front to back.
     */
    public double getCrestV(double u)
    {
        return massif.getCrestV(u);
    }

    /**
     * Get the fold with the first panel of the map.
     * 
     * @return The fold, <code>null</code> on the first panel.
     */
    public Fold getFold()
    {
        return fold;
    }

    /**
     * Get the height of the river over the lowest ground.
     * 
     * @param u The place from left to right.
     * @return The height, in meters.
     */
    double getFloor(double u)
    {
        return massif.getFloor(u);
    }

    /**
     * Get the direction of the sun.
     * 
     * @return The sun.
     */
    public Sun getSun()
    {
        return sun;
    }

    /**
     * Get the altitude of the lowest ground.
     * 
     * @return The altitude, in meters.
     */
    public double getBase()
    {
        return base;
    }

    /**
     * Get the altitude of the highest point, the far ranges included.
     * 
     * @return The altitude, in meters.
     */
    public double getHighest()
    {
        return highest;
    }

    /**
     * Get the height of the highest summit over the lowest ground.
     * 
     * @return The height, in meters.
     */
    public double getRise()
    {
        return rise;
    }

    /**
     * Get the height of the highest summit of the first panel of the map over the lowest ground, to measure the same
     * way on all the panels.
     * 
     * @return The height, in meters.
     */
    public double getMapRise()
    {
        return fold == null ? rise : fold.getFirst().rise;
    }

    /**
     * Get the altitude where the forest ends.
     * 
     * @return The altitude, in meters.
     */
    public double getTreeLine()
    {
        return treeLine;
    }

    /**
     * Get the altitudes of the area.
     * 
     * @return The altitudes, in meters.
     */
    public Field getNear()
    {
        return near;
    }

    /**
     * Get the altitudes of the ranges behind the area.
     * 
     * @return The altitudes, in meters.
     */
    public Field getFar()
    {
        return far;
    }

    /**
     * Get the cells of the lake, on the grid of the area.
     * 
     * @return The cells, 1 in the water and 0 elsewhere.
     */
    public Grid getLake()
    {
        return lake;
    }

    /**
     * Get the water of each cell, on the grid of the area.
     * 
     * @return The logarithm in base 2 of the ground each cell drains.
     */
    public Grid getFlow()
    {
        return flow;
    }

    /**
     * Get the place of the valley line, where the river runs.
     * 
     * @param u The place from left to right.
     * @return The place from front to back.
     */
    public double getValley(double u)
    {
        return massif.getValley(u);
    }

    /**
     * Get the place of the flat ground kept for the village, from left to right.
     * 
     * @return The place, in sides of the area.
     */
    public double getVillageU()
    {
        return massif.getVillageU();
    }

    /**
     * Get the place of the flat ground kept for the village, from front to back.
     * 
     * @return The place, in sides of the area.
     */
    public double getVillageV()
    {
        return massif.getVillageV();
    }

    /**
     * Get the altitude of a place of the area or of the ranges behind it.
     * 
     * @param u The place from left to right, in sides of the area.
     * @param v The place from front to back, in sides of the area.
     * @return The altitude, in meters.
     */
    public double getAltitude(double u, double v)
    {
        return v <= 1 ? near.get(u, v) : far.get(u, v);
    }

    /**
     * Get the altitude of a place of the area or of the ranges behind it, along smooth curves.
     * 
     * @param u The place from left to right, in sides of the area.
     * @param v The place from front to back, in sides of the area.
     * @return The altitude, in meters.
     */
    public double getSmoothAltitude(double u, double v)
    {
        return v <= 1 ? near.getSmooth(u, v) : far.getSmooth(u, v);
    }

    /**
     * Get the slope of a place of the area.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @return The slope, in percent.
     */
    public double getSlope(double x, double y)
    {
        return 100 * Maths.length(getRise(x, y, CELL, 0), getRise(x, y, 0, CELL));
    }

    /**
     * Get the direction a place of the area looks at: the way down.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @return The direction.
     */
    public Exposure getExposure(double x, double y)
    {
        final double right = getRise(x, y, CELL, 0);
        final double back = getRise(x, y, 0, CELL);
        final int northX = settings.exposure().getNorthX();
        final int northY = settings.exposure().getNorthY();
        final double north = -right * northX - back * northY;
        final double east = -right * northY + back * northX;
        if (Math.abs(north) >= Math.abs(east))
        {
            return north >= 0 ? Exposure.NORTH : Exposure.SOUTH;
        }
        return east >= 0 ? Exposure.EAST : Exposure.WEST;
    }

    /**
     * Tell whether a place is in the lake.
     * 
     * @param u The place from left to right, in sides of the area.
     * @param v The place from front to back, in sides of the area.
     * @return <code>true</code> in the water.
     */
    public boolean isLake(double u, double v)
    {
        return lake.getNearest(u * (GRID - 1), v * (GRID - 1)) > 0;
    }

    /**
     * Get how the ground rises around a place.
     * 
     * @param x The place from left to right, in meters.
     * @param y The place from front to back, in meters.
     * @param dx The distance read on both sides to the right, in meters.
     * @param dy The distance read on both sides to the back, in meters.
     * @return The rise, in meters per meter.
     */
    private double getRise(double x, double y, double dx, double dy)
    {
        final double after = near.get((x + dx) / SIZE, (y + dy) / SIZE);
        final double before = near.get((x - dx) / SIZE, (y - dy) / SIZE);
        return (after - before) / (2 * (dx + dy));
    }

    /**
     * Fill the ground with the eroded massif, scaled to the height asked for, with small bumps.
     * 
     * @param eroded The heights, in meters.
     * @param shape The noise of the shape of the ground.
     * @return The highest step from each cell to the next one, in meters.
     */
    private float[] fill(float[] eroded, Noise shape)
    {
        double peak = 0;
        for (int i = 0; i < GRID * GRID * 0.87; i++)
        {
            peak = Math.max(peak, eroded[i]);
        }
        final float[] heights = near.grid().getValues();
        final float[] steps = new float[heights.length];
        for (int i = 0; i < heights.length; i++)
        {
            pause.take(i, GRID);
            final double u = near.getU(i % GRID);
            final double v = near.getV(i / GRID);
            final double back = getBack(v);
            final double height = eroded[i] * Maths.mix(rise / peak, 1, back);
            final double bumped = height + 3.5 * shape.getFractal(u * 34, v * 34, 3) * Maths.smooth(20, 200, height);
            final double steep = 1 + 1.1 * massif.getRoughness() * Maths.smooth(0.55, 0.9, bumped / rise) + 3 * back;
            heights[i] = (float) bumped;
            steps[i] = (float) (settings.maxSlope() / 100 * steep * CELL);
        }
        return steps;
    }

    /**
     * Let the ground slide down until no side is too steep.
     * 
     * @param steps The highest step from each cell to the next one, in meters.
     */
    private void slide(float[] steps)
    {
        for (int pass = 0; pass < SLIDES; pass++)
        {
            pause.take();
            for (int i = 0; i < steps.length; i++)
            {
                if (i % GRID < GRID - 1)
                {
                    slide(steps, i, i + 1);
                }
            }
            for (int i = 0; i < steps.length - GRID; i++)
            {
                slide(steps, i, i + GRID);
            }
        }
    }

    /**
     * Move the ground between two cells too far from each other.
     * 
     * @param steps The highest step from each cell to the next one, in meters.
     * @param first The first cell.
     * @param second The second cell.
     */
    private void slide(float[] steps, int first, int second)
    {
        final float[] heights = near.grid().getValues();
        final double difference = (double) heights[first] - heights[second];
        final double over = Math.abs(difference) - Math.min(steps[first], steps[second]);
        if (over > 0)
        {
            final float moved = Maths.round(Math.copySign(over * 0.25, difference));
            heights[first] -= moved;
            heights[second] += moved;
        }
    }

    /**
     * Make a gentle shelf for the village.
     */
    private void flattenVillage()
    {
        final double u = getVillageU();
        final double v = getVillageV();
        final double level = near.get(u, v);
        final float[] heights = near.grid().getValues();
        for (int i = 0; i < heights.length; i++)
        {
            pause.take(i, GRID);
            final double depth = near.getV(i / GRID) - v;
            final double distance = Maths.length((near.getU(i % GRID) - u) / 0.07, depth / 0.036);
            if (distance < 1)
            {
                heights[i] = (float) Maths.mix(heights[i],
                                               level + depth * SIZE * 0.05,
                                               Maths.smooth(1, 0.45, distance));
            }
        }
    }

    /**
     * Turn heights over the lowest ground into altitudes.
     * 
     * @param heights The heights, changed.
     */
    private void raise(float[] heights)
    {
        final float floor = Maths.round(base);
        for (int i = 0; i < heights.length; i++)
        {
            heights[i] += floor;
        }
    }
}
