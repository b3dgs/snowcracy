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
package com.b3dgs.snowcracy.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.resort.TestTrail;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.TestPark;

/**
 * Test {@link Planning}.
 */
final class PlanningTest
{
    /** The width of the view. */
    private static final int WIDTH = 1280;
    /** The height of the view. */
    private static final int HEIGHT = 800;

    /** The area. */
    private final PisteMap map = TestArea.create(Start.EMPTY);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** The planning. */
    private final Planning planning = new Planning(map.getEditor(), view);
    /** The town. */
    private final GroundPoint town = getResort().stations().get(0).getPoint();
    /** The place of the top of a lift. */
    private final GroundPoint top;

    /**
     * Create the test.
     */
    PlanningTest()
    {
        super();
        final Resort developed = TestArea.create(Start.DEVELOPED).getEditor().getResort();
        top = developed.stations().get(developed.lifts().get(0).to()).getPoint();
    }

    /**
     * Get the resort.
     * 
     * @return The resort.
     */
    private Resort getResort()
    {
        return map.getEditor().getResort();
    }

    /**
     * Move the pointer to a place.
     * 
     * @param point The place.
     */
    private void move(GroundPoint point)
    {
        planning.move(view.getX(point), view.getY(point));
    }

    /**
     * Click a place.
     * 
     * @param point The place.
     */
    private void click(GroundPoint point)
    {
        move(point);
        planning.click();
    }

    /**
     * Place a lift from the town, and a run back.
     */
    private void build()
    {
        planning.choose(Tool.LIFT);
        click(town);
        click(top);
        click(top);
        planning.choose(Tool.RUN);
        click(getResort().stations().get(1).getPoint());
        click(town);
    }

    /**
     * Test that a second click on the same place plans a lift, and not the first one.
     */
    @Test
    void testLift()
    {
        planning.choose(Tool.LIFT);
        click(town);
        assertTrue(planning.isCaught());
        assertEquals(1, planning.getPoints().size());

        move(top);
        assertEquals(Problem.NONE, planning.getLift().problem());
        assertTrue(getResort().lifts().isEmpty());

        planning.click();
        assertTrue(getResort().lifts().isEmpty(), "The first click only places the end");
        assertEquals(LiftStep.CONFIRM, planning.getLiftStep());
        planning.leave();
        assertEquals(Problem.NONE, planning.getLift().problem(), "It stays when the pointer goes away");

        planning.move(view.getX(top) + 3, view.getY(top) - 3);
        assertTrue(planning.isCaught());
        planning.click();
        assertEquals(1, getResort().lifts().size());
        assertEquals(0, getResort().lifts().get(0).from());
        assertEquals(1, planning.getChanges());
        assertTrue(planning.getPoints().isEmpty());
        assertEquals(Tool.LIFT, planning.getTool());
    }

    /**
     * Test that a lift that cannot be placed is not, and tells why.
     */
    @Test
    void testRefused()
    {
        planning.choose(Tool.LIFT);
        click(town);
        click(new GroundPoint(town.x() + 150, town.y() + 50));

        assertTrue(getResort().lifts().isEmpty());
        assertEquals(0, planning.getChanges());
    }

    /**
     * Test that a run starts and ends at stations, and that its level is the suggested one.
     */
    @Test
    void testRun()
    {
        planning.choose(Tool.RUN);
        click(top);
        assertTrue(planning.getPoints().isEmpty(), "A run does not start on the snow");

        build();
        assertEquals(1, getResort().runs().size());
        final Run run = getResort().runs().get(0);
        assertEquals(run.profile().getSuggestedGrade(), run.grade());
        assertEquals(0, map.getEditor().getAccess().countUnlinked());
    }

    /**
     * Test that a click on the snow bends the run, and that each step back removes one point, then puts the tool back.
     */
    @Test
    void testBend()
    {
        build();
        final Path path = getResort().runs().get(0).path();
        final GroundPoint middle = path.getPoint(path.size() / 2);
        planning.undo();
        click(getResort().stations().get(1).getPoint());
        click(middle);
        assertEquals(2, planning.getPoints().size());
        assertTrue(getResort().runs().isEmpty());

        planning.cancel();
        assertEquals(1, planning.getPoints().size());
        planning.cancel();
        assertEquals(Tool.RUN, planning.getTool());
        planning.cancel();
        assertEquals(Tool.SELECT, planning.getTool());
        assertNull(planning.getTarget());
    }

    /**
     * Get the part of a line up to a place.
     * 
     * @param path The line.
     * @param end The place.
     * @return The points, the place last.
     */
    private static List<GroundPoint> getPart(Path path, GroundPoint end)
    {
        final List<GroundPoint> part = new ArrayList<>();
        for (int i = 0; i <= path.getNearest(end); i++)
        {
            part.add(path.getPoint(i));
        }
        return part;
    }

    /**
     * Test that what is placed of a run stays where it is, wherever the pointer goes.
     */
    @Test
    void testLocked()
    {
        build();
        final Path path = getResort().runs().get(0).path();
        final GroundPoint start = getResort().stations().get(1).getPoint();
        final GroundPoint middle = path.getPoint(path.size() / 2);
        planning.undo();
        planning.choose(Tool.RUN);
        planning.choose(Tool.RUN);
        click(start);
        click(middle);
        final GroundPoint placed = planning.getPoints().get(1);
        planning.leave();
        final List<GroundPoint> locked = getPart(planning.getRun().path(), placed);
        assertEquals(0, placed.getDistance(locked.get(locked.size() - 1)), 0.01);

        int found = 0;
        for (int i = path.size() / 2 + 8; i < path.size(); i += 4)
        {
            for (int side = -600; side <= 600; side += 300)
            {
                move(new GroundPoint(path.getX(i) + side, path.getY(i)));
                assertEquals(locked, getPart(planning.getRun().path(), placed));
                found += planning.getRun().problem() == Problem.NONE ? 1 : 0;
            }
        }
        assertTrue(found > 5, "It goes on to most places");
        move(start);
        assertEquals(Problem.UPHILL, planning.getRun().problem());
        assertEquals(locked, getPart(planning.getRun().path(), placed));
    }

    /**
     * Get the points of a run that can be seen.
     * 
     * @param path The line of the run.
     * @return The points.
     */
    private List<GroundPoint> getSeen(Path path)
    {
        final List<GroundPoint> seen = new ArrayList<>();
        for (int i = 0; i < path.size(); i++)
        {
            if (view.isVisible(path.getPoint(i)))
            {
                seen.add(path.getPoint(i));
            }
        }
        return seen;
    }

    /**
     * Test that two clicks along a run place snow cannons, that they are changed, and removed with their run.
     */
    @Test
    void testCannons()
    {
        build();
        final List<GroundPoint> seen = getSeen(getResort().runs().get(0).path());
        final GroundPoint first = seen.get(seen.size() / 4);
        final GroundPoint last = seen.get(seen.size() * 3 / 4);
        planning.choose(Tool.CANNONS);
        click(new GroundPoint(200, 200));
        assertTrue(planning.getPoints().isEmpty(), "Snow cannons stand beside a run");

        click(first);
        assertFalse(planning.getPoints().isEmpty());
        planning.cancel();
        assertTrue(planning.getPoints().isEmpty());
        click(first);
        move(last);
        assertTrue(planning.getCannons().line().getCount() > 1);
        planning.click();
        assertEquals(1, getResort().cannons().size());
        final CannonLine line = getResort().cannons().get(0);
        assertEquals(CannonType.FAN_GUN, line.type());
        assertEquals(CannonMode.AUTOMATIC, line.mode());

        click(first);
        move(last);
        assertEquals(Problem.TAKEN, planning.getCannons().problem());
        planning.click();
        assertEquals(1, getResort().cannons().size());

        planning.choose(Tool.SELECT);
        planning.cancel();
        final List<GroundPoint> places = new ArrayList<>(line.getPlaces());
        places.removeIf(place -> !view.isVisible(place));
        click(places.get(places.size() / 2));
        assertEquals(new Selection(Selection.Kind.CANNONS, 0), planning.getSelection());
        planning.setCannonType(CannonType.LANCE, i -> false);
        assertEquals(CannonType.FAN_GUN, planning.getSelectedCannons().type());
        planning.setCannonType(CannonType.LANCE, i -> true);
        assertEquals(CannonType.LANCE, planning.getSelectedCannons().type());
        assertTrue(planning.getSelectedCannons().getCount() > line.getCount());
        planning.setCannonMode(CannonMode.STOPPED);
        assertEquals(CannonMode.STOPPED, planning.getSelectedCannons().mode());

        planning.remove(i -> true, i -> true, i -> false, i -> false, i -> false);
        assertEquals(1, getResort().cannons().size());
        planning.remove(i -> false, i -> false, i -> true, i -> false, i -> false);
        assertTrue(getResort().cannons().isEmpty());
        planning.undo();
        assertEquals(1, getResort().cannons().size());
        map.getEditor().removeRun(0);
        assertTrue(getResort().cannons().isEmpty(), "Snow cannons go away with their run");
    }

    /**
     * Test that a snow factory takes one click.
     */
    @Test
    void testFactory()
    {
        build();
        final List<GroundPoint> seen = getSeen(getResort().runs().get(0).path());
        planning.choose(Tool.CANNONS);
        planning.setCannonType(CannonType.SNOW_FACTORY, i -> false);
        planning.setCannonMode(CannonMode.FULL);
        click(seen.get(seen.size() / 2));
        assertEquals(1, getResort().cannons().size());
        assertEquals(CannonType.SNOW_FACTORY, getResort().cannons().get(0).type());
        assertEquals(CannonMode.FULL, getResort().cannons().get(0).mode());
        assertEquals(1, getResort().cannons().get(0).getPlaces().size());
    }

    /**
     * Test that a run is selected, given another level, then the suggested one, and removed.
     */
    @Test
    void testSelection()
    {
        build();
        planning.choose(Tool.SELECT);
        final Run run = getResort().runs().get(0);
        final Path path = run.path();
        int index = path.size() / 2;
        while (!view.isVisible(path.getPoint(index)))
        {
            index++;
        }
        click(path.getPoint(index));
        assertEquals(new Selection(false, 0), planning.getSelection());

        final Grade other = run.grade() == Grade.BLACK ? Grade.GREEN : Grade.BLACK;
        planning.setGrade(other, i -> false);
        assertEquals(other, planning.getSelectedRun().grade());
        planning.setGrade(null, i -> false);
        assertEquals(run.grade(), planning.getSelectedRun().grade());

        planning.remove(i -> true, i -> false, i -> false, i -> false, i -> false);
        assertEquals(1, getResort().runs().size());
        planning.remove(i -> false, i -> true, i -> false, i -> false, i -> false);
        assertTrue(getResort().runs().isEmpty());
        assertNull(planning.getSelection());

        planning.undo();
        assertEquals(1, getResort().runs().size());

        planning.move(1, 1);
        planning.click();
        assertNull(planning.getSelection());
    }

    /**
     * Test that the level asked for the next runs is the one they get.
     */
    @Test
    void testWished()
    {
        planning.choose(Tool.RUN);
        planning.setGrade(Grade.RED, i -> false);
        assertEquals(Grade.RED, planning.getWished());
        build();

        assertEquals(1, getResort().runs().size());
        assertEquals(Grade.RED, getResort().runs().get(0).grade());
    }

    /**
     * Test that what is drawn stays when the display takes another size.
     */
    @Test
    void testView()
    {
        planning.choose(Tool.LIFT);
        click(town);
        final int revision = planning.getRevision();
        planning.setView(TestArea.open(map, WIDTH / 2, HEIGHT / 2));

        assertEquals(1, planning.getPoints().size());
        assertNull(planning.getTarget());
        assertNotEquals(revision, planning.getRevision());
        assertFalse(map.getEditor().isChanged());
    }

    /**
     * Get a place near the middle of the lift.
     * 
     * @return The place.
     */
    private GroundPoint getMiddle()
    {
        return new GroundPoint((town.x() + top.x()) / 2, (town.y() + top.y()) / 2);
    }

    /**
     * Get a place beside the line from the town to the top of the lift.
     * 
     * @param along How far along it, 1 at the top.
     * @param aside How far beside it, for its length.
     * @return The place.
     */
    private GroundPoint getPlace(double along, double aside)
    {
        final double x = top.x() - town.x();
        final double y = top.y() - town.y();
        return new GroundPoint(town.x() + along * x + aside * y, town.y() + along * y - aside * x);
    }

    /**
     * Test that a chairlift gets a mid station where the player goes on, and that a step back removes the last point.
     */
    @Test
    void testMidStation()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.EXPRESS_6, i -> false);
        click(town);
        click(getMiddle());
        assertEquals(2, planning.getPoints().size());
        move(top);
        assertEquals(LiftStep.STATION, planning.getLiftStep());
        planning.click();
        assertEquals(3, planning.getPoints().size());
        planning.cancel();
        assertEquals(2, planning.getPoints().size());
        planning.click();

        click(getPlace(0.98, 0.1));
        assertEquals(LiftStep.FULL, planning.getLiftStep(), "There is one mid station only");
        assertEquals(3, planning.getPoints().size());
        assertTrue(getResort().lifts().isEmpty());
        click(top);
        final Lift lift = getResort().lifts().get(0);
        assertEquals(LiftType.EXPRESS_6, lift.type());
        assertTrue(lift.hasMidStation());
        assertTrue(planning.getPoints().isEmpty());
    }

    /**
     * Test that a ski lift turns where the player goes on with enough of an angle, and that no point placed moves.
     */
    @Test
    void testTurn()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.PLATTER, i -> false);
        click(town);
        final GroundPoint near = getPlace(0.3, 0);
        click(near);
        final List<GroundPoint> placed = planning.getPoints();
        assertEquals(2, placed.size());

        move(getPlace(0.6, 0));
        assertEquals(Problem.TURN, planning.getLift().problem());
        assertEquals(placed.get(1), planning.getLift().middle().getPoint());
        planning.click();
        assertEquals(placed, planning.getPoints());
        move(getPlace(0.5, 0.2));
        assertEquals(LiftStep.TURN, planning.getLiftStep());
        assertEquals(45, planning.getLift().getTurn(), 5);
        assertEquals(3, planning.getLift().getLine().size());
    }

    /**
     * Test that a lift keeps its mid station when its type becomes one with cabins.
     */
    @Test
    void testCabins()
    {
        planning.choose(Tool.LIFT);
        click(town);
        click(getMiddle());
        click(top);
        assertEquals(3, planning.getPoints().size());
        planning.setLiftType(LiftType.GONDOLA, i -> false);
        final List<GroundPoint> placed = planning.getPoints();
        assertEquals(3, placed.size());

        click(getPlace(0.95, 0.1));
        assertEquals(LiftStep.FULL, planning.getLiftStep());
        assertEquals(placed, planning.getPoints());
        assertEquals(Problem.NONE, planning.getLift().problem(), "It is drawn as it is");
        click(top);
        assertEquals(1, getResort().lifts().size());
        assertTrue(getResort().lifts().get(0).hasMidStation());
    }

    /**
     * Test that a moving carpet stops at its second point: it has nothing in its middle.
     */
    @Test
    void testCarpet()
    {
        final LiftDraft carpet = TestArea.findCarpet(planning.getEditor());
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.CARPET, i -> true);
        click(carpet.from().getPoint());
        assertEquals(LiftStep.END, planning.getLiftStep());
        click(carpet.to().getPoint());
        assertEquals(LiftStep.CONFIRM, planning.getLiftStep());
        click(new GroundPoint(carpet.to().x() + 200, carpet.to().y()));
        assertEquals(LiftStep.FULL, planning.getLiftStep());
        assertTrue(getResort().lifts().isEmpty());
        click(carpet.to().getPoint());
        click(carpet.to().getPoint());
        assertEquals(LiftType.CARPET, getResort().lifts().get(0).type());
    }

    /**
     * Test that the lift selected gets another type, if it may be changed and the type suits it.
     */
    @Test
    void testChangeLift()
    {
        build();
        planning.choose(Tool.SELECT);
        click(getMiddle());
        final Lift before = planning.getSelectedLift();
        planning.setLiftType(LiftType.CHAIR_2, i -> false);
        assertEquals(before, planning.getSelectedLift());

        planning.setLiftType(LiftType.EXPRESS_6, i -> true);
        assertEquals(LiftType.EXPRESS_6, planning.getSelectedLift().type());
        planning.setLiftType(LiftType.ROPE_TOW, i -> true);
        assertEquals(LiftType.EXPRESS_6, planning.getSelectedLift().type());
        assertEquals(Problem.LONG, planning.getRefusal());

        planning.undo();
        assertNull(planning.getSelectedLift());
        assertEquals(before, getResort().lifts().get(0));
    }

    /**
     * Test that the snowpark is placed on a run with one click, that its sign is then found, and that it is moved.
     */
    @Test
    void testPark()
    {
        planning.choose(Tool.SNOWPARK);
        planning.move(1, 1);
        planning.click();
        assertFalse(planning.getParkTool().isOnSign(), "There is no snowpark on this map");

        final ParkEditor park = new ParkEditor(TestArea.TERRAIN, TestPark.RULES, this::getResort);
        planning.getParkTool().setPark(park);
        build();
        planning.choose(Tool.SNOWPARK);
        click(new GroundPoint(town.x() + 900, town.y() + 700));
        assertNull(planning.getParkTool().getSite());
        assertFalse(park.isPlaced());

        final GroundPoint place = TestPark.find(park, getResort(), 0).getPlace();
        click(place);
        assertTrue(park.isPlaced());
        assertEquals(Tool.SELECT, planning.getTool());
        move(park.getSign());
        assertTrue(planning.getParkTool().isOnSign());
        planning.move(1, 1);
        assertFalse(planning.getParkTool().isOnSign());
    }

    /**
     * Test that what is built is made a ski route, or the opposite, only in the works season.
     */
    @Test
    void testRoute()
    {
        planning.choose(Tool.RUN);
        planning.setGrade(Grade.ROUTE, i -> false);
        build();
        planning.choose(Tool.SELECT);
        final Path path = getResort().runs().get(0).path();
        int index = path.size() / 2;
        while (!view.isVisible(path.getPoint(index)))
        {
            index++;
        }
        click(path.getPoint(index));
        planning.setGrade(Grade.RED, i -> false);
        assertEquals(Grade.ROUTE, planning.getSelectedRun().grade());
        planning.setGrade(null, i -> false);
        assertEquals(Grade.ROUTE, planning.getSelectedRun().grade());
        planning.setGrade(Grade.RED, i -> true);
        assertEquals(Grade.RED, planning.getSelectedRun().grade());
        planning.setGrade(Grade.ROUTE, i -> false);
        assertEquals(Grade.RED, planning.getSelectedRun().grade());
        planning.setGrade(Grade.BLUE, i -> false);
        assertEquals(Grade.BLUE, planning.getSelectedRun().grade(), "Another level is no work");
    }

    /**
     * Test that a click on the first point closes the loop of a cross-country ski trail, and that it is then selected and
     * removed.
     */
    @Test
    void testTrail()
    {
        final List<GroundPoint> points = TestTrail.findPoints(map.getEditor());
        planning.choose(Tool.NORDIC);
        click(points.get(0));
        assertNull(planning.getEnd(), "There is no loop with a single point");
        click(points.get(1));
        click(points.get(2));
        assertEquals(3, planning.getPoints().size());
        assertFalse(planning.getTrail().closed());
        planning.cancel();
        assertEquals(2, planning.getPoints().size());
        click(points.get(2));

        move(points.get(0));
        assertTrue(planning.isCaught());
        assertTrue(planning.getTrail().closed());
        assertTrue(getResort().trails().isEmpty());
        planning.click();
        assertEquals(1, getResort().trails().size());
        assertTrue(planning.getPoints().isEmpty());

        planning.choose(Tool.SELECT);
        final Path path = getResort().trails().get(0).path();
        click(path.getPoint(path.size() / 2));
        assertEquals(new Selection(Selection.Kind.TRAIL, 0), planning.getSelection());
        planning.remove(i -> true, i -> true, i -> true, i -> false, i -> false);
        assertEquals(1, getResort().trails().size());
        planning.remove(i -> false, i -> false, i -> false, i -> true, i -> false);
        assertTrue(getResort().trails().isEmpty());
        planning.undo();
        assertEquals(1, getResort().trails().size());
    }

    /**
     * Test that the clicks place the turns of a blasting line, that a click on the last one plans it, and that it is then
     * selected and removed.
     */
    @Test
    void testBlast()
    {
        final PisteMap developed = TestArea.create(Start.DEVELOPED);
        final MapView shown = TestArea.open(developed, WIDTH, HEIGHT);
        final Planning drawn = new Planning(developed.getEditor(), shown);
        final List<GroundPoint> ends = TestBlast.findEnds(developed.getEditor(),
                                                          TestArea.TERRAIN,
                                                          line -> line.drops().size());
        final GroundPoint last = ends.get(1);
        drawn.choose(Tool.LIFT);
        drawn.choose(Tool.BLAST);
        drawn.choose(Tool.BLAST);
        assertEquals(Tool.BLAST, drawn.getTool(), "It stays in hand");
        drawn.move(shown.getX(ends.get(0)), shown.getY(ends.get(0)));
        drawn.click();
        assertNull(drawn.getEnd());
        drawn.move(shown.getX(last), shown.getY(last));
        assertEquals(Problem.NONE, drawn.getBlast().problem());
        drawn.click();
        assertEquals(2, drawn.getPoints().size());
        assertTrue(drawn.isCaught(), "On the end");
        final GroundPoint far = developed.getEditor().getResort().stations().get(0).getPoint();
        drawn.move(shown.getX(far), shown.getY(far));
        assertTrue(drawn.isStopped());
        drawn.cancel();
        assertEquals(1, drawn.getPoints().size());
        drawn.move(shown.getX(last), shown.getY(last));
        drawn.click();
        drawn.click();
        final Resort resort = developed.getEditor().getResort();
        assertEquals(1, resort.blasts().size());
        assertTrue(drawn.getPoints().isEmpty());

        drawn.setLiftType(null, i -> true);
        assertEquals(Tool.LIFT, drawn.getTool(), "Back to the lifts");
        drawn.choose(Tool.BLAST);
        drawn.choose(Tool.LIFT);
        assertEquals(Tool.SELECT, drawn.getTool(), "The button of the lifts puts it down");
        drawn.move((shown.getX(ends.get(0)) * 9 + shown.getX(last)) / 10,
                   (shown.getY(ends.get(0)) * 9 + shown.getY(last)) / 10);
        drawn.click();
        assertEquals(new Selection(Selection.Kind.BLAST, 0), drawn.getSelection());
        assertEquals(resort.blasts().get(0), BlastTool.getSelected(drawn));
        drawn.remove(i -> true, i -> true, i -> true, i -> true, i -> false);
        assertEquals(1, developed.getEditor().getResort().blasts().size());
        drawn.remove(i -> false, i -> false, i -> false, i -> false, i -> true);
        assertTrue(developed.getEditor().getResort().blasts().isEmpty());
    }
}
