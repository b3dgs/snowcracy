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

import com.b3dgs.snowcracy.resort.LiftFamily;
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
    /** The tunnel of a moving carpet. */
    private static final Outline ARCH =
        Outline.line(-4.6, 4, -4.6, -0.6, -3.4, -3.6, 0, -5, 3.4, -3.6, 4.6, -0.6, 4.6, 4);
    /** The belt of a moving carpet. */
    private static final Outline BELT = Outline.line(-5.6, 4, 5.6, 4);
    /** The head of who stands on it. */
    private static final Outline HEAD = Outline.ellipse(0, -1.6, 1.4, 1.4);
    /** The body of who stands on it. */
    private static final Outline BODY = Outline.line(0, -0.6, 0, 3.4);
    /** The rope of a rope tow. */
    private static final Outline ROPE = Outline.line(-5, 3, 5, -3);
    /** The hand on the rope. */
    private static final Outline HAND = Outline.circle(2);
    /** The pole of a surface lift. */
    private static final Outline POLE = Outline.line(0, -4.5, 0, 3);
    /** The disc of a platter lift. */
    private static final Outline PLATTER = Outline.ellipse(0, 3, 2.6, 1.3);
    /** The bar of a T-bar lift. */
    private static final Outline BAR = Outline.line(-3.6, 3, 3.6, 3);
    /** The cable of the other lifts. */
    private static final Outline CABLE = Outline.line(-4.5, -4.6, 4.5, -4.6);
    /** What holds a chair or a cabin. */
    private static final Outline ARM = Outline.line(0, -4.6, 0, -1.5);
    /** A chair. */
    private static final Outline CHAIR = Outline.line(-3.8, -1.6, -3.8, 2.9, 3.8, 2.9, 3.8, -1.6);
    /** The seat of a fast chair. */
    private static final Outline SEAT = Outline.box(-3.8, 2.1, 3.8, 4.3);
    /** The back of a seat. */
    private static final Outline BACK = Outline.line(0, -1, 0, 1.6);
    /** The width between the first and the last back. */
    private static final double BACKS = 4.6;
    /** A round cabin. */
    private static final Outline EGG = Outline.ellipse(0, 1.1, 3, 3.4);
    /** The window of a round cabin. */
    private static final Outline EGG_WINDOW = Outline.box(-1.8, -0.4, 1.8, 1);
    /** A cabin. */
    private static final Outline CABIN = Outline.roundBox(new Box(-3.8, -2.2, 7.6, 6), 1.2);
    /** The window of a cabin. */
    private static final Outline WINDOW = Outline.box(-2.6, -1, 2.6, 0.9);
    /** The cabin of a cable car. */
    private static final Outline LARGE = Outline.roundBox(new Box(-5.4, -1.6, 10.8, 5.2), 1);
    /** The window of the cabin of a cable car. */
    private static final Outline LARGE_WINDOW = Outline.box(-4.2, -0.5, 4.2, 1.3);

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
        if (type.getFamily() == LiftFamily.CARPET)
        {
            pen.draw(ARCH, placement, line * 0.8, Sheet.BLACK);
            pen.draw(BELT, placement, line, Sheet.BLACK);
            pen.fill(HEAD, placement, Sheet.BLACK);
            pen.draw(BODY, placement, line * 1.4, Sheet.BLACK);
        }
        else if (type.getFamily() == LiftFamily.SURFACE)
        {
            drawSurface(type, placement);
        }
        else
        {
            pen.draw(CABLE, placement, line, Sheet.BLACK);
            pen.draw(ARM, placement, line, Sheet.BLACK);
            if (type.getFamily() == LiftFamily.CHAIR)
            {
                drawChair(type, placement);
            }
            else
            {
                drawCabin(type, placement);
            }
        }
    }

    /**
     * Draw what pulls the skiers.
     * 
     * @param type The kind of lift.
     * @param placement The place of the symbol.
     */
    private void drawSurface(LiftType type, Placement placement)
    {
        final double line = LINE * placement.scale();
        pen.draw(type == LiftType.ROPE_TOW ? ROPE : POLE, placement, line, Sheet.BLACK);
        if (type == LiftType.T_BAR)
        {
            pen.draw(BAR, placement, line, Sheet.BLACK);
        }
        else
        {
            pen.fill(type == LiftType.ROPE_TOW ? HAND : PLATTER, placement, Sheet.BLACK);
        }
    }

    /**
     * Draw a chair, with a back for each seat.
     * 
     * @param type The kind of lift.
     * @param placement The place of the symbol.
     */
    private void drawChair(LiftType type, Placement placement)
    {
        final double line = LINE * placement.scale();
        final int seats = type.getFigures().seats();
        pen.draw(CHAIR, placement, line, Sheet.BLACK);
        for (int i = 0; i < seats; i++)
        {
            final double x = placement.x() + (i / (seats - 1.0) - 0.5) * BACKS * placement.scale();
            pen.draw(BACK, Placement.at(x, placement.y(), placement.scale()), line * 0.5, Sheet.BLACK);
        }
        if (type == LiftType.EXPRESS_4 || type == LiftType.EXPRESS_6)
        {
            pen.fill(SEAT, placement, Sheet.BLACK);
        }
    }

    /**
     * Draw a cabin.
     * 
     * @param type The kind of lift.
     * @param placement The place of the symbol.
     */
    private void drawCabin(LiftType type, Placement placement)
    {
        final Outline cabin;
        final Outline window;
        if (type == LiftType.EGG)
        {
            cabin = EGG;
            window = EGG_WINDOW;
        }
        else
        {
            cabin = type == LiftType.GONDOLA ? CABIN : LARGE;
            window = type == LiftType.GONDOLA ? WINDOW : LARGE_WINDOW;
        }
        pen.fill(cabin, placement, Sheet.BLACK);
        pen.fill(window, placement, Sheet.WHITE);
    }
}
