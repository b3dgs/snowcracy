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

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.BlastDraft;
import com.b3dgs.snowcracy.resort.CannonDraft;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.NordicDraft;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.RunDraft;
import com.b3dgs.snowcracy.season.Season;

/**
 * The price of what is being drawn and the money left after it, beside the pointer: the player looks there. It is red
 * when there is not enough money.
 */
final class PriceTag
{
    /** The color of the plate when there is not enough money. */
    private static final int REFUSED = 0xFFB4281E;
    /** The space from the pointer, in letters. */
    private static final double SPACE = 1.5;
    /** The room for the sign of the currency, in letters. */
    private static final double INDENT = 1.4;
    /** The middle of this sign, in letters. */
    private static final double SIGN = 1.4;
    /** The line of its middle, in letters. */
    private static final double MIDDLE = 1.25;

    /** The texts. */
    private final StringTable strings;
    /** The price, then what is left. */
    private final Label text;
    /** The size of the letters, in pixels. */
    private int letter = 1;
    /** The color of the plate. */
    private int ground = Hud.PLATE;
    /** Whether there is a price. */
    private boolean shown;
    /** The width of the frame, in pixels. */
    private double right;
    /** The height of the frame, in pixels. */
    private double bottom;
    /** The column of the pointer, in pixels. */
    private double pointerX;
    /** The line of the pointer, in pixels. */
    private double pointerY;

    /**
     * Create the tag.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    PriceTag(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.strings = strings;
        text = new Label(textures, fonts);
    }

    /**
     * Give the size of the frame.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    void setFrame(double width, double height)
    {
        right = width;
        bottom = height;
    }

    /**
     * Follow the pointer.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    void move(double x, double y)
    {
        pointerX = x;
        pointerY = y;
    }

    /**
     * Show the price of what is being drawn, if it has one.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(Planning planning, Season season, int size)
    {
        final Problem problem = getProblem(planning);
        shown = problem == Problem.NONE || problem == Problem.MONEY;
        if (shown)
        {
            letter = size;
            ground = problem == Problem.NONE ? Hud.PLATE : REFUSED;
            final long cost = getCost(planning, season.getBudget().getPrices());
            final long left = season.getBudget().getCash()
                              - season.getBudget().getPlanned(planning.getEditor().getResort())
                              - cost;
            final String second = problem == Problem.NONE ? strings.append(new StringBuilder(),
                                                                           "tag.left",
                                                                           CardText.group(left))
                                                                   .toString()
                                                          : strings.get(problem.getKey());
            text.show(List.of(CardText.group(cost), second), size, ground, Hud.TEXT);
        }
    }

    /**
     * Get why what is being drawn cannot be planned.
     * 
     * @param planning What the player is doing.
     * @return The problem, <code>null</code> when nothing is drawn or when it has no length yet.
     */
    private static Problem getProblem(Planning planning)
    {
        final LiftDraft lift = planning.getLift();
        final RunDraft run = planning.getRun();
        final CannonDraft cannons = planning.getCannons();
        final NordicDraft trail = planning.getTrail();
        final BlastDraft blast = planning.getBlast();
        Problem problem = null;
        if (lift != null && lift.length() >= 1)
        {
            problem = lift.problem();
        }
        else if (run != null && run.profile() != null)
        {
            problem = run.problem();
        }
        else if (cannons != null)
        {
            problem = cannons.problem();
        }
        else if (trail != null && trail.length() >= 1)
        {
            problem = trail.problem();
        }
        else if (blast != null)
        {
            problem = blast.problem();
        }
        return problem;
    }

    /**
     * Get the price of what is being drawn.
     * 
     * @param planning What the player is doing.
     * @param prices What things cost.
     * @return The price, in Flakes.
     */
    private static long getCost(Planning planning, Prices prices)
    {
        final LiftDraft lift = planning.getLift();
        final long cost;
        if (lift != null)
        {
            cost = lift.middle() == null ? prices.lifts().getCost(lift.type(), lift.length())
                                         : prices.lifts().getBentCost(lift.type(), lift.length());
        }
        else if (planning.getRun() != null)
        {
            cost = prices.getRunCost(planning.getRun().grade(), planning.getRun().profile().length());
        }
        else if (planning.getTrail() != null)
        {
            cost = prices.getTrailCost(planning.getTrail().length());
        }
        else if (planning.getBlast() != null)
        {
            cost = prices.getBlastCost(planning.getBlast().line().length());
        }
        else
        {
            cost = prices.cannons().getCost(planning.getCannons().line());
        }
        return cost;
    }

    /**
     * Tell whether there is a price.
     * 
     * @return <code>true</code> if there is one.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return text.getWidth() + INDENT * letter;
    }

    /**
     * Get the first column: at the right of the pointer, at its left near the edge.
     * 
     * @return The column, in pixels.
     */
    double getX()
    {
        final double after = pointerX + SPACE * letter;
        return Math.floor(after + getWidth() <= right ? after : Math.max(0, after - getWidth() - 2 * SPACE * letter));
    }

    /**
     * Get the first line: over the pointer, so that a finger does not hide it, under it near the top.
     * 
     * @return The line, in pixels.
     */
    double getY()
    {
        final double over = pointerY - SPACE * letter - text.getHeight();
        return Math.floor(over >= 0 ? over : Maths.clamp(pointerY + SPACE * letter, 0, bottom - text.getHeight()));
    }

    /**
     * Draw the tag, if there is a price.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (shown)
        {
            final double x = getX();
            final double y = getY();
            shapes.color(ground)
                  .fillRectangle(commands, (float) x, (float) y, (float) getWidth(), (float) text.getHeight());
            text.draw(commands, (float) Math.floor(x + INDENT * letter), (float) y);
            Flake.draw(commands, shapes, x + SIGN * letter, y + MIDDLE * letter, letter);
        }
    }

    /**
     * Release the texture.
     */
    void close()
    {
        text.close();
    }
}
