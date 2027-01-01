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

import com.b3dgs.snowcracy.resort.BlastLine;

/**
 * The sign of the blasting lines: a charge that hangs from its cable, on an orange plate.
 */
final class BlastSymbol
{
    // CHECKSTYLE OFF: MagicNumber (the shapes of the sign, in units from its center)

    /** Half of the side of the place it takes, in units. */
    static final double REACH = 9;
    /** The width of the light line around the sign, in units. */
    private static final double EDGE = 3;
    /** The width of the lines, in units. */
    private static final double LINE = 1.2;
    /** The plate. */
    private static final Outline PLATE = Outline.roundBox(new Box(-7, -7, 14, 14), 3);
    /** The cable. */
    private static final Outline CABLE = Outline.line(-5.6, -3, 5.6, -5);
    /** The rope of the charge. */
    private static final Outline ROPE = Outline.line(0, -4, 0, 0);
    /** The charge. */
    private static final Outline CHARGE = Outline.ellipse(0, 1.2, 2.3, 2.3);
    /** The flashes around it. */
    private static final Outline[] FLASHES =
    {
        Outline.line(-3.6, 3.4, -5.2, 4.9), Outline.line(0, 4.7, 0, 6.2), Outline.line(3.6, 3.4, 5.2, 4.9)
    };

    // CHECKSTYLE ON: MagicNumber

    /**
     * Shapes only.
     */
    private BlastSymbol()
    {
        super();
    }

    /**
     * Draw the symbol.
     * 
     * @param pen Keeps the shapes.
     * @param placement Its place.
     */
    static void draw(Sketch pen, Placement placement)
    {
        final double width = LINE * placement.scale();
        pen.draw(PLATE, placement, EDGE * placement.scale(), Sheet.WHITE);
        pen.fill(PLATE, placement, BlastLine.COLOR);
        pen.draw(CABLE, placement, width, Sheet.WHITE);
        pen.draw(ROPE, placement, width / 2, Sheet.WHITE);
        pen.fill(CHARGE, placement, Sheet.WHITE);
        for (final Outline flash : FLASHES)
        {
            pen.draw(flash, placement, width, Sheet.WHITE);
        }
    }
}
