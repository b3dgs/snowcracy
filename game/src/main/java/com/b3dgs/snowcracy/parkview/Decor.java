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

import com.b3dgs.snowcracy.snowpark.Feature;

/**
 * What can stand in the snowpark, one picture for each, in the order of the sheet.
 */
enum Decor
{
    /** A box. */
    BOX(Feature.BOX),
    /** A rail like a rainbow. */
    RAINBOW(Feature.RAINBOW),
    /** A straight rail. */
    RAIL(Feature.RAIL),
    /** A rail with bends. */
    KINK(Feature.KINK),
    /** A small jump. */
    JUMP_SMALL(Feature.JUMP_SMALL),
    /** A jump. */
    JUMP_MEDIUM(Feature.JUMP_MEDIUM),
    /** A big jump. */
    JUMP_BIG(Feature.JUMP_BIG),
    /** A halfpipe, without its near deck. */
    HALFPIPE(Feature.HALFPIPE),
    /** The near deck of a halfpipe, over its riders. */
    HALFPIPE_FRONT(Feature.HALFPIPE.getColumns(), Feature.HALFPIPE.getRows()),
    /** The arch at the top. */
    ARCH(1, 4),
    /** The hut of the shapers. */
    HUT(2, 2),
    /** Their groomer. */
    GROOMER(2, 1),
    /** A fir. */
    FIR_1(1, 1),
    /** Another fir. */
    FIR_2(1, 1),
    /** Another fir. */
    FIR_3(1, 1),
    /** Another fir. */
    FIR_4(1, 1),
    /** The net beside the park. */
    FENCE(1, 1),
    /** A flag. */
    FLAG(1, 1);

    /** All of them. */
    private static final Decor[] VALUES = values();
    /** The number of firs. */
    static final int FIRS = 4;

    /** The columns it covers. */
    private final int columns;
    /** The rows it covers. */
    private final int rows;

    /**
     * Create a picture of a feature.
     * 
     * @param feature The feature.
     */
    Decor(Feature feature)
    {
        this(feature.getColumns(), feature.getRows());
    }

    /**
     * Create a picture.
     * 
     * @param columns The columns it covers.
     * @param rows The rows it covers.
     */
    Decor(int columns, int rows)
    {
        this.columns = columns;
        this.rows = rows;
    }

    /**
     * Get the picture of a feature.
     * 
     * @param feature The feature.
     * @return Its picture.
     */
    static Decor get(Feature feature)
    {
        return VALUES[feature.ordinal()];
    }

    /**
     * Get a fir.
     * 
     * @param index Its index, less than {@link #FIRS}.
     * @return The fir.
     */
    static Decor getFir(int index)
    {
        return VALUES[FIR_1.ordinal() + index];
    }

    /**
     * Get the columns it covers.
     * 
     * @return The cells down the slope.
     */
    int getColumns()
    {
        return columns;
    }

    /**
     * Get the rows it covers.
     * 
     * @return The cells across the slope.
     */
    int getRows()
    {
        return rows;
    }
}
