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
package com.b3dgs.snowcracy.resort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Turns the cells of a road into a smooth line.
 */
final class RoadLine
{
    /** The longest straight part, in meters, so that the rounded line stays close to the cells. */
    private static final double PART = 160;
    /** The number of times the corners are cut. */
    private static final int CUTS = 3;
    /** Where a corner is cut, in share of the way to the next point. */
    private static final double CUT = 0.25;

    /** The cells. */
    private final int[] cells;
    /** The cells kept. */
    private final boolean[] kept;

    /**
     * Create the line.
     * 
     * @param cells The cells.
     */
    private RoadLine(int[] cells)
    {
        super();
        this.cells = cells;
        kept = new boolean[cells.length];
        kept[0] = true;
        kept[cells.length - 1] = true;
    }

    /**
     * Create the line of a road.
     * 
     * @param cells The cells.
     * @param tolerance The most distance from the cells, in cells, before the corners are cut.
     * @return The points of the line.
     */
    static List<Place> create(int[] cells, double tolerance)
    {
        final RoadLine line = new RoadLine(cells);
        line.keep(0, cells.length - 1, tolerance);
        List<Place> points = RunLine.divide(line.getPlaces(), PART);
        for (int i = 0; i < CUTS; i++)
        {
            points = cut(points);
        }
        return Collections.unmodifiableList(points);
    }

    /**
     * Cut the corners of a line.
     * 
     * @param points The points.
     * @return The points of the cut line.
     */
    private static List<Place> cut(List<Place> points)
    {
        final List<Place> result = new ArrayList<>();
        result.add(points.get(0));
        for (int i = 0; i < points.size() - 1; i++)
        {
            result.add(points.get(i).mix(points.get(i + 1), CUT));
            result.add(points.get(i).mix(points.get(i + 1), 1 - CUT));
        }
        result.add(points.get(points.size() - 1));
        return result;
    }

    /**
     * Keep the cells that give the line its shape.
     * 
     * @param first The index of the first cell of the part.
     * @param last The index of its last cell.
     * @param tolerance The most distance of the others from the line, in cells.
     */
    private void keep(int first, int last, double tolerance)
    {
        double most = tolerance;
        int farthest = first;
        for (int i = first + 1; i < last; i++)
        {
            final double distance = getDistance(cells[i], cells[first], cells[last]);
            if (distance > most)
            {
                most = distance;
                farthest = i;
            }
        }
        if (farthest != first)
        {
            kept[farthest] = true;
            keep(first, farthest, tolerance);
            keep(farthest, last, tolerance);
        }
    }

    /**
     * Get the distance of a cell from a line.
     * 
     * @param cell The cell.
     * @param from The cell the line starts from.
     * @param to The cell the line ends at.
     * @return The distance, in cells.
     */
    private static double getDistance(int cell, int from, int to)
    {
        final double x = (double) Survey.getColumn(to) - Survey.getColumn(from);
        final double y = (double) Survey.getRow(to) - Survey.getRow(from);
        final double left = (double) Survey.getColumn(from) - Survey.getColumn(cell);
        final double front = (double) Survey.getRow(from) - Survey.getRow(cell);
        final double length = Maths.length(x, y);
        return length > 0 ? Math.abs(x * front - left * y) / length : Maths.length(left, front);
    }

    /**
     * Get the places of the cells kept.
     * 
     * @return The places.
     */
    private List<Place> getPlaces()
    {
        final List<Place> places = new ArrayList<>();
        for (int i = 0; i < cells.length; i++)
        {
            if (kept[i])
            {
                places.add(Survey.getPlace(cells[i]));
            }
        }
        return places;
    }
}
