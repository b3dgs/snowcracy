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
import java.util.Comparator;
import java.util.List;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Finds the summits worth a name: the tops of the area, then those of the ranges behind it.
 */
final class PeakFinder
{
    // CHECKSTYLE OFF: MagicNumber (limits of a summit, each read once beside what it limits)

    /** The most summits with a name. */
    private static final int MAX = 9;
    /** The cells around a top of the area that are lower. */
    private static final int RADIUS = 7;
    /** How far a summit drawn by hand is from its place at most, in meters. */
    private static final double MOVED = 700;
    /** How much a summit drawn by hand counts over the other ones, in meters. */
    private static final double DRAWN_BONUS = 10_000;
    /** How much a top of the area counts over one of the far ranges, in meters. */
    private static final double NEAR_BONUS = 600;

    /** The ground. */
    private final Survey survey;
    /** The view of the map. */
    private final Panorama panorama;

    /**
     * Create the finder.
     * 
     * @param survey The ground.
     */
    PeakFinder(Survey survey)
    {
        super();
        this.survey = survey;
        panorama = survey.getPanorama();
    }

    /**
     * Find the summits.
     * 
     * @param names Gives their names.
     * @param design The mountain made by hand whose summits have their own names, <code>null</code> for none.
     * @return The summits, the most important first.
     */
    List<Peak> find(Names names, Design design)
    {
        final List<Top> tops = new ArrayList<>();
        if (design != null)
        {
            addDrawn(tops, design);
        }
        addNear(tops);
        addFar(tops);
        tops.sort(Comparator.comparingDouble(Top::score).reversed());
        final List<Top> kept = new ArrayList<>();
        for (final Top top : tops)
        {
            if (kept.size() < MAX && isRoom(top, kept))
            {
                kept.add(top);
            }
        }
        final List<Peak> peaks = new ArrayList<>();
        for (final Top top : kept)
        {
            peaks.add(new Peak(top.name == null ? names.drawPeak() : top.name,
                               top.place.u() * Terrain.SIZE,
                               top.place.v() * Terrain.SIZE,
                               (int) Math.round(top.altitude)));
        }
        return List.copyOf(peaks);
    }

    /**
     * Tell whether there is room on the map for the name of a summit.
     * 
     * @param top The summit.
     * @param kept The summits already named.
     * @return <code>true</code> if there is.
     */
    private boolean isRoom(Top top, List<Top> kept)
    {
        final double width = panorama.getWidth();
        final double height = panorama.getHeight();
        // The summits drawn by hand may be closer: their names are short.
        final double beside = width * (top.name == null ? 0.1 : 0.07);
        return Math.abs(top.x / width - 0.5) <= 0.455 && top.y >= height * 0.05
               && kept.stream()
                      .noneMatch(other -> Math.abs(other.x - top.x) <= beside
                                          && Math.abs(other.y - top.y) <= height * 0.09);
    }

    /**
     * Add the summits drawn by hand: the highest ground seen around the place of each one.
     * 
     * @param tops The tops to complete.
     * @param design The mountain.
     */
    private void addDrawn(List<Top> tops, Design design)
    {
        for (int i = 0; i < design.summits().size(); i++)
        {
            final Place place = design.summits().get(i);
            int highest = Survey.getCell(place.u(), place.v());
            for (int cell = 0; cell < Survey.COUNT; cell++)
            {
                if (Survey.getPlace(cell).getDistance(place) < MOVED
                    && survey.isVisible(cell)
                    && survey.getAltitude(cell) > survey.getAltitude(highest))
                {
                    highest = cell;
                }
            }
            tops.add(createTop(highest, DRAWN_BONUS, new Text(design.key() + ".peak." + i)));
        }
    }

    /**
     * Create a top of the area.
     * 
     * @param cell Its cell.
     * @param bonus How much it counts over one of the far ranges, in meters.
     * @param name Its name, <code>null</code> to draw it.
     * @return The top.
     */
    private Top createTop(int cell, double bonus, Text name)
    {
        final double altitude = survey.getAltitude(cell);
        return new Top(Survey.getPlace(cell),
                       survey.getMapX(cell),
                       survey.getMapY(cell),
                       altitude,
                       altitude + bonus,
                       name);
    }

    /**
     * Add the tops of the area.
     * 
     * @param tops The tops to complete.
     */
    private void addNear(List<Top> tops)
    {
        final Terrain terrain = survey.getTerrain();
        final double lowest = terrain.getBase() + terrain.getRise() * 0.5;
        for (int cell = 0; cell < Survey.COUNT; cell++)
        {
            final double altitude = survey.getAltitude(cell);
            final boolean shown = Survey.getV(cell) <= 0.86 && survey.isVisible(cell);
            if (shown && altitude >= lowest
                && Survey.isInside(cell, RADIUS)
                && survey.isHighest(cell, RADIUS))
            {
                tops.add(createTop(cell, NEAR_BONUS, null));
            }
        }
    }

    /**
     * Add the tops of the far ranges on the skyline.
     * 
     * @param tops The tops to complete.
     */
    private void addFar(List<Top> tops)
    {
        final int width = panorama.getWidth();
        final int[] skyline = new int[width];
        for (int x = 0; x < width; x++)
        {
            while (skyline[x] < panorama.getHeight() - 1 && panorama.getDepth(skyline[x] * width + x) < 0)
            {
                skyline[x]++;
            }
        }
        final int radius = width / 22;
        for (int x = radius; x < width - radius; x++)
        {
            final double v = panorama.getDepth(skyline[x] * width + x);
            if (v > 1 && isTop(skyline, x, radius))
            {
                final double u = panorama.getU(x + 0.5, v);
                final double altitude = survey.getTerrain().getAltitude(u, v);
                tops.add(new Top(new Place(u, v), x, skyline[x], altitude, altitude, null));
            }
        }
    }

    /**
     * Tell whether the skyline is the highest at a column, the last one of a flat top.
     * 
     * @param skyline The line of the skyline in each column.
     * @param x The column.
     * @param radius The columns read on each side.
     * @return <code>true</code> if it is.
     */
    private static boolean isTop(int[] skyline, int x, int radius)
    {
        for (int i = x - radius; i <= x + radius; i++)
        {
            if (skyline[i] < skyline[x] || i < x && skyline[i] == skyline[x])
            {
                return false;
            }
        }
        return true;
    }

    /**
     * A top.
     * 
     * @param place Its place.
     * @param x Its column on the map, in pixels.
     * @param y Its line on the map, in pixels.
     * @param altitude Its altitude, in meters.
     * @param score How much it is worth a name.
     * @param name The name it was given, <code>null</code> to draw one.
     */
    private record Top(Place place, double x, double y, double altitude, double score, Text name)
    {
        // Values only.
    }
}
