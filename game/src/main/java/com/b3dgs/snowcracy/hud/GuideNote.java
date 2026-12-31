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
import com.b3dgs.snowcracy.guide.Advice;
import com.b3dgs.snowcracy.guide.GuideMarks;
import com.b3dgs.snowcracy.guide.Pencil;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;

/**
 * The note of the guide: a small paper beside what to press next, linked to it by a line of pencil. It finds a place
 * where it hides no button and not the way drawn on the map. While something is drawn on the map, the clicks go through
 * it, and it lets the map be seen under the pointer.
 */
public final class GuideNote
{
    /** The color of the paper. */
    private static final int PAPER = 0xFFFFFDF5;
    /** The widest text, in letters. */
    private static final double WIDEST = 19;
    /** The side of the button that closes it, in letters. */
    private static final double CLOSE = 2.2;
    /** Half the size of the cross of this button, in letters. */
    private static final double CROSS = 0.42;
    /** The width of the pencil, in letters. */
    private static final double LINE = 0.16;
    /** The distance from what it is about, in letters. */
    private static final double GAP = 2;
    /** The distance between two places tried, in letters. */
    private static final double FARTHER = 4;
    /** The number of distances tried. */
    private static final int DISTANCES = 5;
    /** The directions tried, the best ones first: left, right, over, under, then the corners. */
    private static final int[][] SIDES =
    {
        {
            -1, 0
        },
        {
            1, 0
        },
        {
            0, -1
        },
        {
            0, 1
        },
        {
            -1, -1
        },
        {
            1, -1
        },
        {
            -1, 1
        },
        {
            1, 1
        }
    };
    /** The columns and the lines checked in the note. */
    private static final int CHECKS = 5;
    /** What a hidden place costs. */
    private static final double HIDDEN = 100;
    /** What a hidden dash costs. */
    private static final double DASHED = 20;
    /** What moving costs, so that it does not jump while the map moves. */
    private static final double MOVING = 4;
    /** The time the pencil takes, in seconds. */
    private static final double TIME = 0.6;
    /** The opacity of a note the player draws under. */
    private static final double CLEAR = 0.2;
    /** The largest opacity in a color. */
    private static final int OPAQUE = 255;
    /** The place of the opacity in a color. */
    private static final int ALPHA = 24;
    /** The color without its opacity. */
    private static final int COLOR = 0x00FFFFFF;

    /** The buttons of the tools. */
    private final List<Button> tools;
    /** The day, with its buttons. */
    private final SeasonPanel panel;
    /** The texts. */
    private final StringTable strings;
    /** The texts about the days. */
    private final SeasonText days;
    /** The fonts. */
    private final Fonts fonts;
    /** The text on the paper. */
    private final Label text;
    /** What it tells, <code>null</code> for nothing. */
    private Advice advice;
    /** What it is about, <code>null</code> for nothing on the display. */
    private Spot spot;
    /** The size of the letters, in pixels. */
    private int letter = 1;
    /** The width of the frame. */
    private int frameWidth;
    /** The height of the frame. */
    private int frameHeight;
    /** The index of the place taken. */
    private int taken = -1;
    /** How much of the circle is drawn, from 0 to 1. */
    private double drawn;
    /** The marks on the map, <code>null</code> at first. */
    private GuideMarks marks;
    /** Whether something is drawn on the map. */
    private boolean drawing;
    /** The column of the pointer. */
    private double pointerX = Double.NaN;
    /** The line of the pointer. */
    private double pointerY = Double.NaN;
    /** The left of the note. */
    private double x;
    /** The top of the note. */
    private double y;

    /**
     * Create the note.
     * 
     * @param textures Where to put its picture.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param tools The buttons of the tools.
     * @param panel The day, with its buttons.
     */
    GuideNote(TextureStore textures, Fonts fonts, StringTable strings, List<Button> tools, SeasonPanel panel)
    {
        super();
        this.tools = tools;
        this.panel = panel;
        this.fonts = fonts;
        this.strings = strings;
        days = new SeasonText(strings);
        text = new Label(textures, fonts);
    }

    /**
     * Tell something.
     * 
     * @param told What to do next, <code>null</code> for nothing.
     * @param season The days.
     */
    public void show(Advice told, Season season)
    {
        if (told != advice)
        {
            taken = -1;
            drawn = 0;
            spot = null;
        }
        advice = told;
        if (told != null)
        {
            final String line = strings.append(new StringBuilder(), told.getKey(), getValue(season)).toString();
            text.show(EventText.cut(fonts, line, letter, WIDEST * letter), letter, PAPER, Pencil.COLOR);
        }
    }

    /**
     * Get the value in its text: the name of a button, a date or a depth.
     * 
     * @param season The days.
     * @return The value, empty for none.
     */
    private String getValue(Season season)
    {
        return switch (advice)
        {
            case TIME -> days.getEndOfWorks(season);
            case SNOW -> Long.toString(Math.round(season.getOperation().getRules().runDepth()));
            default -> getCommand(advice) == null ? "" : strings.get(getCommand(advice).getKey());
        };
    }

    /**
     * Get the button of the tools an advice is about.
     * 
     * @param told The advice.
     * @return What it asks, <code>null</code> when it is about something else.
     */
    static Command getCommand(Advice told)
    {
        return switch (told)
        {
            case LIFT -> Command.LIFT;
            case RUN -> Command.RUN;
            case SKIERS -> Command.VISITORS;
            case TOWN -> Command.TOWN;
            case END -> Command.RULES;
            default -> null;
        };
    }

    /**
     * Get what it tells.
     * 
     * @return The advice, <code>null</code> for nothing.
     */
    Advice getAdvice()
    {
        return advice;
    }

    /**
     * Set the size of the frame.
     * 
     * @param width The width.
     * @param height The height.
     * @param size The size of the letters, in pixels.
     */
    void setFrame(int width, int height, int size)
    {
        letter = size;
        frameWidth = width;
        frameHeight = height;
    }

    /**
     * Take whether something is drawn on the map.
     * 
     * @param started Whether a tool is in use.
     */
    void setDrawing(boolean started)
    {
        drawing = started;
    }

    /**
     * Follow the pointer.
     * 
     * @param column The column.
     * @param line The line.
     */
    void point(double column, double line)
    {
        pointerX = column;
        pointerY = line;
    }

    /**
     * Go beside what it is about, once all the rest has its place.
     * 
     * @param hud The buttons and the panel.
     * @param drawing The marks on the map.
     */
    public void place(Hud hud, GuideMarks drawing)
    {
        marks = drawing;
        place(hud);
    }

    /**
     * Go beside what it is about, once something has another place.
     * 
     * @param hud The buttons and the panel.
     */
    void place(Hud hud)
    {
        if (advice != null && marks != null)
        {
            final Spot about = find();
            if (about != null)
            {
                spot = about;
                choose((column, line) -> !hud.isFree(column, line));
            }
        }
    }

    /**
     * Find the place of what it is about.
     * 
     * @return The place, <code>null</code> when it is not on the display.
     */
    private Spot find()
    {
        final Command command = getCommand(advice);
        for (final Button button : tools)
        {
            if (button.getCommand() == command)
            {
                return button.getSpot();
            }
        }
        return switch (advice)
        {
            case TIME, WINTER -> panel.getStart();
            case SNOW -> panel.getBoard();
            default -> marks.getSpot();
        };
    }

    /**
     * Choose the best place.
     * 
     * @param cover Tells what must stay visible.
     */
    private void choose(Cover cover)
    {
        double best = Double.MAX_VALUE;
        int chosen = 0;
        for (int i = 0; i < SIDES.length * DISTANCES; i++)
        {
            move(i);
            final int farther = i / SIDES.length;
            final double cost = getCost(cover) + farther + (taken < 0 || i == taken ? 0 : MOVING);
            if (cost < best)
            {
                best = cost;
                chosen = i;
            }
        }
        taken = chosen;
        move(chosen);
    }

    /**
     * Let the pencil draw.
     * 
     * @param seconds The time passed.
     */
    public void update(double seconds)
    {
        drawn = Math.min(1, drawn + seconds / TIME);
    }

    /**
     * Go to one of the places around what it is about, inside the frame.
     * 
     * @param index The index of the place.
     */
    private void move(int index)
    {
        final int[] side = SIDES[index % SIDES.length];
        final int farther = index / SIDES.length;
        final double gap = (GAP + farther * FARTHER) * letter;
        final double width = getWidth();
        final double height = text.getHeight();
        final double column = spot.getMiddleX() + side[0] * (spot.width() / 2 + gap + width / 2) - width / 2;
        final double line = spot.getMiddleY() + side[1] * (spot.height() / 2 + gap + height / 2) - height / 2;
        final double edge = Math.ceil(LINE * letter);
        x = Math.floor(Maths.clamp(column, edge, Math.max(edge, frameWidth - width - edge)));
        y = Math.floor(Maths.clamp(line, edge, Math.max(edge, frameHeight - height - edge)));
    }

    /**
     * Get how bad the current place is.
     * 
     * @param cover Tells what must stay visible.
     * @return The cost, 0 when nothing is hidden.
     */
    private double getCost(Cover cover)
    {
        final double width = getWidth();
        final double height = text.getHeight();
        double cost = DASHED * marks.count(x, y, width, height);
        final boolean across = x < spot.x() + spot.width() && x + width > spot.x();
        if (across && y < spot.y() + spot.height() && y + height > spot.y())
        {
            cost += HIDDEN * CHECKS * CHECKS;
        }
        for (int i = 0; i < CHECKS * CHECKS; i++)
        {
            final int row = i / CHECKS;
            final double column = x + width * (i % CHECKS) / (CHECKS - 1);
            final double line = y + height * row / (CHECKS - 1);
            cost += cover.isTaken(column, line) ? HIDDEN : 0;
        }
        return cost;
    }

    /**
     * Get the width of the paper.
     * 
     * @return The width, in pixels.
     */
    private double getWidth()
    {
        return text.getWidth() + getSide() - letter / 2.0;
    }

    /**
     * Get the side of the button that closes it.
     * 
     * @return The side, in pixels.
     */
    private double getSide()
    {
        return Math.ceil(CLOSE * letter);
    }

    /**
     * Tell whether a click is for the note, not for the map under it.
     * 
     * @param column The column.
     * @param line The line.
     * @return <code>true</code> if it is.
     */
    boolean contains(double column, double line)
    {
        return drawing ? find(column, line) != null : isOver(column, line);
    }

    /**
     * Tell whether a point is on the paper.
     * 
     * @param column The column.
     * @param line The line.
     * @return <code>true</code> if it is.
     */
    private boolean isOver(double column, double line)
    {
        final boolean across = column >= x && column < x + getWidth();
        return isShown() && across && line >= y && line < y + text.getHeight();
    }

    /**
     * Find the button that closes it.
     * 
     * @param column The column.
     * @param line The line.
     * @return What it asks, <code>null</code> elsewhere.
     */
    public Command find(double column, double line)
    {
        final boolean close = isOver(column, line) && column >= x + getWidth() - getSide() && line < y + getSide();
        return close ? Command.GUIDE_CLOSE : null;
    }

    /**
     * Tell whether it is on the display.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isShown()
    {
        return advice != null && spot != null;
    }

    /**
     * Draw the note, its line and the circle around a button.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param hover Lights the button under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        if (isShown())
        {
            final double width = LINE * letter;
            if (!advice.isOnMap())
            {
                Pencil.circle(commands, shapes, spot, width, drawn);
            }
            drawLink(commands, shapes, width);
            drawPaper(commands, shapes, width);
            final double side = getSide();
            final double left = x + getWidth() - side;
            hover.draw(commands, shapes, left, y, side, side);
            final double half = CROSS * letter;
            final double middleX = left + side / 2;
            final double middleY = y + side / 2;
            shapes.color(Pencil.COLOR).width((float) width);
            shapes.line(commands,
                        (float) (middleX - half),
                        (float) (middleY - half),
                        (float) (middleX + half),
                        (float) (middleY + half));
            shapes.line(commands,
                        (float) (middleX - half),
                        (float) (middleY + half),
                        (float) (middleX + half),
                        (float) (middleY - half));
        }
    }

    /**
     * Draw the paper with its text.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param edge The width of its edge, in pixels.
     */
    private void drawPaper(CommandBuffer commands, Shapes shapes, double edge)
    {
        final double opacity = drawing && isOver(pointerX, pointerY) ? CLEAR : 1;
        final int alpha = (int) Math.round(OPAQUE * opacity) << ALPHA;
        final double width = getWidth();
        final double height = text.getHeight();
        shapes.color(Pencil.COLOR & COLOR | alpha)
              .fillRectangle(commands,
                             (float) (x - edge),
                             (float) (y - edge),
                             (float) (width + 2 * edge),
                             (float) (height + 2 * edge));
        shapes.color(PAPER & COLOR | alpha)
              .fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        text.draw(commands, (float) x, (float) y, (float) opacity);
    }

    /**
     * Draw the line from the note to what it is about.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param width The width of the line, in pixels.
     */
    private void drawLink(CommandBuffer commands, Shapes shapes, double width)
    {
        final double endX = Maths.clamp(x + getWidth() / 2, spot.x() - width, spot.x() + spot.width() + width);
        final double endY = Maths.clamp(y + text.getHeight() / 2.0, spot.y() - width, spot.y() + spot.height() + width);
        final double startX = Maths.clamp(endX, x, x + getWidth());
        final double startY = Maths.clamp(endY, y, y + text.getHeight());
        shapes.color(PAPER).width((float) (2 * width));
        shapes.line(commands, (float) startX, (float) startY, (float) endX, (float) endY);
        shapes.color(Pencil.COLOR).width((float) width);
        shapes.line(commands, (float) startX, (float) startY, (float) endX, (float) endY);
    }

    /**
     * Release its picture.
     */
    void close()
    {
        text.close();
    }

    /**
     * Tells what a note must not hide.
     */
    interface Cover
    {
        /**
         * Tell whether something is at a point.
         * 
         * @param x The column.
         * @param y The line.
         * @return <code>true</code> if it must stay visible.
         */
        boolean isTaken(double x, double y);
    }
}
