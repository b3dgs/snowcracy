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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;

/**
 * Test {@link ResortEditor}, {@link Access} and {@link ResortBuilder}.
 */
final class ResortEditorTest
{
    /** A generated resort of the area, whose lifts and runs the tests draw by hand. */
    private static final Resort DEVELOPED = TestArea.create(Start.DEVELOPED).getEditor().getResort();
    /** Its first lift, from the town. */
    private static final Lift LIFT = DEVELOPED.lifts().get(0);

    /** The resort of the player, empty at the start. */
    private final ResortEditor editor = TestArea.create(Start.EMPTY).getEditor();
    /** The town. */
    private final GroundPoint town = DEVELOPED.stations().get(0).getPoint();
    /** The top of the first lift. */
    private final GroundPoint top = DEVELOPED.stations().get(LIFT.to()).getPoint();

    /**
     * Create the test.
     */
    ResortEditorTest()
    {
        super();
    }

    /**
     * Get the count of the lifts and of the runs.
     * 
     * @return The counts.
     */
    private List<Integer> count()
    {
        return List.of(editor.getResort().lifts().size(), editor.getResort().runs().size());
    }

    /**
     * Test that the lifts of a generated resort can be drawn, up from any end, with the same type.
     */
    @Test
    void testLiftDrafts()
    {
        assertEquals(0, LIFT.from());
        for (final Lift lift : DEVELOPED.lifts())
        {
            final Station from = DEVELOPED.stations().get(lift.from());
            final Station to = DEVELOPED.stations().get(lift.to());
            final LiftDraft draft = editor.draftLift(to.getPoint(), from.getPoint());

            assertEquals(Problem.NONE, draft.problem());
            assertEquals(from.getPoint(), draft.from().getPoint());
            assertEquals(lift.type(), draft.type());
            assertEquals(lift.length(), draft.length(), 1);
            assertEquals(lift.rise(), draft.rise(), 1);
        }
    }

    /**
     * Test what forbids a lift.
     */
    @Test
    void testLiftProblems()
    {
        final GroundPoint beside = new GroundPoint(town.x() + 100, town.y());
        final GroundPoint far = new GroundPoint(town.x() - 1500, town.y());
        final GroundPoint edge = new GroundPoint(20, top.y());

        assertEquals(Problem.SHORT, editor.draftLift(town, beside).problem());
        assertEquals(Problem.GROUND, editor.draftLift(town, edge).problem());
        assertTrue(List.of(Problem.FLAT, Problem.GROUND).contains(editor.draftLift(town, far).problem()));

        editor.add(editor.draftLift(town, top));
        final LiftDraft same = editor.draftLift(town, top);
        assertEquals(Problem.CROSSING, same.problem());
        assertThrows(IllegalArgumentException.class, () -> editor.add(same));
        assertEquals(List.of(1, 0), count());
    }

    /**
     * Test that a lift across another one is refused, and that lifts from the same station are not.
     */
    @Test
    void testCrossing()
    {
        editor.add(editor.draftLift(town, top));
        final double x = (town.x() + top.x()) / 2;
        final double y = (town.y() + top.y()) / 2;
        final double dx = (top.y() - town.y()) / 4;
        final double dy = (town.x() - top.x()) / 4;
        final Problem problem = editor.draftLift(new GroundPoint(x - dx, y - dy), new GroundPoint(x + dx, y + dy))
                                      .problem();

        assertNotSame(Problem.NONE, problem);

        final long others = DEVELOPED.lifts()
                                     .stream()
                                     .filter(lift -> lift.from() == 0 && lift != LIFT)
                                     .map(lift -> DEVELOPED.stations().get(lift.to()).getPoint())
                                     .filter(point -> editor.draftLift(town, point).problem() == Problem.NONE)
                                     .count();
        assertTrue(others > 0);
    }

    /**
     * Test that a run goes down on the real slopes, has the level of its steepness, and that the player can ask another.
     */
    @Test
    void testRunDrafts()
    {
        final RunDraft draft = editor.draftRun(List.of(top, town), null);

        assertEquals(Problem.NONE, draft.problem());
        assertEquals(Grade.of(draft.profile().steepestSlope()), draft.grade());
        assertTrue(draft.path().getPoint(0).isSame(top));
        assertTrue(draft.path().getPoint(draft.path().size() - 1).isSame(town));
        assertTrue(draft.profile().drop() > 0);
        assertTrue(draft.profile().climb() <= 9);
        assertTrue(draft.path().getLength() >= top.getDistance(town));
    }

    /**
     * Test that a run goes through its bends.
     */
    @Test
    void testBend()
    {
        final RunDraft straight = editor.draftRun(List.of(top, town), null);
        final GroundPoint middle = straight.path().getPoint(straight.path().size() / 2);
        final RunDraft bent = editor.draftRun(List.of(top, middle, town), null);

        assertEquals(Problem.NONE, bent.problem());
        assertTrue(bent.path().getPoint(bent.path().getNearest(middle)).getDistance(middle) < 200);
    }

    /**
     * Test what forbids a run.
     */
    @Test
    void testRunProblems()
    {
        assertEquals(Problem.UPHILL, editor.draftRun(List.of(town, top), null).problem());
        assertEquals(Problem.SHORT, editor.draftRun(List.of(top, top), null).problem());
        final RunDraft refused = editor.draftRun(List.of(town, top), Grade.BLACK);
        assertThrows(IllegalArgumentException.class, () -> editor.add(refused));
    }

    /**
     * Test the links with the town: a lift needs a run back, and a run a lift to its top.
     */
    @Test
    void testAccess()
    {
        assertEquals(0, editor.getAccess().countUnlinked());

        editor.add(editor.draftLift(town, top));
        assertEquals(Access.Link.NO_RETURN, editor.getAccess().getLift(0));

        editor.add(editor.draftRun(List.of(top, town), null));
        assertEquals(Access.Link.LINKED, editor.getAccess().getLift(0));
        assertEquals(Access.Link.LINKED, editor.getAccess().getRun(0));
        assertEquals(1, editor.getResort().runs().get(0).start().station());

        editor.removeLift(0);
        assertEquals(Access.Link.UNREACHED, editor.getAccess().getRun(0));
        assertFalse(editor.getResort().runs().get(0).start().isStation());

        editor.add(editor.draftLift(town, top));
        assertEquals(0, editor.getAccess().countUnlinked(), "The run is linked again to the new lift");
    }

    /**
     * Test that a run that leaves another one is linked to it, and stays without link when the other is removed.
     */
    @Test
    void testBranch()
    {
        editor.add(editor.draftLift(town, top));
        editor.add(editor.draftRun(List.of(top, town), null));
        final Path path = editor.getResort().runs().get(0).path();
        final RunDraft branch = editor.draftRun(List.of(path.getPoint(path.size() / 3), town), null);
        editor.add(branch);

        assertEquals(new RunEnd(RunEnd.NONE, 0), editor.getResort().runs().get(1).start());
        assertEquals(0, editor.getAccess().countUnlinked());

        editor.removeRun(0);
        assertEquals(RunEnd.LOOSE, editor.getResort().runs().get(0).start());
        assertEquals(Access.Link.UNREACHED, editor.getAccess().getRun(0));
        assertEquals(Access.Link.NO_RETURN, editor.getAccess().getLift(0));
    }

    /**
     * Test that the level of a run can be another one than suggested.
     */
    @Test
    void testGrade()
    {
        editor.add(editor.draftRun(List.of(top, town), null));
        final Run before = editor.getResort().runs().get(0);
        final Grade other = before.grade() == Grade.BLACK ? Grade.GREEN : Grade.BLACK;
        editor.setGrade(0, other);

        final Run after = editor.getResort().runs().get(0);
        assertEquals(other, after.grade());
        assertEquals(before.grade(), after.profile().getSuggestedGrade());

        editor.undo();
        assertEquals(before, editor.getResort().runs().get(0));
        final Resort same = editor.getResort();
        editor.setGrade(0, before.grade());
        assertSame(same, editor.getResort(), "The same level is not a change");
    }

    /**
     * Test that each change is undone, the last one first.
     */
    @Test
    void testUndo()
    {
        final Resort empty = editor.getResort();
        assertFalse(editor.isChanged());
        editor.undo();
        assertSame(empty, editor.getResort());

        editor.add(editor.draftLift(town, top));
        editor.add(editor.draftRun(List.of(top, town), null));
        editor.removeLift(0);
        assertEquals(List.of(0, 1), count());
        editor.undo();
        assertEquals(List.of(1, 1), count());
        editor.undo();
        assertEquals(List.of(1, 0), count());
        editor.undo();
        assertSame(empty, editor.getResort());
        assertFalse(editor.isChanged());
    }

    /**
     * Test that what is built is not undone, and is still a plan of the player.
     */
    @Test
    void testSettle()
    {
        editor.add(editor.draftLift(town, top));
        assertTrue(editor.isUndoable());
        editor.settle();
        assertFalse(editor.isUndoable());
        assertTrue(editor.isChanged());

        editor.undo();
        assertEquals(1, editor.getResort().lifts().size());
    }

    /**
     * Test that a generated resort is the same after it was taken apart and linked again, all of it linked to the town.
     */
    @Test
    void testRebuild()
    {
        final Resort rebuilt = new ResortBuilder(DEVELOPED).build();

        assertEquals(DEVELOPED.stations(), rebuilt.stations());
        assertEquals(DEVELOPED.lifts(), rebuilt.lifts());
        assertEquals(DEVELOPED.runs(), rebuilt.runs());
        assertEquals(DEVELOPED.services(), rebuilt.services());
        assertEquals(0, new Access(rebuilt).countUnlinked());
    }
}
