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
import com.b3dgs.snowcracy.goals.Goal;
import com.b3dgs.snowcracy.goals.Goals;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;

/**
 * The booklet of stamps, as those of the mountain huts: a stamp for each goal, pale until it is reached, and what the
 * next one needs. The ink changes with the levels, which are counted beside it. A bankrupt resort has a last stamp over
 * the page.
 */
final class StampCard
{
    /** The paper. */
    private static final int PAPER = 0xFFFBF4E2;
    /** The edge of the paper. */
    private static final int EDGE_COLOR = 0xFFC9B98F;
    /** The color of the texts. */
    private static final int INK = 0xFF23304A;
    /** The color of the sentence. */
    private static final int NOTE = 0xFF6A5A36;
    /** The color of a stamp that is not reached, and of a level to reach. */
    private static final int PALE = 0xFFDCD2BA;
    /** The color of what is new, and of the sentence of a bankrupt resort. */
    private static final int RED = 0xFFA3242B;
    /** The color of the last stamp: what is achieved can still be read under it. */
    private static final int CLOSING = 0x80A3242B;
    /** The ink of each level, the last one for those after it. */
    private static final int[] INKS =
    {
        PALE, 0xFF2B50A8, 0xFF9C2A35, 0xFFA87A22
    };
    /** The texts. */
    private static final Goal[] GOALS = Goal.values();
    /** The stamps in a row of the picture. */
    private static final int COLUMNS = 4;
    /** The rows of the picture. */
    private static final int ROWS = 3;
    /** The stamps in a row of the booklet. */
    private static final int WIDE = 2;
    /** The marks of the levels that are always there. */
    private static final int MARKS = 3;
    /** The most marks. */
    private static final int MOST_MARKS = 9;
    /** The side of a stamp, in letters. */
    private static final double STAMP = 4;
    /** The height of a row, in letters. */
    private static final double ROW = 4.5;
    /** The space at the left of a stamp, in letters. */
    private static final double MARGIN = 0.7;
    /** The line of the marks of the levels in a row, in letters. */
    private static final double MARK_LINE = 3.75;
    /** The size of a mark, in letters. */
    private static final double MARK = 0.32;
    /** The space between two marks, in letters. */
    private static final double MARK_STEP = 1.05;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The width of the last stamp, in shares of the width of the booklet. */
    private static final double CLOSED = 0.72;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final StampText text;
    /** The stamps. */
    private final StampPictures stamps;
    /** The last stamp. */
    private final StampPictures ending;
    /** The title. */
    private final Label title;
    /** The name and the figures of each goal. */
    private final Label[] texts = new Label[GOALS.length];
    /** The sentence. */
    private final Label sentence;
    /** The level of each goal. */
    private final int[] levels = new int[GOALS.length];
    /** Whether it is asked. */
    private boolean asked;
    /** Whether it is shown. */
    private boolean shown;
    /** Whether the resort is bankrupt. */
    private boolean lost;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The height, in pixels. */
    private double height;
    /** The size of the letters, in pixels. */
    private int letter;

    /**
     * Create the booklet.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    StampCard(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        text = new StampText(strings);
        stamps = new StampPictures(resources, textures, "stamps", COLUMNS, ROWS);
        ending = new StampPictures(resources, textures, "closed", 1, 1);
        title = new Label(textures, fonts);
        sentence = new Label(textures, fonts);
        for (int i = 0; i < texts.length; i++)
        {
            texts[i] = new Label(textures, fonts);
        }
    }

    /**
     * Ask for it, or no longer.
     * 
     * @param wished Whether it is asked.
     */
    void ask(boolean wished)
    {
        asked = wished;
    }

    /**
     * Tell whether it is asked: it can still be hidden by another card.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isAsked()
    {
        return asked;
    }

    /**
     * Tell whether it is shown.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isShown()
    {
        return shown;
    }

    /**
     * Hide it.
     */
    void hide()
    {
        shown = false;
    }

    /**
     * Show what is achieved.
     * 
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, int size)
    {
        final Goals achieved = season.getGoals();
        final Goal fresh = achieved.getNew(season.getDate().number());
        shown = true;
        lost = season.getBudget().isLost();
        if (size != letter)
        {
            letter = size;
            final double column = (MARGIN + STAMP) * size + Caption.getWidth(fonts, text.getWidest(), size);
            final double line = Caption.getWidth(fonts, List.of(text.getNote(true), text.getNote(false)), size);
            width = Math.ceil(Math.max(WIDE * column, line));
        }
        title.show(List.of(text.getTitle(achieved)), size, PAPER, INK);
        sentence.show(List.of(text.getNote(lost)), size, PAPER, lost ? RED : NOTE);
        for (int i = 0; i < GOALS.length; i++)
        {
            levels[i] = achieved.getLevel(GOALS[i]);
            texts[i].show(text.getLines(achieved, GOALS[i]), size, PAPER, GOALS[i] == fresh ? RED : INK);
            stamps.show(i, INKS[Math.min(levels[i], INKS.length - 1)], (int) Math.round(STAMP * size));
        }
        if (lost)
        {
            ending.show(0, CLOSING, (int) Math.round(CLOSED * width));
        }
        height = title.getHeight() + getRows() * getRow() + sentence.getHeight();
    }

    /**
     * Get the rows of the booklet.
     * 
     * @return Their number.
     */
    private static int getRows()
    {
        return (GOALS.length + WIDE - 1) / WIDE;
    }

    /**
     * Get the height of a row.
     * 
     * @return The height, in pixels.
     */
    private double getRow()
    {
        return Math.floor(ROW * letter);
    }

    /**
     * Set the place, once it is shown: under the tools if there is room, else beside them.
     * 
     * @param right The right under the tools, in pixels.
     * @param top The top under the tools, in pixels.
     * @param tools The right beside the tools, in pixels.
     * @param bottom The bottom of the frame, in pixels.
     */
    void setPlace(double right, double top, double tools, double bottom)
    {
        final boolean under = top + height <= bottom;
        x = Math.floor((under ? right : tools) - width);
        y = Math.floor(under ? top : Maths.clamp(bottom - height, 0, letter));
    }

    /**
     * Get the left.
     * 
     * @return The column, in pixels.
     */
    double getLeft()
    {
        return x;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Tell whether a point is on it.
     * 
     * @param pointer The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double pointer, double line)
    {
        final boolean across = pointer >= x && pointer < x + width;
        final boolean down = line >= y && line < y + height;
        return shown && across && down;
    }

    /**
     * Draw the booklet.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        if (shown)
        {
            final double edge = Math.ceil(EDGE * letter);
            shapes.color(EDGE_COLOR)
                  .fillRectangle(commands,
                                 (float) (x - edge),
                                 (float) (y - edge),
                                 (float) (width + 2 * edge),
                                 (float) (height + 2 * edge));
            shapes.color(PAPER).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
            title.draw(commands, (float) x, (float) y);
            // The plate of a text goes under the marks of the row above.
            for (int i = 0; i < GOALS.length; i++)
            {
                texts[i].draw(commands, (float) getWords(i), (float) Math.floor(getTop(i) - MARGIN * letter));
            }
            for (int i = 0; i < GOALS.length; i++)
            {
                stamps.draw(commands, i, Math.floor(getWords(i) - STAMP * letter), getTop(i));
                drawMarks(commands, shapes, i);
            }
            sentence.draw(commands, (float) x, (float) (y + title.getHeight() + getRows() * getRow()));
            if (lost)
            {
                ending.draw(commands,
                            0,
                            Math.floor(x + (1 - CLOSED) / 2 * width),
                            Math.floor(y + (height - ending.getHeight()) / 2));
            }
        }
    }

    /**
     * Get the first column of the texts of a goal.
     * 
     * @param index The goal.
     * @return The column, in pixels.
     */
    private double getWords(int index)
    {
        return Math.floor(x + Math.floor(index % WIDE * width / WIDE) + (MARGIN + STAMP) * letter);
    }

    /**
     * Get the first line of a goal.
     * 
     * @param index The goal.
     * @return The line, in pixels.
     */
    private double getTop(int index)
    {
        final int row = index / WIDE;
        return y + title.getHeight() + row * getRow();
    }

    /**
     * Draw the marks of the levels of a goal.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param index The goal.
     */
    private void drawMarks(CommandBuffer commands, Shapes shapes, int index)
    {
        final double words = getWords(index);
        final double line = getTop(index) + MARK_LINE * letter;
        final int marks = Maths.clamp(levels[index], MARKS, MOST_MARKS);
        for (int i = 0; i < marks; i++)
        {
            shapes.color(i < levels[index] ? INKS[Math.min(i + 1, INKS.length - 1)] : PALE)
                  .fillCircle(commands,
                              (float) (words + letter * (1 + MARK + i * MARK_STEP)),
                              (float) line,
                              (float) (MARK * letter));
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (final Label goal : texts)
        {
            goal.close();
        }
        stamps.close();
        ending.close();
        title.close();
        sentence.close();
    }
}
