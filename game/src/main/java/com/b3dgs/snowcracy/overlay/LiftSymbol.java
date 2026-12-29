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

import com.b3dgs.snowcracy.resort.LiftType;

/**
 * Draws the symbol of a kind of lift.
 */
final class LiftSymbol
{
    // CHECKSTYLE OFF: MagicNumber (the drawings of the symbols, in units from their center)

    /** The width of the lines, in units. */
    private static final double LINE = 1.5;
    /** The disc around the symbol. */
    private static final Outline DISC = Outline.circle(8);
    /** The pole of a drag lift. */
    private static final Outline POLE = Outline.line(0, -4.5, 0, 3);
    /** The bar of a drag lift. */
    private static final Outline BAR = Outline.line(-3.6, 3, 3.6, 3);
    /** The cable of the other lifts. */
    private static final Outline CABLE = Outline.line(-4.5, -4.6, 4.5, -4.6);
    /** What holds a chair or a cabin. */
    private static final Outline ARM = Outline.line(0, -4.6, 0, -1.5);
    /** A chair. */
    private static final Outline CHAIR = Outline.line(-3.4, -1.6, -3.4, 2.6, 3.4, 2.6, 3.4, -1.6);
    /** The seat of a large chair. */
    private static final Outline SEAT = Outline.box(-3.4, 0.4, 3.4, 2.6);
    /** A cabin. */
    private static final Outline CABIN = Outline.roundBox(new Box(-3.6, -2.2, 7.2, 6), 1.2);
    /** The window of a cabin. */
    private static final Outline WINDOW = Outline.box(-2.4, -1, 2.4, 0.9);

    /** Keeps the shapes. */
    private final Sketch pen;

    /**
     * Create the symbols.
     * 
     * @param pen Keeps the shapes.
     */
    LiftSymbol(Sketch pen)
    {
        super();
        this.pen = pen;
    }

    /**
     * Draw a symbol.
     * 
     * @param type The kind of lift.
     * @param placement Where it is drawn.
     */
    void draw(LiftType type, Placement placement)
    {
        final double line = LINE * placement.scale();
        pen.fill(DISC, placement, Sheet.WHITE);
        pen.draw(DISC, placement, line, Sheet.BLACK);
        if (type == LiftType.DRAG)
        {
            pen.draw(POLE, placement, line, Sheet.BLACK);
            pen.draw(BAR, placement, line, Sheet.BLACK);
        }
        else
        {
            pen.draw(CABLE, placement, line, Sheet.BLACK);
            pen.draw(ARM, placement, line, Sheet.BLACK);
        }
        if (type == LiftType.CHAIR || type == LiftType.EXPRESS)
        {
            pen.draw(CHAIR, placement, line, Sheet.BLACK);
        }
        if (type == LiftType.EXPRESS)
        {
            pen.fill(SEAT, placement, Sheet.BLACK);
        }
        if (type == LiftType.GONDOLA)
        {
            pen.fill(CABIN, placement, Sheet.BLACK);
            pen.fill(WINDOW, placement, Sheet.WHITE);
        }
    }
}
