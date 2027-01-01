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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test the cross-country ski trails of a {@link ResortEditor}.
 */
final class NordicTrailTest
{
    /** The steepest part of a trail, with what the corners cut between the cells add to the rule. */
    private static final double STEEPEST = 0.25;

    /** The resort. */
    private final ResortEditor editor = TestArea.create(Start.DEVELOPED).getEditor();
    /** The points of a loop. */
    private final List<GroundPoint> points = TestTrail.findPoints(editor);

    /**
     * Create the test.
     */
    NordicTrailTest()
    {
        super();
    }

    /**
     * Test that a loop comes back to its start, on gentle ground.
     */
    @Test
    void testLoop()
    {
        final NordicDraft draft = editor.draftTrail(points, true);

        assertEquals(Problem.NONE, draft.problem());
        assertFalse(draft.isRefused());
        assertTrue(draft.length() >= 1000, () -> "Length: " + draft.length());
        assertTrue(draft.climb() > 0);
        final Path path = draft.path();
        assertTrue(path.getPoint(0).isSame(path.getPoint(path.size() - 1)));
        double steepest = 0;
        for (int i = 10; i < path.size(); i += 10)
        {
            steepest = Math.max(steepest, getSlope(path.getPoint(i - 10), path.getPoint(i)));
        }
        final double slope = steepest;
        assertTrue(slope < STEEPEST, () -> "Slope: " + slope);
    }

    /**
     * Get the slope between two places.
     * 
     * @param from The first one.
     * @param to The other one.
     * @return The slope, 1 for 45 degrees.
     */
    private static double getSlope(GroundPoint from, GroundPoint to)
    {
        final double rise = TestArea.TERRAIN.getAltitude(from.x() / Terrain.SIZE, from.y() / Terrain.SIZE)
                            - TestArea.TERRAIN.getAltitude(to.x() / Terrain.SIZE, to.y() / Terrain.SIZE);
        final double distance = from.getDistance(to);
        return distance < 1 ? 0 : Math.abs(rise) / distance;
    }

    /**
     * Test that a trail that is not closed can go on but not be planned.
     */
    @Test
    void testOpen()
    {
        final NordicDraft draft = editor.draftTrail(points, false);

        assertEquals(Problem.NONE, draft.problem());
        assertThrows(IllegalArgumentException.class, () -> editor.add(draft));
        assertTrue(editor.getResort().trails().isEmpty());
    }

    /**
     * Test that a second trail between the same points goes beside the first one.
     */
    @Test
    void testBeside()
    {
        editor.add(editor.draftTrail(points, true));
        final Path first = editor.getResort().trails().get(0).path();
        final Path second = editor.draftTrail(points, true).path();

        int same = 0;
        for (int i = 0; i < second.size(); i++)
        {
            same += second.getPoint(i).getDistance(first.getPoint(first.getNearest(second.getPoint(i)))) < 1 ? 1 : 0;
        }
        assertTrue(same < second.size() / 2, same + " of " + second.size());
    }

    /**
     * Test what is refused: a start that no road leads to, steep ground and a loop that is too small.
     */
    @Test
    void testRefused()
    {
        final Resort resort = editor.getResort();
        final Station high = resort.stations()
                                   .stream()
                                   .max((a, b) -> Double.compare(a.altitude(), b.altitude()))
                                   .orElseThrow();
        final Problem far = editor.draftTrail(List.of(high.getPoint()), false).problem();
        assertTrue(far == Problem.REACH || far == Problem.GROUND, () -> "Found: " + far);

        final GroundPoint start = points.get(0);
        final Problem steep = editor.draftTrail(List.of(start, high.getPoint()), false).problem();
        assertTrue(steep == Problem.NO_GENTLE || steep == Problem.GROUND, () -> "Found: " + steep);

        final GroundPoint near = new GroundPoint(start.x() + (points.get(1).x() - start.x()) / 6,
                                                 start.y() + (points.get(1).y() - start.y()) / 6);
        final NordicDraft small = editor.draftTrail(List.of(start, near), true);
        assertEquals(Problem.SHORT, small.problem());
        assertTrue(small.isRefused());
    }

    /**
     * Test that a trail is planned only with the money, then removed and taken back.
     */
    @Test
    void testPlan()
    {
        editor.setPurse((plan, next) -> next.trails().isEmpty());
        final NordicDraft dear = editor.draftTrail(points, true);
        assertEquals(Problem.MONEY, dear.problem());
        assertTrue(dear.isRefused());

        editor.setPurse((plan, next) -> true);
        editor.add(editor.draftTrail(points, true));
        final NordicTrail trail = editor.getResort().trails().get(0);
        assertTrue(editor.getResort().runs().stream().noneMatch(run -> run.name().equals(trail.name())));

        editor.removeTrail(0);
        assertTrue(editor.getResort().trails().isEmpty());
        editor.undo();
        assertSame(trail, editor.getResort().trails().get(0));
        editor.undo();
        assertTrue(editor.getResort().trails().isEmpty());
    }

    /**
     * Test that what is done to the lifts, the runs and the snow cannons leaves the trails as they are.
     */
    @Test
    void testKept()
    {
        TestTrail.add(editor);
        final NordicTrail trail = editor.getResort().trails().get(0);

        editor.setGrade(0, Grade.ROUTE);
        editor.removeRun(0);
        editor.removeLift(editor.getResort().lifts().size() - 1);

        assertSame(trail, editor.getResort().trails().get(0));
    }
}
