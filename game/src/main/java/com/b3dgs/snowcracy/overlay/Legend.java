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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Service;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Draws the legend: the grades of the runs, the lifts and the services of the resort, and the north.
 */
final class Legend
{
    // CHECKSTYLE OFF: MagicNumber (the places of the texts and symbols, each read once beside what it does)

    /** The height of the day and of its buttons, in units. */
    private static final double DAY_HEIGHT = 200;
    /** The width of the day, in units. */
    private static final double DAY_WIDTH = 800;
    /** The size of the texts, in units. */
    private static final double SIZE = 11.5;
    /** The size of the symbols against those of the map. */
    private static final double SYMBOL = 0.8;
    /** The height of a line, in units. */
    private static final double ROW = 16.5;
    /** The lines under a title. */
    private static final int ROWS = 4;
    /** The kinds of lifts, the largest first. */
    private static final List<LiftType> MODERN_FIRST = getModernFirst();
    /** The first column of the lifts, in units. */
    private static final double LIFTS = 135;
    /** The width of a column of lifts, in units. */
    private static final double LIFTS_WIDTH = 195;
    /** The width without the lifts, in units. */
    private static final double OTHERS_WIDTH = 480;
    /** The needle to the north. */
    private static final Outline NEEDLE = Outline.of(0, -0.82, 0.36, 0.5, 0, 0.22, -0.36, 0.5);

    /** What it is drawn with. */
    private final Sheet sheet;
    /** Its place. */
    private final Box box;
    /** The kinds of lifts of the resort, the largest first. */
    private final List<LiftType> types;
    /** The first column of the services, in units. */
    private final double services;
    /** The column of its first text. */
    private final double left;
    /** The line of its titles. */
    private final double top;

    /**
     * Create the legend, on the side of the picture away from the town.
     * 
     * @param sheet What it is drawn with.
     */
    Legend(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        final double unit = sheet.unit();
        types = List.of(MODERN_FIRST.stream().filter(this::isUsed).toArray(LiftType[]::new));
        final int columns = (types.size() + ROWS - 1) / ROWS;
        services = LIFTS + LIFTS_WIDTH * Math.max(1, columns);
        final double width = (OTHERS_WIDTH - LIFTS + services) * unit;
        final double height = 92 * unit;
        final Station town = sheet.resort().stations().get(0);
        final double end = sheet.pen().getWidth();
        final boolean onLeft = sheet.getX(town.x(), town.y()) > end / 2;
        box = new Box(onLeft ? 14 * unit : end - width - 14 * unit,
                      sheet.pen().getHeight() - height - 12 * unit,
                      width,
                      height);
        left = box.x() + 16 * unit;
        top = box.y() + 20 * unit;
    }

    /**
     * Get its place.
     * 
     * @return The place.
     */
    Box getBox()
    {
        return box;
    }

    /**
     * Get the place over it that the day of the player covers: no name goes there.
     * 
     * @return The place.
     */
    Box getDay()
    {
        final double height = DAY_HEIGHT * sheet.unit();
        final double width = Math.max(box.width(), DAY_WIDTH * sheet.unit());
        final boolean onLeft = box.x() < sheet.pen().getWidth() / 2.0;
        return new Box(onLeft ? box.x() : box.getRight() - width, box.y() - height, width, height);
    }

    /**
     * Draw the legend.
     * 
     * @param north The exposure of the ground that faces the viewer.
     */
    void draw(Exposure north)
    {
        final double unit = sheet.unit();
        sheet.pen().fill(Outline.roundBox(box, 9 * unit), Placement.NONE, 0xE4FFFFFF);
        drawTitle("legend.runs", 0);
        drawTitle("legend.lifts", LIFTS);
        drawTitle("legend.services", services);
        drawGrades();
        drawLifts();
        drawServices();
        drawNorth(north);
    }

    /**
     * Write the title of a column.
     * 
     * @param key The key of its text.
     * @param x Its place from the first text, in units.
     */
    private void drawTitle(String key, double x)
    {
        sheet.write(sheet.words().get(key), sheet.fonts().bold(), SIZE, Sheet.NAVY, left + x * sheet.unit(), top);
    }

    /**
     * Write a text.
     * 
     * @param key The key of its text.
     * @param x Its place from the first text, in units.
     * @param row The number of its line, from 1.
     */
    private void drawText(String key, double x, double row)
    {
        sheet.write(sheet.words().get(key),
                    sheet.fonts().regular(),
                    SIZE,
                    Sheet.BLACK,
                    left + x * sheet.unit(),
                    top + row * ROW * sheet.unit());
    }

    /**
     * Place a symbol.
     * 
     * @param x Its place from the first text, in units.
     * @param row The number of its line, from 1.
     * @return The placement.
     */
    private Placement getSymbol(double x, double row)
    {
        return Placement.at(left + x * sheet.unit(),
                            top + (row * ROW - 4) * sheet.unit(),
                            SYMBOL * sheet.unit());
    }

    /**
     * Draw the grades of the runs, each with its sign on its line.
     */
    private void drawGrades()
    {
        final GradeSymbol symbol = new GradeSymbol(sheet.pen());
        final boolean routes = sheet.resort().runs().stream().anyMatch(run -> run.grade().isRoute());
        // One more row in the same height, only once there is a ski route.
        final double step = routes ? (double) ROWS / Grade.values().length : 1;
        for (final Grade grade : Grade.values())
        {
            if (grade.isRoute() && !routes)
            {
                continue;
            }
            final double row = (grade.ordinal() + 1) * step;
            sheet.pen().draw(Outline.line(0, 0, 26 / SYMBOL, 0),
                             getSymbol(0, row),
                             2.6 * sheet.unit(),
                             grade.isRoute() ? Sheet.BLACK : grade.getColor());
            if (grade.isRoute())
            {
                sheet.pen().draw(Outline.line(2, 0, 9, 0), getSymbol(0, row), 2.6 * sheet.unit(), grade.getColor());
                sheet.pen().draw(Outline.line(23, 0, 30, 0), getSymbol(0, row), 2.6 * sheet.unit(), grade.getColor());
            }
            symbol.draw(grade, getSymbol(13, row));
            drawText(grade.getKey(), 34, row);
        }
    }

    /**
     * Get the kinds of lifts.
     * 
     * @return The kinds, the largest first.
     */
    private static List<LiftType> getModernFirst()
    {
        final List<LiftType> kinds = new ArrayList<>(List.of(LiftType.values()));
        Collections.reverse(kinds);
        return kinds;
    }

    /**
     * Tell whether the resort has a kind of lift.
     * 
     * @param type The kind.
     * @return <code>true</code> if it has.
     */
    private boolean isUsed(LiftType type)
    {
        return sheet.resort().lifts().stream().anyMatch(lift -> lift.type() == type);
    }

    /**
     * Draw the kinds of lifts of the resort.
     */
    private void drawLifts()
    {
        final LiftSymbol symbol = new LiftSymbol(sheet.pen());
        for (int i = 0; i < types.size(); i++)
        {
            final int column = i / ROWS;
            final double x = LIFTS + column * LIFTS_WIDTH;
            final int row = i % ROWS + 1;
            symbol.draw(types.get(i), getSymbol(x + 7, row));
            drawText(types.get(i).getKey(), x + 20, row);
        }
    }

    /**
     * Draw the kinds of services of the resort, and its snow cannons.
     */
    private void drawServices()
    {
        final ServiceSymbol symbol = new ServiceSymbol(sheet.pen(), sheet.fonts().bold());
        final Resort resort = sheet.resort();
        final List<Service.Kind> kinds = new ArrayList<>(List.of(Service.Kind.values()));
        kinds.removeIf(kind -> resort.services().stream().noneMatch(service -> service.kind() == kind));
        final Map<String, Consumer<Placement>> others = new LinkedHashMap<>();
        if (!resort.cannons().isEmpty())
        {
            others.put("legend.cannons", new CannonSymbol(sheet.pen())::draw);
        }
        if (!resort.trails().isEmpty())
        {
            others.put("legend.trails", place -> NordicSymbol.draw(sheet.pen(), place));
        }
        if (!resort.blasts().isEmpty())
        {
            others.put("legend.blasts", place -> BlastSymbol.draw(sheet.pen(), place));
        }
        // One more row in the same height, only once all of them are there.
        final int rows = Math.max(ROWS, (kinds.size() + others.size() + 1) / 2);
        int count = 0;
        for (final Service.Kind kind : kinds)
        {
            drawService(kind.getKey(), place -> symbol.draw(kind, place), count, rows);
            count++;
        }
        for (final Map.Entry<String, Consumer<Placement>> other : others.entrySet())
        {
            drawService(other.getKey(), other.getValue(), count, rows);
            count++;
        }
    }

    /**
     * Draw a service.
     * 
     * @param key The key of its name.
     * @param symbol Draws its symbol.
     * @param index Its index among the ones drawn.
     * @param rows The count of rows.
     */
    private void drawService(String key, Consumer<Placement> symbol, int index, int rows)
    {
        final int column = index / rows;
        final double x = services + column * 150.0;
        final double row = (index % rows + 1) * (double) ROWS / rows;
        symbol.accept(getSymbol(x + 7, row));
        drawText(key, x + 19, row);
    }

    /**
     * Draw the needle to the north.
     * 
     * @param exposure The exposure of the ground that faces the viewer.
     */
    private void drawNorth(Exposure exposure)
    {
        final double unit = sheet.unit();
        final double radius = 17 * unit;
        final double x = box.getRight() - 44 * unit;
        final double y = box.y() + 46 * unit;
        final int right = exposure.getNorthX();
        final int down = -exposure.getNorthY();
        sheet.pen().draw(Outline.circle(1), Placement.at(x, y, radius), 1.2 * unit, Sheet.NAVY);
        // The needle points up: its direction is turned by a quarter.
        sheet.pen().fill(NEEDLE, new Placement(x, y, radius, -down, right), Sheet.NAVY);
        final String text = sheet.words().get("map.north");
        final OutlineFont font = sheet.fonts().bold();
        final double size = 10;
        sheet.write(text,
                    font,
                    size,
                    Sheet.NAVY,
                    x + right * (radius + 8 * unit) - font.getWidth(text, size * unit) / 2,
                    y + down * (radius + 8 * unit) + 4 * unit);
    }
}
