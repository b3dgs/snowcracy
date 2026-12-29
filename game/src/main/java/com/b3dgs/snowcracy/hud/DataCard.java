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
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.economy.CannonCosts;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * The card of the lift or of the snow cannons being drawn or selected: the picture of their type, their measures and
 * their cost. Its size is the same for all of them, whatever their figures are. It takes no click and goes to the other
 * side of the map when the pointer comes, so that it is never in the way.
 */
final class DataCard
{
    /** The color of the text. */
    private static final int WHITE = 0xFFFFFFFF;
    /** The color of the names of the figures. */
    private static final int NAMES_COLOR = 0xFFB9C8E6;
    /** The color of the currency. */
    private static final int GOLD = 0xFFF5BF2A;
    /** The width of the picture, in letters. */
    private static final int PICTURE_WIDTH = 19;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The middle of the last line of a text above its end, in letters. */
    private static final double LAST = 1.3;
    /** The radius of the sign of the currency, in letters. */
    private static final double FLAKE = 0.6;
    /** The place of the sign before the figure, in letters. */
    private static final double SIGN = 0.25;
    /** The width of the lines of the sign, in letters. */
    private static final double STROKE = 0.1;
    /** The branches of the sign. */
    private static final int BRANCHES = 6;
    /** The place of the twigs on a branch, and their length, in shares of it. */
    private static final double TWIG = 0.55;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts it can have. */
    private final List<CardText> texts;
    /** The pictures. */
    private final CardPictures pictures;
    /** The name of the type. */
    private final Label title;
    /** The names of the figures. */
    private final Label names;
    /** The values of the figures. */
    private final Label values;
    /** The text shown, <code>null</code> for none. */
    private CardText text;
    /** The column at the left of the map, in pixels. */
    private double left;
    /** The line of the card at the left, in pixels. */
    private double leftTop;
    /** The column after the card at the right, in pixels. */
    private double right;
    /** The line of the card at the right, in pixels. */
    private double rightTop;
    /** Whether the card is at the left. */
    private boolean onLeft;
    /** The width, in pixels. */
    private int width;
    /** The height, in pixels. */
    private double height;
    /** Whether there is room for the picture. */
    private boolean pictured;
    /** The size of the letters, in pixels. */
    private int letter;

    /**
     * Create the card.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    DataCard(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        texts = List.of(new LiftText(strings, LiftCosts.load(resources)),
                        new CannonText(strings,
                                       CannonCosts.load(resources),
                                       SeasonRules.load(resources).snowmaking()));
        pictures = new CardPictures(resources, textures);
        title = new Label(textures, fonts);
        names = new Label(textures, fonts);
        values = new Label(textures, fonts);
    }

    /**
     * Show the lift or the snow cannons the player draws or has selected, if there are.
     * 
     * @param planning What the player is doing.
     * @param size The size of the letters, in pixels.
     */
    void show(Planning planning, int size)
    {
        text = null;
        for (final CardText other : texts)
        {
            other.read(planning);
            if (other.getPicture() != null)
            {
                text = other;
            }
        }
        if (text != null)
        {
            measure(size);
            title.show(List.of(text.getTitle()), size, Hud.PLATE, WHITE);
            names.show(text.getNames(), size, Hud.PLATE, NAMES_COLOR);
            values.show(text.getValues(), size, Hud.PLATE, WHITE);
            pictures.show(text.getPicture(), width);
            height = (double) title.getHeight() + names.getHeight();
        }
        else
        {
            onLeft = false;
        }
    }

    /**
     * Take the width that has room for all the texts, once for each size of the letters.
     * 
     * @param size The size of the letters, in pixels.
     */
    private void measure(int size)
    {
        if (size != letter)
        {
            letter = size;
            width = PICTURE_WIDTH * size;
            for (final CardText other : texts)
            {
                width = Math.max(width, other.measure(fonts, size));
            }
        }
    }

    /**
     * Give the two places of the card.
     * 
     * @param leftX The first column at the left, in pixels.
     * @param leftY The first line at the left, in pixels.
     * @param rightX The column after the card at the right, in pixels.
     * @param rightY The first line at the right, in pixels.
     */
    void setPlace(double leftX, double leftY, double rightX, double rightY)
    {
        left = leftX;
        leftTop = leftY;
        right = rightX;
        rightTop = rightY;
    }

    /**
     * Fit the card in a frame, once it has its places: on a small one it goes up beside the tools, and without
     * its picture when there is not room enough under the buttons of the choices.
     * 
     * @param bottom The line under the frame, in pixels.
     * @param tools The first column of the tools, in pixels.
     */
    void fit(double bottom, double tools)
    {
        final double whole = pictures.getHeight() + height;
        pictured = Math.min(leftTop, rightTop) + whole <= bottom;
        if (pictured)
        {
            height = whole;
        }
        if (rightTop + height > bottom)
        {
            right = tools;
            rightTop = Math.max(0, bottom - height);
        }
        leftTop = Maths.clamp(leftTop, 0, Math.max(0, bottom - height));
    }

    /**
     * Go to the other side when the pointer comes.
     * 
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     */
    void avoid(double x, double y)
    {
        final double column = x - getX() + letter;
        final double line = y - getY() + letter;
        final boolean within = column >= 0 && column < width + 2 * letter && line >= 0 && line < height + 2 * letter;
        if (within && isShown())
        {
            onLeft = !onLeft;
        }
    }

    /**
     * Tell whether there is something to show.
     * 
     * @return <code>true</code> if there is one.
     */
    boolean isShown()
    {
        return text != null;
    }

    /**
     * Get the first column.
     * 
     * @return The column, in pixels.
     */
    double getX()
    {
        return onLeft ? left : right - width;
    }

    /**
     * Get the first line.
     * 
     * @return The line, in pixels.
     */
    double getY()
    {
        return onLeft ? leftTop : rightTop;
    }

    /**
     * Get the height, once the card fits in the frame.
     * 
     * @return The height, in pixels.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Draw the card, if there is something to show.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (isShown())
        {
            final double x = Math.floor(getX());
            final double y = Math.floor(getY());
            final double edge = Math.ceil(EDGE * letter);
            shapes.color(WHITE)
                  .fillRectangle(commands,
                                 (float) (x - edge),
                                 (float) (y - edge),
                                 (float) (width + 2 * edge),
                                 (float) (height + 2 * edge));
            shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
            if (pictured)
            {
                pictures.draw(commands, (float) x, (float) y);
            }
            final double under = pictured ? y + pictures.getHeight() : y;
            title.draw(commands, (float) x, (float) under);
            final double figures = under + title.getHeight();
            names.draw(commands, (float) x, (float) figures);
            final double column = x + width - text.getValuesWidth() - letter;
            values.draw(commands, (float) column, (float) figures);
            if (text.isPriced())
            {
                drawFlake(commands, shapes, column + SIGN * letter, y + height - LAST * letter);
            }
        }
    }

    /**
     * Draw the sign of the currency, a snowflake.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     */
    private void drawFlake(CommandBuffer commands, Shapes shapes, double x, double y)
    {
        final double size = FLAKE * letter;
        shapes.color(GOLD).width((float) Math.max(1, STROKE * letter));
        for (int i = 0; i < BRANCHES; i++)
        {
            final double angle = 2 * Math.PI * i / BRANCHES + Math.PI / 2;
            drawTwig(commands, shapes, x, y, angle, size);
            final double column = x + Math.cos(angle) * size * TWIG;
            final double line = y + Math.sin(angle) * size * TWIG;
            drawTwig(commands, shapes, column, line, angle - Math.PI / BRANCHES, size * TWIG);
            drawTwig(commands, shapes, column, line, angle + Math.PI / BRANCHES, size * TWIG);
        }
    }

    /**
     * Draw a line in a direction.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The column of its start, in pixels.
     * @param y The line of its start, in pixels.
     * @param angle The direction, in radians.
     * @param length The length, in pixels.
     */
    private static void drawTwig(CommandBuffer commands, Shapes shapes, double x, double y, double angle, double length)
    {
        shapes.line(commands,
                    (float) x,
                    (float) y,
                    (float) (x + Math.cos(angle) * length),
                    (float) (y + Math.sin(angle) * length));
    }

    /**
     * Release the textures.
     */
    void close()
    {
        pictures.close();
        title.close();
        names.close();
        values.close();
    }
}
