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
package com.b3dgs.snowcracy.hud;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.guide.Spot;

/**
 * The small button that hides a part of what is over the map, and brings it back. Its arrow tells where the part goes.
 * Once the part is hidden, a sign tells what comes back.
 */
final class Fold
{
    // CHECKSTYLE OFF: MagicNumber (the shapes of the signs, in shares of the size of the button)
    /** Half of the button. */
    private static final double HALF = 0.5;
    /** How far the tip of the arrow is from the middle. */
    private static final double TIP = 0.12;
    /** Half the width of the arrow. */
    private static final double WING = 0.22;
    /** The thickness of the signs. */
    private static final double THICKNESS = 0.11;
    /** The distance between two lines of a sign. */
    private static final double STEP = 0.2;
    /** The length of the lines of the sign of the tools. */
    private static final double LENGTH = 0.52;
    /** The radius of the dot of the sign of the panel. */
    private static final double DOT = 0.075;
    /** The line of the stem under this dot. */
    private static final double STEM = -0.07;
    /** The heights of the bars of the sign of the figures. */
    private static final double[] BARS =
    {
        0.26, 0.5, 0.38
    };
    // CHECKSTYLE ON: MagicNumber

    /** What it asks. */
    private final Command command;
    /** Draws the signs. */
    private final Sign sign = new Sign();
    /** Whether the part is hidden. */
    private boolean folded;
    /** Whether the button is there. */
    private boolean present = true;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The side, in pixels. */
    private double side = 1;

    /**
     * Create the button.
     * 
     * @param command What it asks, one of {@link Command#FOLDS}.
     */
    Fold(Command command)
    {
        super();
        this.command = command;
    }

    /**
     * Get the side of a button.
     * 
     * @param letter The size of the letters, in pixels.
     * @return The side, in pixels.
     */
    static double getSide(int letter)
    {
        return Math.floor(Hud.ZOOM * letter);
    }

    /**
     * Take whether the part is hidden.
     * 
     * @param hidden <code>true</code> if it is.
     */
    void setFolded(boolean hidden)
    {
        folded = hidden;
    }

    /**
     * Tell whether the part is hidden.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isFolded()
    {
        return folded;
    }

    /**
     * Show or hide the button itself.
     * 
     * @param there <code>true</code> to show it.
     */
    void setPresent(boolean there)
    {
        present = there;
    }

    /**
     * Tell whether the button itself is there.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isPresent()
    {
        return present;
    }

    /**
     * Give its place.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param size The side, in pixels.
     */
    void setPlace(double left, double top, double size)
    {
        x = left;
        y = top;
        side = size;
    }

    /**
     * Get its place.
     * 
     * @return The place.
     */
    Spot getSpot()
    {
        return new Spot(x, y, side, side);
    }

    /**
     * Find the button at a point.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return What it asks, <code>null</code> if it is elsewhere.
     */
    Command find(double column, double line)
    {
        final boolean within = column >= x && column < x + side && line >= y && line < y + side;
        return present && within ? command : null;
    }

    /**
     * Draw the button.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        if (present)
        {
            sign.open(commands, shapes);
            sign.start(x + side / 2, y + side / 2, side);
            sign.color(Hud.PLATE);
            sign.rectangle(-HALF, -HALF, 1, 1);
            sign.color(Sign.WHITE);
            switch (command)
            {
                case FOLD_MENU -> drawMenu();
                case FOLD_PANEL -> drawPanel();
                case FOLD_CARD -> drawCard();
                default -> drawArrow(0, folded ? -1 : 1);
            }
            hover.draw(commands, shapes, x, y, side, side);
        }
    }

    /**
     * Draw the sign of the tools: a list.
     */
    private void drawMenu()
    {
        if (folded)
        {
            for (int i = -1; i <= 1; i++)
            {
                sign.rectangle(-LENGTH / 2, i * STEP - THICKNESS / 2, LENGTH, THICKNESS);
            }
        }
        else
        {
            drawArrow(1, 0);
        }
    }

    /**
     * Draw the sign of the panel: the letter of the information desks.
     */
    private void drawPanel()
    {
        if (folded)
        {
            sign.circle(0, -STEP, DOT);
            sign.rectangle(-THICKNESS / 2, STEM, THICKNESS, 2 * STEP);
        }
        else
        {
            drawArrow(-1, 0);
        }
    }

    /**
     * Draw the sign of the card: figures as bars.
     */
    private void drawCard()
    {
        if (folded)
        {
            for (int i = 0; i < BARS.length; i++)
            {
                sign.rectangle((i - 1) * STEP - THICKNESS / 2, LENGTH / 2 - BARS[i], THICKNESS, BARS[i]);
            }
        }
        else
        {
            drawArrow(1, 0);
        }
    }

    /**
     * Draw an arrow.
     * 
     * @param sideX Where it goes across: -1, 0 or 1.
     * @param sideY Where it goes down: -1, 0 or 1.
     */
    private void drawArrow(int sideX, int sideY)
    {
        sign.width(THICKNESS);
        for (int i = -1; i <= 1; i += 2)
        {
            sign.line(TIP * sideX,
                      TIP * sideY,
                      -TIP * sideX + i * WING * sideY,
                      -TIP * sideY + i * WING * sideX);
        }
    }
}
