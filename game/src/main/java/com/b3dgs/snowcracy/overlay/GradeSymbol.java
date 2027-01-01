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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.snowcracy.resort.Grade;

/**
 * Draws the sign of a grade: each has a shape of its own, so that the runs are told apart without their color.
 */
final class GradeSymbol
{
    // CHECKSTYLE OFF: MagicNumber (the shapes of the signs, in units from their center)

    /** Half of the side of the place it takes, in units. */
    static final double REACH = 9;
    /** The width of the light line around the sign, in units. */
    private static final double EDGE = 3;
    /** A disc, the easiest. */
    private static final Outline DISC = Outline.circle(5.6);
    /** A square. */
    private static final Outline SQUARE = Outline.box(-5, -5, 5, 5);
    /** A triangle that points up. */
    private static final Outline TRIANGLE = Outline.of(0, -6.6, 6.6, 5, -6.6, 5);
    /** A square on its corner, the hardest. */
    private static final Outline DIAMOND = Outline.of(0, -7.2, 7.2, 0, 0, 7.2, -7.2, 0);
    /** The sign of a ski route: the pole that marks it in the snow. */
    private static final Outline POLE = Outline.box(-2.8, -7.5, 2.8, 7.5);
    /** The dark bands of the pole. */
    private static final Outline BANDS = Outline.box(-2.8, -4.5, 2.8, -1.5);
    /** The space between two bands. */
    private static final double BAND_STEP = 6;

    // CHECKSTYLE ON: MagicNumber

    /** Keeps the shapes. */
    private final Sketch pen;

    /**
     * Create the symbol.
     * 
     * @param pen Keeps the shapes.
     */
    GradeSymbol(Sketch pen)
    {
        super();
        this.pen = pen;
    }

    /**
     * Draw the sign of a grade.
     * 
     * @param grade The grade.
     * @param placement Where it is drawn.
     */
    void draw(Grade grade, Placement placement)
    {
        final Outline shape = getShape(grade);
        pen.draw(shape, placement, EDGE * placement.scale(), Sheet.WHITE);
        pen.fill(shape, placement, grade.getColor());
        if (grade.isRoute())
        {
            pen.fill(BANDS, placement, Sheet.BLACK);
            pen.fill(BANDS,
                     Placement.at(placement.x(), placement.y() + BAND_STEP * placement.scale(), placement.scale()),
                     Sheet.BLACK);
        }
    }

    /**
     * Get the shape of a grade.
     * 
     * @param grade The grade.
     * @return The shape, another one for each grade.
     */
    static Outline getShape(Grade grade)
    {
        return switch (grade)
        {
            case GREEN -> DISC;
            case BLUE -> SQUARE;
            case RED -> TRIANGLE;
            case BLACK -> DIAMOND;
            case ROUTE -> POLE;
        };
    }
}
