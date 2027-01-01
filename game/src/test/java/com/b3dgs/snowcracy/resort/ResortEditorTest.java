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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.panorama.Panorama;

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
     * Test that snow cannons take their place along a run: not twice, but on each run, and beside a snow factory.
     */
    @Test
    void testCannons()
    {
        final ResortEditor other = TestArea.create(Start.DEVELOPED).getEditor();
        final Path first = other.getResort().runs().get(0).path();
        final int last = first.size() - 1;
        final CannonDraft draft = other.draftCannons(first, last, 0, CannonType.FAN_GUN, CannonMode.AUTOMATIC);
        assertEquals(Problem.NONE, draft.problem());
        assertEquals(0, draft.line().from());
        assertEquals(last, draft.line().to());
        assertEquals(draft.line().getCount(), draft.line().getPlaces().size());
        assertEquals(first.getDistance(last), draft.line().getReach(), 0.001);
        other.add(draft);

        final CannonDraft second = other.draftCannons(first, 0, 1, CannonType.LANCE, CannonMode.FULL);
        assertEquals(Problem.TAKEN, second.problem());
        assertThrows(IllegalArgumentException.class, () -> other.add(second));
        other.add(other.draftCannons(first, last, 0, CannonType.SNOW_FACTORY, CannonMode.FULL));
        final List<Run> groomed = other.getResort().runs().stream().filter(run -> !run.grade().isRoute()).toList();
        for (final Run run : groomed.subList(1, groomed.size()))
        {
            final Path path = run.path();
            other.add(other.draftCannons(path, 0, path.size() - 1, CannonType.LANCE, CannonMode.AUTOMATIC));
        }
        final int count = groomed.size();
        assertEquals(1 + count, other.getResort().cannons().size());
        assertSame(other.getResort().runs().get(1), other.getResort().getRun(other.getResort().cannons().get(2)));

        other.removeRun(0);
        assertEquals(count - 1, other.getResort().cannons().size(), "Only the cannons of the run go away");
        other.undo();
        assertEquals(1 + count, other.getResort().cannons().size());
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
            final LiftDraft draft = editor.draftLift(List.of(to.getPoint(), from.getPoint()), null);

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
        final GroundPoint beside = new GroundPoint(town.x() + 50, town.y());
        final GroundPoint far = new GroundPoint(town.x() - 1500, town.y());
        final GroundPoint edge = new GroundPoint(20, top.y());

        assertEquals(Problem.SHORT, editor.draftLift(List.of(town, beside), null).problem());
        assertEquals(Problem.GROUND, editor.draftLift(List.of(town, edge), null).problem());
        assertTrue(List.of(Problem.FLAT, Problem.GROUND)
                       .contains(editor.draftLift(List.of(town, far), null).problem()));

        editor.add(editor.draftLift(List.of(town, top), null));
        final LiftDraft same = editor.draftLift(List.of(town, top), null);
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
        editor.add(editor.draftLift(List.of(town, top), null));
        final double x = (town.x() + top.x()) / 2;
        final double y = (town.y() + top.y()) / 2;
        final double dx = (top.y() - town.y()) / 4;
        final double dy = (town.x() - top.x()) / 4;
        final Problem problem = editor.draftLift(List.of(new GroundPoint(x - dx, y - dy),
                                                        new GroundPoint(x + dx, y + dy)),
                                                null)
                                      .problem();

        assertNotSame(Problem.NONE, problem);

        final long others = DEVELOPED.lifts()
                                     .stream()
                                     .filter(lift -> lift.from() == 0 && lift != LIFT)
                                     .map(lift -> List.of(town, DEVELOPED.stations().get(lift.to()).getPoint()))
                                     .filter(line -> editor.draftLift(line, null).problem() == Problem.NONE)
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

        editor.add(editor.draftLift(List.of(town, top), null));
        assertEquals(Access.Link.NO_RETURN, editor.getAccess().getLift(0));

        editor.add(editor.draftRun(List.of(top, town), null));
        assertEquals(Access.Link.LINKED, editor.getAccess().getLift(0));
        assertEquals(Access.Link.LINKED, editor.getAccess().getRun(0));
        assertEquals(1, editor.getResort().runs().get(0).start().station());

        editor.removeLift(0);
        assertEquals(Access.Link.UNREACHED, editor.getAccess().getRun(0));
        assertFalse(editor.getResort().runs().get(0).start().isStation());

        editor.add(editor.draftLift(List.of(town, top), null));
        assertEquals(0, editor.getAccess().countUnlinked(), "The run is linked again to the new lift");
    }

    /**
     * Test that a run that leaves another one is linked to it, and stays without link when the other is removed.
     */
    @Test
    void testBranch()
    {
        editor.add(editor.draftLift(List.of(town, top), null));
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

        editor.add(editor.draftLift(List.of(town, top), null));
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
        editor.add(editor.draftLift(List.of(town, top), null));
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

    /**
     * Get a point beside the middle of the first lift.
     * 
     * @param share How far from the line, in shares of half its length.
     * @return The point: the line turns there by twice the angle whose tangent is the share.
     */
    private GroundPoint getMiddle(double share)
    {
        return new GroundPoint((town.x() + top.x() + (top.y() - town.y()) * share) / 2,
                               (town.y() + top.y() - (top.x() - town.x()) * share) / 2);
    }

    /**
     * Test that the type asked is the one of the lift, and that each type has its limits.
     */
    @Test
    void testTypes()
    {
        final List<GroundPoint> line = List.of(town, top);
        for (final LiftType type : LiftType.values())
        {
            final LiftDraft draft = editor.draftLift(line, type);
            assertEquals(type, draft.type());
            assertTrue(type == LiftType.ROPE_TOW
                       || type.getFigures().maxLength() > LiftType.ROPE_TOW.getFigures().maxLength());
            final Problem far = type.getFamily().hasMidStation() ? Problem.SECTION : Problem.LONG;
            assertEquals(draft.length() > type.getFigures().maxLength(), draft.problem() == far);
        }
        assertEquals(Problem.LONG, editor.draftLift(line, LiftType.ROPE_TOW).problem());
        assertEquals(Problem.NONE, editor.draftLift(line, LiftType.CABLE_CAR).problem());
    }

    /**
     * Test the types suggested, from the shortest lift to the longest.
     */
    @Test
    void testSuggestedTypes()
    {
        assertEquals(LiftType.CARPET, LiftType.of(200, 20, true));
        assertEquals(LiftType.CARPET, LiftType.of(390, 40, true));
        assertEquals(LiftType.ROPE_TOW, LiftType.of(200, 20, false));
        assertEquals(LiftType.PLATTER, LiftType.of(300, 90, true));
        assertEquals(LiftType.PLATTER, LiftType.of(600, 150, false));
        assertEquals(LiftType.CHAIR_3, LiftType.of(600, 400, false));
        assertEquals(LiftType.CHAIR_4, LiftType.of(1200, 300, false));
        assertEquals(LiftType.EXPRESS_4, LiftType.of(1800, 300, false));
        assertEquals(LiftType.EXPRESS_6, LiftType.of(2800, 600, false));
        assertEquals(LiftType.GONDOLA, LiftType.of(1800, 500, true));
        assertEquals(LiftType.GONDOLA, LiftType.of(4000, 900, false));
        assertEquals(LiftType.CABLE_CAR, LiftType.of(6000, 1200, false));
    }

    /**
     * Test that a moving carpet is suggested beside the town, on a gentle slope only, and never turns.
     */
    @Test
    void testCarpet()
    {
        final LiftDraft carpet = TestArea.findCarpet(editor);
        assertTrue(carpet.rise() / carpet.length() <= LiftType.CARPET.getFigures().maxSlope());
        final List<GroundPoint> line = List.of(carpet.from().getPoint(), carpet.to().getPoint());
        final double slope = carpet.rise() / line.get(0).getDistance(line.get(1));
        assertEquals(slope <= 0.15, editor.draftLift(line, null).type() == LiftType.CARPET);

        assertFalse(LiftFamily.CARPET.hasMiddle());
        assertTrue(LiftFamily.SURFACE.hasMiddle());
        for (int degrees = 0; degrees <= 90; degrees++)
        {
            assertFalse(LiftFamily.CARPET.isTurn(degrees));
        }
        editor.add(carpet);
        assertFalse(editor.getResort().lifts().get(0).hasMidStation());
        assertTrue(editor.getResort().services().stream().allMatch(service -> service.station() == 0),
                   "No restaurant at the top of a moving carpet");
    }

    /**
     * Test that a surface lift turns by 30 to 90 degrees, and the other ones by less.
     */
    @Test
    void testTurns()
    {
        for (final double share : new double[]
        {
            0, 0.1, 0.4, 0.8, 1.2
        })
        {
            final double angle = Math.toDegrees(2 * Math.atan(share));
            final List<GroundPoint> line = List.of(town, getMiddle(share), top);
            final LiftDraft surface = editor.draftLift(line, LiftType.PLATTER);
            assertEquals(angle, surface.getTurn(), 0.1);
            if (surface.problem() != Problem.GROUND)
            {
                assertEquals(angle < 30 || angle > 90, surface.problem() == Problem.TURN);
                assertEquals(angle > 30, editor.draftLift(line, LiftType.CHAIR_4).problem() == Problem.TURN);
                assertEquals(angle > 30, editor.draftLift(line, LiftType.GONDOLA).problem() == Problem.TURN);
                final LiftFamily suggested = editor.draftLift(line, null).type().getFamily();
                assertEquals(angle < 30 ? LiftFamily.CHAIR : LiftFamily.SURFACE, suggested);
            }
        }
    }

    /**
     * Test that skiers get on and off at a mid station: a run from there brings them back when the top has none.
     */
    @Test
    void testMidStation()
    {
        final GroundPoint middle = getMiddle(0.05);
        editor.add(editor.draftLift(List.of(top, middle, town), LiftType.EXPRESS_6));
        final Lift lift = editor.getResort().lifts().get(0);
        assertTrue(lift.hasMidStation());
        assertEquals(List.of(town, middle, top), editor.getResort().getLine(lift));
        assertEquals(middle, editor.getResort().stations().get(lift.mid()).getPoint());

        editor.add(editor.draftRun(List.of(middle, town), null));
        assertEquals(lift.mid(), editor.getResort().runs().get(0).start().station());
        assertEquals(Access.Link.LINKED, editor.getAccess().getRun(0));
        assertEquals(Access.Link.NO_RETURN, editor.getAccess().getLift(0));

        editor.setLift(0, editor.redraftLift(0, LiftType.EXPRESS_4));
        assertEquals(LiftType.EXPRESS_4, editor.getResort().lifts().get(0).type());
        assertTrue(editor.getResort().lifts().get(0).hasMidStation());
        assertEquals(lift.name(), editor.getResort().lifts().get(0).name());
        assertEquals(Problem.TURN, editor.redraftLift(0, LiftType.PLATTER).problem(), "A ski lift turns more");
        editor.undo();
        assertEquals(lift, editor.getResort().lifts().get(0));
    }

    /**
     * Test that the greatest length of a type is between two stations: a mid station lets a lift go farther, but the
     * turn of a ski lift does not.
     */
    @Test
    void testSections()
    {
        final double x = top.x() - town.x();
        final double y = top.y() - town.y();
        final double share = 1.2 * LiftType.CHAIR_4.getFigures().maxLength() / Math.sqrt(x * x + y * y);
        final GroundPoint end = new GroundPoint(town.x() + share * x, town.y() + share * y);
        final GroundPoint middle = new GroundPoint((town.x() + end.x()) / 2, (town.y() + end.y()) / 2);

        assertEquals(Problem.SECTION, editor.draftLift(List.of(town, end), LiftType.CHAIR_4).problem());
        final LiftDraft draft = editor.draftLift(List.of(town, middle, end), LiftType.CHAIR_4);
        assertTrue(draft.length() > LiftType.CHAIR_4.getFigures().maxLength());
        assertNotEquals(Problem.SECTION, draft.problem());

        final GroundPoint near = new GroundPoint(town.x() + 0.1 * x, town.y() + 0.1 * y);
        assertEquals(Problem.SECTION, editor.draftLift(List.of(town, near, end), LiftType.CHAIR_4).problem());

        final GroundPoint corner = new GroundPoint(town.x() + 200, town.y());
        final GroundPoint far = new GroundPoint(town.x() + 200, town.y() + 200);
        assertTrue(corner.getDistance(far) < LiftType.ROPE_TOW.getFigures().maxLength());
        final Problem bent = editor.draftLift(List.of(town, corner, far), LiftType.ROPE_TOW).problem();
        assertTrue(bent == Problem.LONG || bent == Problem.GROUND, bent.name());
    }

    /**
     * Test that cabins bring skiers down from the top and from the mid station.
     */
    @Test
    void testCabinStation()
    {
        final GroundPoint middle = getMiddle(0.05);
        editor.add(editor.draftLift(List.of(town, middle, top), LiftType.GONDOLA));
        assertTrue(editor.getResort().lifts().get(0).hasMidStation());
        assertEquals(Access.Link.NO_RETURN, editor.getAccess().getLift(0), "A run is planned back to the town");
        editor.add(editor.draftRun(List.of(top, middle), null));

        final Access cabins = new Access(editor.getResort(), i -> true, i -> true, -1);
        assertEquals(Access.Link.LINKED, cabins.getLift(0));
        assertEquals(Access.Link.LINKED, cabins.getRun(0), "A cabin goes down from there");
    }

    /**
     * Test that the type of a lift is changed, unless the new one does not suit it.
     */
    @Test
    void testOtherType()
    {
        editor.add(editor.draftLift(List.of(town, top), null));
        editor.setLift(0, editor.redraftLift(0, LiftType.CABLE_CAR));
        assertEquals(LiftType.CABLE_CAR, editor.getResort().lifts().get(0).type());

        final LiftDraft refused = editor.redraftLift(0, LiftType.ROPE_TOW);
        assertThrows(IllegalArgumentException.class, () -> editor.setLift(0, refused));
        assertEquals(LiftType.CABLE_CAR, editor.getResort().lifts().get(0).type());
    }

    /**
     * Test that a lift that crosses another one already, as in a generated resort, still takes another type.
     */
    @Test
    void testOtherTypeAcross()
    {
        editor.add(editor.draftLift(List.of(town, top), null));
        final Resort one = editor.getResort();
        final Lift lift = one.lifts().get(0);
        final Resort two = new Resort(one.name(),
                                      one.stations(),
                                      List.of(lift, lift),
                                      one.runs(),
                                      one.services(),
                                      one.town(),
                                      one.peaks());
        final Panorama panorama = new Panorama(TestArea.TERRAIN, 640, 400);
        final ResortEditor other = new ResortPlanner(TestArea.TERRAIN, panorama).createEditor(two);

        assertEquals(Problem.NONE, other.redraftLift(0, LiftType.CABLE_CAR).problem());
    }

    /**
     * Test that a ski route is drawn when asked only, goes down any slope, and costs much less than a run.
     */
    @Test
    void testRoute()
    {
        final RunDraft run = editor.draftRun(List.of(top, town), null);
        assertFalse(run.grade().isRoute());
        final RunDraft route = editor.draftRun(List.of(top, town), Grade.ROUTE);
        assertEquals(Problem.NONE, route.problem());
        assertEquals(Grade.ROUTE, route.grade());
        editor.add(route);
        assertEquals(Grade.ROUTE, editor.getResort().runs().get(0).grade());
        final Prices prices = Prices.load(Game.createResources());
        final double length = route.profile().length();
        assertTrue(10 * prices.getRunCost(Grade.ROUTE, length) < prices.getRunCost(Grade.BLACK, length));
    }

    /**
     * Test that a ski route has no snow cannons: none can be placed, and a run made one loses its own until the undo.
     */
    @Test
    void testRouteCannons()
    {
        editor.add(editor.draftRun(List.of(top, town), null));
        final Path path = editor.getResort().runs().get(0).path();
        editor.add(editor.draftCannons(path, 0, 5, CannonType.LANCE, CannonMode.AUTOMATIC));
        editor.setGrade(0, Grade.ROUTE);
        assertTrue(editor.getResort().cannons().isEmpty());
        final CannonDraft draft = editor.draftCannons(path, 0, 5, CannonType.LANCE, CannonMode.AUTOMATIC);
        assertEquals(Problem.ROUTE, draft.problem());

        editor.undo();
        assertEquals(1, editor.getResort().cannons().size());
    }
}
