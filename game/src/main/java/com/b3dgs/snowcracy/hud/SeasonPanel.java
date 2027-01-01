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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * Shows the day as the snow report at the entrance of a resort: the date with the money and the visitors, then the snow
 * and what is open in large figures, beside the forecast in signs and the danger of avalanches. The buttons of the time
 * are over it. Its size only follows the language and the size of the letters. Once folded, only the date, the money
 * and the visitors are left.
 */
final class SeasonPanel
{
    /** The highest line of the buttons over the legend, in shares of the height of the display. */
    private static final double HIGHEST = 0.6;

    /** The height of the date, of the money and of the visitors, in letters. */
    private static final double HEAD = 3.7;
    /** The height of the figures, in letters. */
    private static final double BODY = 5.7;
    /** The line of the date, in letters. */
    private static final double DATE_LINE = 1.6;
    /** The line of the season, in letters. */
    private static final double PERIOD_LINE = 3.1;
    /** The space around the texts, in letters. */
    private static final double MARGIN = 0.9;
    /** The space between two texts of a row, in letters. */
    private static final double SPACE = 1.4;
    /** The room for the sign of the currency before the money, in letters. */
    private static final double INDENT = 2.1;
    /** The size of this sign against the letters. */
    private static final double FLAKE = 1.3;
    /** The middle of the sign, in letters. */
    private static final double FLAKE_X = 0.9;
    /** The line of its middle, in letters. */
    private static final double FLAKE_Y = 1.12;
    /** The width of the edge of the board, in letters. */
    private static final double EDGE = 0.2;
    /** The color of the board. */
    private static final int BOARD_COLOR = 0xFFF6F9FD;
    /** The color of the small texts of the board. */
    private static final int BOARD_FAINT = 0xFF44587F;
    /** The color of the small texts over the dark ground. */
    private static final int FAINT = 0xFFB9C8E6;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final SeasonText lines;
    /** The date. */
    private final Label date;
    /** The season, or what stops the skiers. */
    private final Label period;
    /** The money. */
    private final ReportFigure money;
    /** The visitors. */
    private final ReportFigure visitors;
    /** The snow and what is open. */
    private final List<ReportFigure> figures = new ArrayList<>();
    /** The forecast and the danger of avalanches. */
    private final Forecast forecast;
    /** The wind, the clouds, the fog and the skiers. */
    private final Conditions conditions;
    /** The buttons of the time and the clocks. */
    private final TimeBar time;
    /** The place left by the map. */
    private Place place = new Place(0, false, 0, 0);
    /** The height of the display, in pixels. */
    private double display;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width of the frame, in pixels. */
    private double frame;
    /** The line under the buttons of the tools, in pixels. */
    private double tools;
    /** The column the panel stays before when it is beside these buttons, in pixels. */
    private double limit;
    /** Whether the panel is at the right of the frame. */
    private boolean right;
    /** The width, in pixels. */
    private double width;
    /** The room for the date and the season, in pixels. */
    private double dates;
    /** The width of the light part of the board, in pixels. */
    private double board;
    /** The space between two figures of the board, in pixels. */
    private double gap;
    /** The height, in pixels. */
    private double height;
    /** Whether only the first lines are shown. */
    private boolean folded;
    /** The size of the letters, in pixels. */
    private int letter;

    /**
     * Create the panel.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    SeasonPanel(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        lines = new SeasonText(strings);
        date = new Label(textures, fonts);
        period = new Label(textures, fonts);
        money = new ReportFigure(textures, fonts, false);
        visitors = new ReportFigure(textures, fonts, false);
        lines.getWidestFigures().forEach(figure -> figures.add(new ReportFigure(textures, fonts, true)));
        forecast = new Forecast(textures, fonts, strings);
        conditions = new Conditions(textures, fonts, strings);
        time = new TimeBar(textures, fonts, strings);
    }

    /**
     * Give the height of the display.
     * 
     * @param size The height, in pixels.
     */
    void setDisplay(double size)
    {
        display = size;
    }

    /**
     * Give the place, before {@link #show(Season, Resort, int)}.
     * 
     * @param left The place left by the map.
     */
    void setPlace(Place left)
    {
        place = left;
    }

    /**
     * Give the place of the buttons of the tools, that the panel does not cover.
     * 
     * @param frameWidth The width of the frame, in pixels.
     * @param before The column before these buttons and their space, in pixels.
     * @param bottom The line under the buttons, in pixels.
     */
    void setTools(double frameWidth, double before, double bottom)
    {
        limit = before;
        frame = frameWidth;
        tools = bottom;
    }

    /**
     * Give the hours.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    void setTime(int resort, int real)
    {
        time.setTime(resort, real);
    }

    /**
     * Take whether only the first lines are shown, before {@link #show(Season, Resort, int)}.
     * 
     * @param hidden <code>true</code> if the rest is hidden.
     */
    void setFolded(boolean hidden)
    {
        folded = hidden;
        time.setFolded(hidden);
    }

    /**
     * Show the day.
     * 
     * @param season The days.
     * @param resort The resort.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, Resort resort, int size)
    {
        measure(size);
        final List<String> texts = lines.getLines(season);
        date.show(List.of(texts.get(0)), size, Hud.PLATE, Hud.TEXT);
        period.show(List.of(texts.get(1)), size, Hud.PLATE, FAINT);
        money.show(lines.getMoney(season, resort),
                   Hud.PLATE,
                   season.getBudget().getCash() < 0 ? Hud.DEBT : Hud.TEXT,
                   FAINT);
        visitors.show(lines.getVisitors(season), Hud.PLATE, Hud.TEXT, FAINT);
        final List<SeasonText.Figure> shown = lines.getFigures(season, resort);
        for (int i = 0; i < figures.size(); i++)
        {
            figures.get(i).show(shown.get(i), BOARD_COLOR, Hud.PLATE, BOARD_FAINT);
        }
        conditions.show(season);
        time.show(season, size);
        height = Math.ceil((folded ? HEAD : HEAD + BODY + Conditions.HEIGHT) * size);
        y = Math.floor(getBottom(height + time.getHeight()) - height);
        // The buttons come before the town.
        right = place.right() && getTop() >= tools;
        final double left = place.right() ? frame - place.edge() : place.edge();
        // Beside the buttons, the last days of the forecast leave their room.
        fit(getTop() >= tools ? frame : limit - left);
        forecast.show(season, lines);
        x = Math.floor(right ? place.edge() - width : left);
        time.setPlace(right ? x + width : x, right, y);
    }

    /**
     * Get the first line of the panel and of its buttons.
     * 
     * @return The line, in pixels.
     */
    double getTop()
    {
        return y - time.getHeight();
    }

    /**
     * Tell whether the panel is at the right of the frame, under the buttons of the tools.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isRight()
    {
        return right;
    }

    /**
     * Take the room for the widest texts, once for each size of the letters: nothing moves when a figure changes.
     * 
     * @param size The size of the letters, in pixels.
     */
    private void measure(int size)
    {
        if (size != letter)
        {
            letter = size;
            dates = (double) CardText.getWidth(fonts, lines.getWidestLines(), size) - 2 * size;
            money.measure(lines.getWidestMoney(), size);
            visitors.measure(List.of(lines.getWidestVisitors()), size);
            final List<List<SeasonText.Figure>> widest = lines.getWidestFigures();
            for (int i = 0; i < figures.size(); i++)
            {
                figures.get(i).measure(widest.get(i), size);
            }
            conditions.measure(size);
            forecast.measure(size);
        }
    }

    /**
     * Take the width, with as many days of the forecast as there is room for.
     * 
     * @param most The most width, in pixels.
     */
    private void fit(double most)
    {
        final double margins = 2 * MARGIN * letter;
        final double head = dates + money.getWidth() + visitors.getWidth() + (INDENT + 2 * SPACE) * letter;
        double room = 0;
        for (final ReportFigure figure : figures)
        {
            room += figure.getWidth();
        }
        final double least = room + (figures.size() - 1) * SPACE * letter;
        final double body = Math.max(least + forecast.fit(most - margins - least), conditions.getWidth());
        width = Math.ceil((folded ? head : Math.max(head, body)) + margins);
        board = Math.floor(width - forecast.getWidth());
        gap = (board - margins - room) / (figures.size() - 1);
    }

    /**
     * Get the line under the panel: under the map if there is room, else over its legend, or on it on a small display.
     * Once folded, the legend is hidden as well: it goes there.
     * 
     * @param needed The height of the panel, of its buttons and of the space around them, in pixels.
     * @return The line, in pixels.
     */
    private double getBottom(double needed)
    {
        final double under;
        if (display - place.map() >= needed)
        {
            under = place.map() + needed;
        }
        else if (folded)
        {
            under = Math.max(place.legend(), place.map() - letter);
        }
        else
        {
            under = place.legend() - needed < HIGHEST * display ? place.map() : place.legend();
        }
        return under;
    }

    /**
     * Get the place of the button that lets the time run.
     * 
     * @return The place.
     */
    Spot getStart()
    {
        return time.getStart();
    }

    /**
     * Get the place of the board that tells the snow and what is open, or of the button that shows it.
     * 
     * @return The place.
     */
    Spot getBoard()
    {
        return folded ? time.getFold()
                      : Spot.of(x, Math.floor(y + HEAD * letter), board, Math.floor((BODY - EDGE) * letter));
    }

    /**
     * Find the button at a point.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double column, double line)
    {
        return time.find(column, line);
    }

    /**
     * Tell whether a point is on the panel.
     * 
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double column, double line)
    {
        final boolean inPanel = column >= x && column < x + width && line >= y && line < y + height;
        return inPanel || time.contains(column, line);
    }

    /**
     * Draw the panel and its buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        time.draw(commands, shapes, hover);
        shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        final double left = x + MARGIN * letter;
        date.drawLine(commands, left, y + DATE_LINE * letter);
        period.drawLine(commands, left, y + PERIOD_LINE * letter);
        final double purse = left + dates + SPACE * letter;
        money.draw(commands, purse + INDENT * letter, y);
        Flake.draw(commands, shapes, purse + FLAKE_X * letter, y + FLAKE_Y * letter, FLAKE * letter);
        visitors.draw(commands, purse + (INDENT + SPACE) * letter + money.getWidth(), y);
        if (!folded)
        {
            drawReport(commands, shapes, left);
        }
    }

    /**
     * Draw the snow, what is open, the forecast and the conditions.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param left The first column of the texts, in pixels.
     */
    private void drawReport(CommandBuffer commands, Shapes shapes, double left)
    {
        final double top = Math.floor(y + HEAD * letter);
        forecast.draw(commands, shapes, x + board, top);
        final double edge = Math.ceil(EDGE * letter);
        final double boardWidth = board - edge;
        final double boardHeight = Math.floor((BODY - EDGE) * letter);
        conditions.draw(commands, left, y + (HEAD + BODY) * letter, width - 2 * MARGIN * letter);
        shapes.color(BOARD_COLOR)
              .fillRectangle(commands, (float) (x + edge), (float) top, (float) boardWidth, (float) boardHeight);
        double column = left;
        for (int i = 0; i < figures.size(); i++)
        {
            figures.get(i).draw(commands, column, top);
            column += figures.get(i).getWidth() + gap;
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        date.close();
        period.close();
        money.close();
        visitors.close();
        figures.forEach(ReportFigure::close);
        time.close();
        forecast.close();
        conditions.close();
    }

    /**
     * The place left by the map.
     * 
     * @param edge The column of the edge of the panel, in pixels.
     * @param right Whether this column is its right edge.
     * @param legend The first line of the legend, in pixels.
     * @param map The line under the map, in pixels.
     */
    record Place(double edge, boolean right, double legend, double map)
    {
        // Values only.
    }
}
