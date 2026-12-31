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
package com.b3dgs.snowcracy.guide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.b3dgs.lionengine.Angles;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.RunDraft;

/**
 * Looks for a good first lift from the town, with an easy run back. The search is cut into short slices, one for each
 * step of the game, so that nothing stops.
 */
final class LiftIdea
{
    /** The shortest lift tried, in meters on the map. */
    private static final double SHORTEST = 800;
    /** The distance between two lengths tried, in meters. */
    private static final double FARTHER = 100;
    /** The number of lengths tried. */
    private static final int LENGTHS = 13;
    /** The angle between two directions tried, in degrees. */
    private static final double TURN = 7.5;
    /** The number of directions tried, from the right to the left. */
    private static final int DIRECTIONS = 25;
    /** The rise of a good first lift, in meters. */
    private static final double RISE = 350;
    /** The length of a good first lift, in meters on the map. */
    private static final double LENGTH = 1500;
    /** The number of lifts whose run is looked for. */
    private static final int TRIES = 10;

    /** What tells whether a lift is possible. */
    private final ResortEditor editor;
    /** The view of the area. */
    private final MapView view;
    /** The town. */
    private final GroundPoint town;
    /** The lifts that are possible, the best first once all are known. */
    private final List<Try> tried = new ArrayList<>();
    /** The slices done. */
    private int step;
    /** Whether the search is over. */
    private boolean over;
    /** The end of the best lift, <code>null</code> for none. */
    private GroundPoint top;

    /**
     * Create the search.
     * 
     * @param editor What tells whether a lift is possible.
     * @param view The view of the area.
     */
    LiftIdea(ResortEditor editor, MapView view)
    {
        super();
        this.editor = editor;
        this.view = view;
        town = editor.getResort().stations().get(0).getPoint();
    }

    /**
     * Search a little more.
     * 
     * @return <code>true</code> when the search ends now.
     */
    boolean search()
    {
        if (over)
        {
            return false;
        }
        if (step < DIRECTIONS)
        {
            look(step * TURN);
            if (step == DIRECTIONS - 1)
            {
                tried.sort(Comparator.comparingDouble(Try::score));
            }
        }
        else
        {
            over = tryRun(step - DIRECTIONS);
        }
        step++;
        return over;
    }

    /**
     * Get the place where the lift ends.
     * 
     * @return The place, <code>null</code> before the end of the search or when no lift is good.
     */
    GroundPoint getTop()
    {
        return over ? top : null;
    }

    /**
     * Try the lifts of one direction.
     * 
     * @param angle The direction, in degrees.
     */
    private void look(double angle)
    {
        for (int i = 0; i < LENGTHS; i++)
        {
            final double length = SHORTEST + i * FARTHER;
            final GroundPoint end = new GroundPoint(town.x() + Angles.cos(angle) * length,
                                                    town.y() + Angles.sin(angle) * length);
            if (isSeen(end))
            {
                final LiftDraft draft = editor.draftLift(List.of(town, end), null);
                if (draft.problem() == Problem.NONE && draft.to().getPoint().isSame(end))
                {
                    tried.add(new Try(end, Math.abs(draft.rise() - RISE) / RISE + Math.abs(length - LENGTH) / LENGTH));
                }
            }
        }
    }

    /**
     * Tell whether the player sees a place.
     * 
     * @param place The place.
     * @return <code>true</code> if it is on the picture and nothing hides it.
     */
    private boolean isSeen(GroundPoint place)
    {
        final double x = view.getX(place);
        final double y = view.getY(place);
        final boolean inside = x > 0 && y > 0 && x < view.getWidth();
        return inside && y < view.getHeight() && view.isVisible(place);
    }

    /**
     * Look for the run of a lift.
     * 
     * @param index The rank of the lift.
     * @return <code>true</code> if nothing else has to be tried.
     */
    private boolean tryRun(int index)
    {
        if (index >= Math.min(TRIES, tried.size()))
        {
            return true;
        }
        final GroundPoint end = tried.get(index).top;
        final RunDraft run = editor.draftRun(List.of(end, town), null);
        final boolean possible = run.problem() == Problem.NONE;
        if (possible && top == null)
        {
            top = end;
        }
        final boolean easy = possible && (run.grade() == Grade.GREEN || run.grade() == Grade.BLUE);
        if (easy)
        {
            top = end;
        }
        return easy;
    }

    /**
     * A lift from the town.
     * 
     * @param top Where it ends.
     * @param score How far it is from a good first lift.
     */
    private record Try(GroundPoint top, double score)
    {
        // Values only.
    }
}
