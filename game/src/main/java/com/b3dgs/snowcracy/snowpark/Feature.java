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
package com.b3dgs.snowcracy.snowpark;

import java.util.Locale;

import com.b3dgs.snowcracy.resort.Grade;

/**
 * What can be ridden in a snowpark. Each one covers whole cells: its columns go down the slope, its rows across it.
 */
public enum Feature
{
    // CHECKSTYLE OFF: MagicNumber (the size of each feature)
    /** A wide box, the first one to slide on. */
    BOX(Kind.SLIDE, Grade.GREEN, 2, 1),
    /** An arched box. */
    RAINBOW(Kind.SLIDE, Grade.BLUE, 2, 1),
    /** A straight steel rail. */
    RAIL(Kind.SLIDE, Grade.BLUE, 3, 1),
    /** A rail that goes down, flat, then down. */
    KINK(Kind.SLIDE, Grade.RED, 3, 1),
    /** A small jump. */
    JUMP_SMALL(Kind.JUMP, Grade.GREEN, 4, 2),
    /** A jump over a table. */
    JUMP_MEDIUM(Kind.JUMP, Grade.BLUE, 6, 2),
    /** A big jump. */
    JUMP_BIG(Kind.JUMP, Grade.RED, 9, 3),
    /** Two walls of snow to go from one to the other. */
    HALFPIPE(Kind.PIPE, Grade.RED, 14, 4);
    // CHECKSTYLE ON: MagicNumber

    /** What it is made of. */
    private final Kind kind;
    /** The level it asks. */
    private final Grade grade;
    /** The cells down the slope. */
    private final int columns;
    /** The cells across it. */
    private final int rows;

    /**
     * Create a feature.
     * 
     * @param kind What it is made of.
     * @param grade The level it asks, as the runs.
     * @param columns The cells down the slope.
     * @param rows The cells across it.
     */
    Feature(Kind kind, Grade grade, int columns, int rows)
    {
        this.kind = kind;
        this.grade = grade;
        this.columns = columns;
        this.rows = rows;
    }

    /**
     * Get what it is made of.
     * 
     * @return The kind.
     */
    public Kind getKind()
    {
        return kind;
    }

    /**
     * Get the level it asks.
     * 
     * @return The level, as the runs.
     */
    public Grade getGrade()
    {
        return grade;
    }

    /**
     * Get the cells it covers down the slope.
     * 
     * @return The columns.
     */
    public int getColumns()
    {
        return columns;
    }

    /**
     * Get the cells it covers across the slope.
     * 
     * @return The rows.
     */
    public int getRows()
    {
        return rows;
    }

    /**
     * Get its name in the files.
     * 
     * @return The name, in lower case.
     */
    public String getName()
    {
        return name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get the key of its name.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return "feature." + getName();
    }

    /**
     * How a feature is ridden.
     */
    public enum Kind
    {
        /** A box or a rail to slide on. */
        SLIDE,
        /** A jump of snow. */
        JUMP,
        /** A halfpipe of snow. */
        PIPE;

        /**
         * Tell whether it is shaped in the snow.
         * 
         * @return <code>false</code> for what is only put on it.
         */
        public boolean isSnow()
        {
            return this != SLIDE;
        }
    }
}
