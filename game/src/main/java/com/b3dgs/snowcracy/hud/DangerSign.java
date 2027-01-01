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
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * The danger of avalanches beside the forecast: a mountain in the color of the European scale with the number of the
 * level in it, then the name of the level.
 */
final class DangerSign
{
    /** The key of what it is. */
    private static final String NAME = "danger";
    /** The size of the sign, in letters. */
    private static final double SIZE = 2.5;
    /** The middle of the sign, in letters from the top. */
    private static final double MIDDLE = 1.35;
    /** The size of the number, in letters. */
    private static final double NUMBER = 1.4;
    /** The line of the number, in letters from the top. */
    private static final double NUMBER_LINE = 2.2;
    /** The line of what it is, in letters from the top. */
    private static final double NAME_LINE = 3.7;
    /** The line of the name of the level, in letters from the top. */
    private static final double LEVEL_LINE = 5.1;
    /** The space on both sides, in letters. */
    private static final double SPACE = 0.6;
    /** The color of what it is. */
    private static final int FAINT = 0xFFB9C8E6;
    /** The black of the highest level. */
    private static final int BLACK = 0xFF000000;
    /** The red of the two highest levels. */
    private static final int RED = 0xFFE51C20;
    /** The colors of the levels on the European scale: the highest one is black with red checks. */
    private static final int[] COLORS =
    {
        0xFFCBD859, 0xFFF1E60D, 0xFFF49717, RED, BLACK
    };
    /** The mountain and its white edge. */
    private static final double[] EDGE =
    {
        0, -0.58, 0.88, 0.52, -0.88, 0.52
    };
    /** The mountain. */
    private static final double[] MOUNTAIN =
    {
        0, -0.5, 0.8, 0.5, -0.8, 0.5
    };
    /** The red checks at the left and at the right of the number. */
    private static final double[][] CHECKS =
    {
        {
            0, -0.5, 0.2, -0.25, 0, -0.25
        },
        {
            -0.2, -0.25, -0.2, 0, -0.4, 0
        },
        {
            0.2, 0, 0.4, 0, 0.6, 0.25, 0.2, 0.25
        },
        {
            -0.6, 0.25, -0.2, 0.25, -0.2, 0.5, -0.8, 0.5
        }
    };

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final StringTable strings;
    /** The number of the level. */
    private final Label figure;
    /** What it is. */
    private final Label title;
    /** The name of the level. */
    private final Label level;
    /** Draws the shapes of the sign. */
    private final Sign sign = new Sign();
    /** The points of a shape of three corners, in pixels, set at each drawing. */
    private final float[] three = new float[MOUNTAIN.length];
    /** The points of a shape of four corners, in pixels, set at each drawing. */
    private final float[] four = new float[CHECKS[CHECKS.length - 1].length];
    /** The level shown. */
    private DangerLevel shown = DangerLevel.LOW;
    /** The size of the letters, in pixels. */
    private int letter = 1;
    /** The width, in pixels. */
    private double width;

    /**
     * Create the sign.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    DangerSign(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        this.strings = strings;
        figure = new Label(textures, fonts);
        title = new Label(textures, fonts);
        level = new Label(textures, fonts);
    }

    /**
     * Take the room for the longest name, so that nothing moves when the level changes.
     * 
     * @param size The size of the letters, in pixels.
     * @return The width, in pixels.
     */
    double measure(int size)
    {
        letter = size;
        double widest = getWidth(strings.get(NAME));
        for (final DangerLevel each : DangerLevel.values())
        {
            widest = Math.max(widest, getWidth(strings.get(each.getKey())));
        }
        width = Math.ceil(widest + 2 * SPACE * size);
        return width;
    }

    /**
     * Measure a text.
     * 
     * @param text The text.
     * @return Its width without the space around it, in pixels.
     */
    private double getWidth(String text)
    {
        return (double) CardText.getWidth(fonts, List.of(text), letter) - 2 * letter;
    }

    /**
     * Show a level, after {@link #measure(int)}.
     * 
     * @param danger The level.
     */
    void show(DangerLevel danger)
    {
        shown = danger;
        final int ink = danger.isAtLeast(DangerLevel.HIGH) ? Sign.WHITE : BLACK;
        figure.show(List.of(Integer.toString(danger.getNumber())),
                    (int) Math.round(NUMBER * letter),
                    COLORS[danger.ordinal()],
                    ink);
        title.show(List.of(strings.get(NAME)), letter, Hud.PLATE, FAINT);
        level.show(List.of(strings.get(danger.getKey())), letter, Hud.PLATE, Hud.TEXT);
    }

    /**
     * Draw the sign and its texts.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     */
    void draw(CommandBuffer commands, Shapes shapes, double x, double y)
    {
        final double middle = x + width / 2;
        sign.open(commands, shapes);
        sign.start(middle, y + MIDDLE * letter, SIZE * letter);
        sign.color(Sign.WHITE);
        sign.polygon(EDGE, 0, three);
        sign.color(COLORS[shown.ordinal()]);
        sign.polygon(MOUNTAIN, 0, three);
        if (shown == DangerLevel.VERY_HIGH)
        {
            sign.color(RED);
            for (final double[] check : CHECKS)
            {
                sign.polygon(check, 0, check.length == three.length ? three : four);
            }
        }
        drawMiddle(commands, figure, middle, y + NUMBER_LINE * letter);
        drawMiddle(commands, title, middle, y + NAME_LINE * letter);
        drawMiddle(commands, level, middle, y + LEVEL_LINE * letter);
    }

    /**
     * Draw a text in the middle.
     * 
     * @param commands The frame.
     * @param text The text.
     * @param middle The column of its middle, in pixels.
     * @param base The line under its letters, in pixels.
     */
    private static void drawMiddle(CommandBuffer commands, Label text, double middle, double base)
    {
        text.drawLine(commands, middle - text.getTextWidth() / 2.0, base);
    }

    /**
     * Release the textures.
     */
    void close()
    {
        figure.close();
        title.close();
        level.close();
    }
}
