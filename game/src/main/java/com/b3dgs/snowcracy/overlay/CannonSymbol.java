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

/**
 * Draws the symbol of the snow cannons: a snow crystal.
 */
final class CannonSymbol
{
    // CHECKSTYLE OFF: MagicNumber (the drawing of the symbol, in units from its center)

    /** The color of the snow cannons. */
    static final int COLOR = 0xFF0A82A0;
    /** The width of the lines, in units. */
    private static final double LINE = 1.7;
    /** The width of the light line around the symbol, in units. */
    private static final double EDGE = 2.4;
    /** The branches of the crystal. */
    private static final int BRANCHES = 6;
    /** The disc of the symbol. */
    private static final Outline DISC = Outline.circle(8);
    /** A line through the crystal, for two branches: the symbol is too small for more details. */
    private static final Outline BRANCH = Outline.line(0, -5.4, 0, 5.4);

    /** Keeps the shapes. */
    private final Sketch pen;

    /**
     * Create the symbol.
     * 
     * @param pen Keeps the shapes.
     */
    CannonSymbol(Sketch pen)
    {
        super();
        this.pen = pen;
    }

    /**
     * Draw the symbol.
     * 
     * @param placement Where it is drawn.
     */
    void draw(Placement placement)
    {
        final double scale = placement.scale();
        pen.draw(DISC, placement, EDGE * scale, Sheet.WHITE);
        pen.fill(DISC, placement, COLOR);
        for (int i = 0; i < BRANCHES / 2; i++)
        {
            pen.draw(BRANCH,
                     Placement.turned(placement.x(), placement.y(), scale, 2 * Math.PI * i / BRANCHES),
                     LINE * scale,
                     Sheet.WHITE);
        }
    }
}
