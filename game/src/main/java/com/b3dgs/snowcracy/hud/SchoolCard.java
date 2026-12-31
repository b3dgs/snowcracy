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
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.school.Age;
import com.b3dgs.snowcracy.school.BadgeBook;
import com.b3dgs.snowcracy.school.Course;
import com.b3dgs.snowcracy.season.Season;

/**
 * The board of the ski school, where the badges are pinned: those of the children, then those of the adults, on skis
 * and on a snowboard. A badge nobody earned this winter is pale. It has one size.
 */
final class SchoolCard
{
    /** The board. */
    private static final int BOARD = 0xFFFBF4E2;
    /** Its edge. */
    private static final int EDGE_COLOR = 0xFFB08A54;
    /** The color of the texts. */
    private static final int INK = 0xFF23304A;
    /** The color of the figures and of the sentence. */
    private static final int NOTE = 0xFF6A5A36;
    /** The ages. */
    private static final Age[] AGES = Age.values();
    /** The courses. */
    private static final Course[] COURSES = Course.values();
    /** On skis, or on a snowboard. */
    private static final int GEARS = 2;
    /** The widest count of badges. */
    private static final int MOST = 8888;
    /** The side of a badge, in letters. */
    private static final double PIN = 4;
    /** The least space between two courses, in letters. */
    private static final double SPACE = 1;
    /** The line under the name of an age, in letters from its top. */
    private static final double HEAD_LINE = 0.9;
    /** The top of its badges, in letters. */
    private static final double PIN_TOP = 1.3;
    /** The line under the name of a badge, in letters from the line under it. */
    private static final double NAME_LINE = 1.2;
    /** The line under the counts, in letters from the line under the badge. */
    private static final double COUNT_LINE = 2.6;
    /** The height of an age, in letters. */
    private static final double BLOCK = 8.4;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.18;
    /** The opacity of a badge nobody earned. */
    private static final double PALE = 0.3;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final SchoolText text;
    /** The badges. */
    private final BadgePictures badges;
    /** The title. */
    private final Label title;
    /** The names of the ages. */
    private final Label[] heads = new Label[AGES.length];
    /** The names of the badges, age by age. */
    private final Label[] names = new Label[AGES.length * COURSES.length];
    /** The counts of the badges, on skis then on a snowboard. */
    private final Label[] counts = new Label[names.length * GEARS];
    /** Whether somebody earned each one. */
    private final boolean[] earned = new boolean[counts.length];
    /** The names of the figures. */
    private final Label words;
    /** The figures. */
    private final Label figures;
    /** What would help. */
    private final Label advice;
    /** Whether it is asked. */
    private boolean asked;
    /** Whether it is shown. */
    private boolean shown;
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
     * Create the board.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    SchoolCard(Resources resources, TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        text = new SchoolText(strings);
        badges = new BadgePictures(resources, textures);
        title = new Label(textures, fonts);
        words = new Label(textures, fonts);
        figures = new Label(textures, fonts);
        advice = new Label(textures, fonts);
        fill(heads, textures);
        fill(names, textures);
        fill(counts, textures);
    }

    /**
     * Create labels.
     * 
     * @param labels Where to put them.
     * @param textures The textures of the renderer.
     */
    private void fill(Label[] labels, TextureStore textures)
    {
        for (int i = 0; i < labels.length; i++)
        {
            labels[i] = new Label(textures, fonts);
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
     * Show the badges and the pupils.
     * 
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, int size)
    {
        final BadgeBook book = season.getVisitors().getBadges();
        shown = true;
        title.show(List.of(text.getTitle()), size, BOARD, INK);
        for (int i = 0; i < AGES.length; i++)
        {
            heads[i].show(List.of(text.get(AGES[i].getKey())), size, BOARD, NOTE);
        }
        for (int i = 0; i < names.length; i++)
        {
            final Course course = COURSES[i % COURSES.length];
            final Age age = AGES[i / COURSES.length];
            names[i].show(List.of(text.get(course.getKey(age))), size, BOARD, INK);
            for (int gear = 0; gear < GEARS; gear++)
            {
                final int count = book.get(course, age, gear > 0);
                earned[i * GEARS + gear] = count > 0;
                counts[i * GEARS + gear].show(List.of(CardText.group(count)), size, BOARD, NOTE);
            }
        }
        words.show(text.getNames(), size, BOARD, INK);
        figures.showFigures(text.getFigures(season), size, BOARD, INK);
        advice.show(List.of(text.getNote(season)), size, BOARD, NOTE);
        badges.setSize((int) Math.round(PIN * size));
        height = title.getHeight() + AGES.length * getBlock(size) + words.getHeight() + advice.getHeight();
        if (size != letter)
        {
            letter = size;
            width = measure();
        }
    }

    /**
     * Get the height of an age.
     * 
     * @param size The size of the letters, in pixels.
     * @return The height, in pixels.
     */
    private static double getBlock(int size)
    {
        return Math.floor(BLOCK * size);
    }

    /**
     * Get the width for the longest texts and the largest figures.
     * 
     * @return The width, in pixels.
     */
    private double measure()
    {
        final double count = Caption.getWidth(fonts, List.of(CardText.group(MOST)), letter);
        double cell = GEARS * Math.max(PIN * letter, count - letter);
        for (final Label name : names)
        {
            cell = Math.max(cell, name.getTextWidth());
        }
        final double board = COURSES.length * (cell + SPACE * letter) + SPACE * letter;
        final double lines = (double) words.getWidth() + Caption.getWidth(fonts, text.getWidestFigures(), letter);
        final double sentence = Caption.getWidth(fonts, text.getSentences(), letter);
        return Math.ceil(Math.max(board, Math.max(lines, sentence)));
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
     * Draw the board.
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
            shapes.color(BOARD).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
            title.draw(commands, (float) x, (float) y);
            double top = y + title.getHeight();
            for (int age = 0; age < AGES.length; age++)
            {
                heads[age].drawLine(commands, x + letter, top + HEAD_LINE * letter);
                for (int course = 0; course < COURSES.length; course++)
                {
                    drawCourse(commands, age, course, top);
                }
                top += getBlock(letter);
            }
            words.draw(commands, (float) x, (float) top);
            figures.draw(commands, (float) (x + width - figures.getWidth()), (float) top);
            advice.draw(commands, (float) x, (float) (top + words.getHeight()));
        }
    }

    /**
     * Draw the two badges of a course, with their name and how many earned them.
     * 
     * @param commands The frame.
     * @param age The age.
     * @param course The course.
     * @param top The first line of the age, in pixels.
     */
    private void drawCourse(CommandBuffer commands, int age, int course, double top)
    {
        final int index = age * COURSES.length + course;
        final double cell = (width - SPACE * letter) / COURSES.length;
        final double middle = x + SPACE * letter / 2 + (course + 1.0 / 2) * cell;
        final double under = Math.floor(top + (PIN_TOP + PIN) * letter);
        names[index].drawLine(commands, middle - names[index].getTextWidth() / 2.0, under + NAME_LINE * letter);
        for (int gear = 0; gear < GEARS; gear++)
        {
            final double center = middle + (gear - 1.0 / 2) * PIN * letter;
            final int place = index * GEARS + gear;
            badges.draw(commands,
                        COURSES[course],
                        AGES[age],
                        gear > 0,
                        Math.floor(center),
                        under,
                        earned[place] ? 1 : PALE);
            counts[place].drawLine(commands,
                                   center - counts[place].getTextWidth() / 2.0,
                                   under + COUNT_LINE * letter);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (final Label[] labels : List.of(heads, names, counts))
        {
            for (final Label label : labels)
            {
                label.close();
            }
        }
        badges.close();
        title.close();
        words.close();
        figures.close();
        advice.close();
    }
}
