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

import com.b3dgs.snowcracy.resort.NordicTrail;

/**
 * The sign of the cross-country ski trails: a skier in full stride on a green plate.
 */
final class NordicSymbol
{
    // CHECKSTYLE OFF: MagicNumber (the shapes of the sign, in units from its center)

    /** Half of the side of the place it takes, in units. */
    static final double REACH = 9;
    /** The width of the light line around the sign, in units. */
    private static final double EDGE = 3;
    /** The width of the lines of the skier, in units. */
    private static final double LINE = 1.3;
    /** The plate. */
    private static final Outline PLATE = Outline.roundBox(new Box(-7, -7, 14, 14), 3);
    /** The head. */
    private static final Outline HEAD = Outline.ellipse(1.9, -4.3, 1.25, 1.25);
    /** The body and the legs. */
    private static final Outline BODY = Outline.line(-4, 3.3, -1.4, 1.9, -0.6, 0, 1.2, -2.4);
    /** The leg in front. */
    private static final Outline LEG = Outline.line(-0.6, 0, 1.7, 1.1, 1.5, 3.6);
    /** The arm and its pole. */
    private static final Outline POLE = Outline.line(1, -2.2, 3.4, -0.9, 3.9, 3.6);
    /** The ski. */
    private static final Outline SKI = Outline.line(-5, 4.6, 4.6, 4.6);

    // CHECKSTYLE ON: MagicNumber

    /**
     * Shapes only.
     */
    private NordicSymbol()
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
        final double scale = placement.scale();
        pen.draw(PLATE, placement, EDGE * scale, Sheet.WHITE);
        pen.fill(PLATE, placement, NordicTrail.COLOR);
        pen.fill(HEAD, placement, Sheet.WHITE);
        pen.draw(BODY, placement, LINE * scale, Sheet.WHITE);
        pen.draw(LEG, placement, LINE * scale, Sheet.WHITE);
        pen.draw(POLE, placement, LINE * scale / 2, Sheet.WHITE);
        pen.draw(SKI, placement, LINE * scale / 2, Sheet.WHITE);
    }
}
