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
import java.util.Comparator;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkPlan;

/**
 * What stands on the slope of the snowpark, the farthest first. A thing is cut in upright strips of half a cell, each
 * at the depth of its nearest cell, so that it hides what is behind it and nothing else.
 */
final class ParkScenery
{
    /** The cells of the natural ground, after the ones of the groomed snow. */
    private static final int KINDS = ParkSheet.GROUNDS / 2;
    /** The groomed columns above the park, where the riders wait. */
    private static final int TOP = 5;
    /** The groomed columns under it. */
    private static final int BOTTOM = 4;
    /** The first column with firs. */
    private static final int FIRST_COLUMN = -26;
    /** The columns with firs. */
    private static final int COLUMNS = 94;
    /** The first row with firs. */
    private static final int FIRST_ROW = -32;
    /** The rows with firs. */
    private static final int ROWS = 74;
    /** The cells of the run beside the park, without firs. */
    private static final int RUN = 3;
    /** The cells in which the forest gets thick. */
    private static final double EDGE = 9;
    /** The firs by cell in the forest. */
    private static final double DENSITY = 0.42;
    /** Makes a number of the column. */
    private static final long SPREAD_X = 7_919;
    /** Makes a number of the row. */
    private static final long SPREAD_Y = 104_729;
    /** What always stands above the park. */
    private static final List<Fixed> TOP_DECOR = List.of(new Fixed(Decor.ARCH, -1, 3),
                                                         new Fixed(Decor.HUT, -6, 11),
                                                         new Fixed(Decor.GROOMER, -2, 12),
                                                         new Fixed(Decor.FLAG, -1, 1),
                                                         new Fixed(Decor.FLAG, -1, 8));
    /** The numbers drawn for a cell. */
    private static final int NUMBERS = 1_000;

    /** What stands there. */
    private final List<Item> items = new ArrayList<>();

    /**
     * Sort what stands in a park.
     * 
     * @param park The park.
     */
    ParkScenery(ParkEditor park)
    {
        super();
        for (final Fixture fixture : park.getPlan().fixtures())
        {
            add(fixture, !park.isBuilt(fixture));
        }
        for (int tx = 0; tx < ParkPlan.COLUMNS; tx++)
        {
            add(Decor.FENCE, tx, ParkPlan.ROWS);
            add(Decor.FENCE, tx, -1);
        }
        for (final Fixed fixed : TOP_DECOR)
        {
            add(fixed.thing(), fixed.tx(), fixed.ty());
        }
        add(Decor.FLAG, ParkPlan.COLUMNS, -1);
        add(Decor.FLAG, ParkPlan.COLUMNS, ParkPlan.ROWS);
        for (int i = 0; i < COLUMNS * ROWS; i++)
        {
            addFir(FIRST_COLUMN + i % COLUMNS, FIRST_ROW + i / COLUMNS);
        }
        items.sort(Comparator.comparingInt(Item::depth));
    }

    /**
     * Get the picture of a cell of the ground.
     * 
     * @param tx Its column, even out of the park.
     * @param ty Its row, even out of the park.
     * @return The index of its picture.
     */
    static int getGround(int tx, int ty)
    {
        final boolean groomed = ty >= 0 && ty < ParkPlan.ROWS && tx >= -TOP && tx < ParkPlan.COLUMNS + BOTTOM;
        return getNumber(tx, ty) % KINDS + (groomed ? 0 : KINDS);
    }

    /**
     * Get a number of a cell, always the same.
     * 
     * @param tx Its column.
     * @param ty Its row.
     * @return The number, from 0 to {@link #NUMBERS}.
     */
    private static int getNumber(int tx, int ty)
    {
        return (int) Math.floorMod(RandomSource.mix64(tx * SPREAD_X + ty * SPREAD_Y), (long) NUMBERS);
    }

    /**
     * Add a fir, if one grows on a cell.
     * 
     * @param tx The column of the cell.
     * @param ty Its row.
     */
    private void addFir(int tx, int ty)
    {
        final int beside = Math.max(-ty, ty - ParkPlan.ROWS + 1) - RUN;
        final int number = getNumber(tx, ty);
        if (number < NUMBERS * DENSITY * Maths.clamp(beside / EDGE, 0, 1))
        {
            add(Decor.getFir(number % Decor.FIRS), tx, ty);
        }
    }

    /**
     * Add the strips of a feature. The halfpipe is under its riders, but for its near deck.
     * 
     * @param fixture The feature.
     * @param planned Whether it is only planned.
     */
    private void add(Fixture fixture, boolean planned)
    {
        final Decor thing = Decor.get(fixture.feature());
        final int depth = fixture.tx() - fixture.ty();
        final boolean pipe = fixture.feature().getKind() == Feature.Kind.PIPE;
        for (int strip = 0; strip < thing.getColumns() + thing.getRows(); strip++)
        {
            if (pipe)
            {
                final int far = strip - 2 * Math.min(thing.getRows() - 1, strip) - 1;
                items.add(new Item(thing, strip, fixture.tx(), fixture.ty(), depth + far, planned));
                items.add(createStrip(Decor.HALFPIPE_FRONT, strip, fixture.tx(), fixture.ty(), planned));
            }
            else
            {
                items.add(createStrip(thing, strip, fixture.tx(), fixture.ty(), planned));
            }
        }
    }

    /**
     * Add the strips of a piece of decor.
     * 
     * @param thing What it is.
     * @param tx The first column.
     * @param ty The first row.
     */
    private void add(Decor thing, int tx, int ty)
    {
        for (int strip = 0; strip < thing.getColumns() + thing.getRows(); strip++)
        {
            items.add(createStrip(thing, strip, tx, ty, false));
        }
    }

    /**
     * Create a strip at the depth of its nearest cell.
     * 
     * @param thing What it is.
     * @param strip The index of the strip, from the left.
     * @param tx The first column of the thing.
     * @param ty Its first row.
     * @param planned Whether it is only planned.
     * @return The strip.
     */
    private static Item createStrip(Decor thing, int strip, int tx, int ty, boolean planned)
    {
        final int columns = thing.getColumns();
        final int near = strip < columns ? strip : 2 * columns - 1 - strip;
        return new Item(thing, strip, tx, ty, tx - ty + near, planned);
    }

    /**
     * Get what stands there.
     * 
     * @return The strips, the farthest first.
     */
    List<Item> getItems()
    {
        return items;
    }

    /**
     * Something that is drawn at once.
     * 
     * @param thing What it is.
     * @param strip The index of the strip of its picture.
     * @param tx The first column of the thing.
     * @param ty Its first row.
     * @param depth The depth of the strip, the farthest first.
     * @param planned Whether it is only planned.
     */
    record Item(Decor thing, int strip, int tx, int ty, int depth, boolean planned)
    {
        // Values only.
    }

    /**
     * Something that always stands at the same place.
     * 
     * @param thing The thing.
     * @param tx Its first column.
     * @param ty Its first row.
     */
    private record Fixed(Decor thing, int tx, int ty)
    {
        // The fields are enough.
    }
}
