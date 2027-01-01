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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * The paper that explains the button under the pointer, once it stays there for a moment. It stands beside the button,
 * where it hides the fewest others.
 */
final class Tooltip
{
    /** How long the pointer stays on a button before it is explained, in seconds. */
    static final double DELAY = 0.5;
    /** How long after an explanation the next one comes at once, in seconds. */
    static final double KEPT = 0.3;
    /** The color of the paper. */
    private static final int PAPER = 0xFFF6F9FD;
    /** The color of why a button does nothing. */
    private static final int REFUSED = 0xFFB4281E;
    /** The widest line, in letters. */
    private static final double WIDEST = 22;
    /** The space between the button and the paper, in letters. */
    private static final double GAP = 0.5;
    /** The width of the edge of the paper, in letters. */
    private static final double EDGE = 0.12;
    /** The pixels between two places looked at to find the edges of a button. */
    private static final int STEP = 2;
    /** The places looked at under the paper, in each direction. */
    private static final int CHECKS = 5;
    /** The cost of a place where the paper hides its own button. */
    private static final int HIDDEN = CHECKS * CHECKS;
    /** The sides where the paper can stand, the preferred first: under the button, over it, before it, after it. */
    private static final int[][] SIDES =
    {
        {
            0, 1
        },
        {
            0, -1
        },
        {
            -1, 0
        },
        {
            1, 0
        }
    };

    /** The font. */
    private final Fonts fonts;
    /** What the button does. */
    private final Label text;
    /** Why it does nothing now. */
    private final Label reason;
    /** What is under the pointer, <code>null</code> for nothing. */
    private Object pointed;
    /** How long the pointer has been there, in seconds. */
    private double waited;
    /** How long the pointer has been on nothing, in seconds. */
    private double away;
    /** Whether the next explanation comes at once. */
    private boolean warm;
    /** Whether what is shown has to be read again. */
    private boolean stale;
    /** Whether the paper is there. */
    private boolean shown;
    /** Whether a reason is told. */
    private boolean grey;
    /** The size of the letters, in pixels. */
    private int letter = 1;
    /** The width of the frame, in pixels. */
    private int frameWidth;
    /** The height of the frame, in pixels. */
    private int frameHeight;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;

    /**
     * Create the paper, which explains nothing yet.
     * 
     * @param textures The textures.
     * @param fonts The fonts.
     */
    Tooltip(TextureStore textures, Fonts fonts)
    {
        super();
        this.fonts = fonts;
        text = new Label(textures, fonts);
        reason = new Label(textures, fonts);
    }

    /**
     * Set the size of the frame.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @param size The size of the letters, in pixels.
     */
    void setFrame(int width, int height, int size)
    {
        frameWidth = width;
        frameHeight = height;
        letter = size;
        stale = true;
    }

    /**
     * Read again what is shown, as the buttons changed.
     */
    void refresh()
    {
        stale = true;
    }

    /**
     * Follow the pointer.
     * 
     * @param target What is under it, <code>null</code> for nothing.
     * @param seconds The time that passed, in seconds.
     * @return <code>true</code> if {@link #show} has to tell about it now.
     */
    boolean update(Object target, double seconds)
    {
        if (target == null)
        {
            clear();
            away += seconds;
            warm = warm && away < KEPT;
            return false;
        }
        away = 0;
        if (target.equals(pointed))
        {
            waited += seconds;
        }
        else
        {
            pointed = target;
            waited = warm ? DELAY : 0;
            shown = false;
            stale = true;
        }
        final boolean due = stale && waited >= DELAY;
        if (due)
        {
            stale = false;
            warm = true;
        }
        return due;
    }

    /**
     * Explain nothing about what is under the pointer.
     */
    void hide()
    {
        shown = false;
    }

    /**
     * Explain nothing, as the pointer is away.
     */
    void clear()
    {
        pointed = null;
        shown = false;
    }

    /**
     * Explain what is under the pointer.
     * 
     * @param does What it does.
     * @param key The line of its key, <code>null</code> for none.
     * @param why Why it does nothing now, <code>null</code> if it does something.
     * @param pointerX The column of the pointer, in pixels.
     * @param pointerY The line of the pointer, in pixels.
     * @param finder Finds the buttons.
     */
    void show(String does, String key, String why, double pointerX, double pointerY, Finder finder)
    {
        final double widest = WIDEST * letter;
        final List<String> lines = new ArrayList<>(EventText.cut(fonts, does, letter, widest));
        if (key != null)
        {
            lines.add(key);
        }
        text.show(lines, letter, PAPER, Hud.PLATE);
        grey = why != null;
        if (grey)
        {
            reason.show(EventText.cut(fonts, why, letter, widest), letter, PAPER, REFUSED);
        }
        place(measure(pointerX, pointerY, finder), finder);
        shown = true;
    }

    /**
     * Tell whether something is explained.
     * 
     * @return <code>true</code> if the paper is there.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Get the place of the paper.
     * 
     * @return The place, in pixels.
     */
    Spot getSpot()
    {
        return new Spot(x, y, getWidth(), getHeight());
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    private double getWidth()
    {
        return grey ? Math.max(text.getWidth(), reason.getWidth()) : text.getWidth();
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    private double getHeight()
    {
        return (double) text.getHeight() + (grey ? reason.getHeight() : 0);
    }

    /**
     * Find the edges of the button under the pointer, as far as the paper is wide.
     * 
     * @param column The column of the pointer, in pixels.
     * @param line The line of the pointer, in pixels.
     * @param finder Finds the buttons.
     * @return Its place, in pixels.
     */
    private Spot measure(double column, double line, Finder finder)
    {
        final double left = column - reach(column, line, -1, 0, finder);
        final double right = column + reach(column, line, 1, 0, finder);
        final double top = line - reach(column, line, 0, -1, finder);
        final double bottom = line + reach(column, line, 0, 1, finder);
        return new Spot(left, top, right - left, bottom - top);
    }

    /**
     * Get how far the button under the pointer goes on a side.
     * 
     * @param column The column of the pointer, in pixels.
     * @param line The line of the pointer, in pixels.
     * @param sideX The side: -1 for the left, 1 for the right, 0 for none.
     * @param sideY The side: -1 for the top, 1 for the bottom, 0 for none.
     * @param finder Finds the buttons.
     * @return The distance, in pixels.
     */
    private double reach(double column, double line, int sideX, int sideY, Finder finder)
    {
        double distance = 0;
        while (distance < WIDEST * letter
               && pointed != null
               && pointed.equals(finder.find(column + sideX * distance, line + sideY * distance)))
        {
            distance += STEP;
        }
        return distance;
    }

    /**
     * Choose the side of the button where the paper hides the least.
     * 
     * @param spot The place of the button.
     * @param finder Finds the buttons.
     */
    private void place(Spot spot, Finder finder)
    {
        int best = Integer.MAX_VALUE;
        int chosen = 0;
        for (int i = 0; i < SIDES.length; i++)
        {
            move(spot, SIDES[i]);
            final int cost = getCost(spot, finder);
            if (cost < best)
            {
                best = cost;
                chosen = i;
            }
        }
        move(spot, SIDES[chosen]);
    }

    /**
     * Put the paper on a side of the button, within the frame.
     * 
     * @param spot The place of the button.
     * @param side The side.
     */
    private void move(Spot spot, int... side)
    {
        final double gap = GAP * letter;
        final double edge = getEdge();
        final double width = getWidth();
        final double height = getHeight();
        final double column = spot.getMiddleX() + side[0] * (spot.width() / 2 + gap + width / 2) - width / 2;
        final double line = spot.getMiddleY() + side[1] * (spot.height() / 2 + gap + height / 2) - height / 2;
        x = Math.floor(Maths.clamp(column, edge, Math.max(edge, frameWidth - width - edge)));
        y = Math.floor(Maths.clamp(line, edge, Math.max(edge, frameHeight - height - edge)));
    }

    /**
     * Count what the paper hides.
     * 
     * @param spot The place of the button.
     * @param finder Finds the buttons.
     * @return The places with a button or a panel, and many more if it is the button explained.
     */
    private int getCost(Spot spot, Finder finder)
    {
        final double width = getWidth();
        final double height = getHeight();
        final boolean across = x < spot.x() + spot.width() && x + width > spot.x();
        int cost = across && y < spot.y() + spot.height() && y + height > spot.y() ? HIDDEN : 0;
        for (int i = 0; i < CHECKS * CHECKS; i++)
        {
            final int row = i / CHECKS;
            final double column = x + width * (i % CHECKS) / (CHECKS - 1);
            final double line = y + height * row / (CHECKS - 1);
            cost += finder.contains(column, line) ? 1 : 0;
        }
        return cost;
    }

    /**
     * Get the width of the edge.
     * 
     * @return The width, in pixels.
     */
    private double getEdge()
    {
        return Math.ceil(EDGE * letter);
    }

    /**
     * Draw the paper.
     * 
     * @param commands The commands of the frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (shown)
        {
            final double edge = getEdge();
            fill(commands, shapes, Hud.PLATE, edge);
            fill(commands, shapes, PAPER, 0);
            text.draw(commands, (float) x, (float) y);
            if (grey)
            {
                reason.draw(commands, (float) x, (float) (y + text.getHeight()));
            }
        }
    }

    /**
     * Fill the place of the paper.
     * 
     * @param commands The commands of the frame.
     * @param shapes Draws the shapes.
     * @param color The color.
     * @param edge What it takes around, in pixels.
     */
    private void fill(CommandBuffer commands, Shapes shapes, int color, double edge)
    {
        shapes.color(color)
              .fillRectangle(commands,
                             (float) (x - edge),
                             (float) (y - edge),
                             (float) (getWidth() + 2 * edge),
                             (float) (getHeight() + 2 * edge));
    }

    /**
     * Release the textures.
     */
    void close()
    {
        text.close();
        reason.close();
    }

    /**
     * Finds the buttons and the panels of a screen.
     */
    @FunctionalInterface
    interface Finder
    {
        /**
         * Find the button at a point.
         * 
         * @param x The column, in pixels.
         * @param y The line, in pixels.
         * @return What it is, <code>null</code> for none.
         */
        Object find(double x, double y);

        /**
         * Tell whether a point is on a button or on a panel, which the paper leaves seen if it can.
         * 
         * @param x The column, in pixels.
         * @param y The line, in pixels.
         * @return <code>true</code> if it is.
         */
        default boolean contains(double x, double y)
        {
            return find(x, y) != null;
        }
    }
}
