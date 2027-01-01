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
package com.b3dgs.snowcracy.map;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.painting.Painting;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Notice;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The first area of the game for the tests: its ground is made once, and its view is not painted.
 */
public final class TestArea
{
    /** The seed of the area. */
    public static final long SEED = 38;
    /** The ground. */
    public static final Terrain TERRAIN = new Terrain(MapSettings.of(SEED));
    /** A part of a day at the highest speed, in seconds. */
    private static final double STEP = 0.04;
    /** A debt that no winter pays. */
    private static final long DEBT = -100_000_000;
    /** The color of the views, opaque. */
    private static final int COLOR = 0xFFF0F6FF;

    /**
     * Create an area.
     * 
     * @param start What is on it.
     * @return The area.
     */
    public static PisteMap create(Start start)
    {
        return new PisteMap(TERRAIN, start);
    }

    /**
     * Create the view of an area, plain instead of painted.
     * 
     * @param map The area.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The view.
     */
    public static MapView open(PisteMap map, int width, int height)
    {
        return open(map, width, height, () ->
        {
            // Nothing to count.
        });
    }

    /**
     * Create the view of an area, plain instead of painted.
     * 
     * @param map The area.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @param listener Told when a tile is painted.
     * @return The view.
     */
    public static MapView open(PisteMap map, int width, int height, Runnable listener)
    {
        final Terrain terrain = map.getTerrain();
        return new MapView(new Panorama(terrain, width, height),
                           terrain.getSettings().exposure(),
                           paint(width, height),
                           (zoom, left, top, side) ->
                           {
                               listener.run();
                               return paint(side, side);
                           });
    }

    /**
     * Find a place for a moving carpet beside the town.
     * 
     * @param editor The editor of the resort.
     * @return The longest one that is allowed, from the town.
     */
    public static LiftDraft findCarpet(ResortEditor editor)
    {
        final GroundPoint town = editor.getResort().stations().get(0).getPoint();
        for (int distance = 390; distance >= 80; distance -= 10)
        {
            for (int angle = 0; angle < 360; angle += 5)
            {
                final GroundPoint top = new GroundPoint(town.x() + distance * Math.cos(Math.toRadians(angle)),
                                                        town.y() + distance * Math.sin(Math.toRadians(angle)));
                final LiftDraft draft = editor.draftLift(List.of(town, top), LiftType.CARPET);
                if (draft.problem() == Problem.NONE && draft.from().getPoint().isSame(town))
                {
                    return draft;
                }
            }
        }
        throw new IllegalStateException("No place for a moving carpet");
    }

    /**
     * Create the days of an area.
     * 
     * @param map The area.
     * @param built Whether what is on it is already built.
     * @return The days.
     */
    public static Season createSeason(PisteMap map, boolean built)
    {
        return new Season(SeasonRules.load(Game.createResources()),
                          map.getTerrain(),
                          map.getEditor(),
                          built ? 1 : 0);
    }

    /**
     * Change what is written in a saved game of the days.
     * 
     * @param season The days, which go on from it.
     * @param part What is written, a regular expression.
     * @param other What replaces it.
     */
    public static void change(Season season, String part, String other)
    {
        final StateWriter file = new StateWriter();
        season.write(file);
        final String changed = new String(file.end(), StandardCharsets.UTF_8).replaceFirst(part, other);
        season.read(new StateReader(new JsonReader().read(changed.getBytes(StandardCharsets.UTF_8), "test").asObject()));
        season.refresh();
    }

    /**
     * Change the money.
     * 
     * @param season The days.
     * @param cash The money.
     */
    public static void setCash(Season season, long cash)
    {
        change(season, "\"cash\"\\s*:\\s*-?\\d+", "\"cash\": " + cash);
    }

    /**
     * Let less than a day pass at the speed of a week in a second. The time goes on after what stops it while the days
     * fly by, but for the start and the end of a winter and the bank.
     * 
     * @param season The days, with this speed.
     */
    public static void pass(Season season)
    {
        season.update(STEP, false);
        if (season.getNotice() == Notice.EVENT || season.getNotice() == Notice.FIRST_RUNS)
        {
            season.togglePause();
        }
    }

    /**
     * Let the days pass without a click until a game is lost.
     * 
     * @param season The days, in debt for too long at the end.
     */
    public static void lose(Season season)
    {
        while (!season.getBudget().isLost())
        {
            if (season.isPaused())
            {
                setCash(season, DEBT);
                season.setSpeed(2);
            }
            pass(season);
        }
    }

    /**
     * Paint one color.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The painting.
     */
    private static Painting paint(int width, int height)
    {
        final int[] ground = new int[width * height];
        Arrays.fill(ground, COLOR);
        return Painting.of(width, ground);
    }

    /**
     * Private constructor.
     */
    private TestArea()
    {
        throw new UnsupportedOperationException();
    }
}
