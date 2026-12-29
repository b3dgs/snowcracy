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

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;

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
        planning.choose(Tool.RUN);
        click(getResort().stations().get(1).getPoint());
        click(town);
    }

    /**
     * Test that two clicks place a lift, shown before the second one.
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
        planning.setGrade(other);
        assertEquals(other, planning.getSelectedRun().grade());
        planning.setGrade(null);
        assertEquals(run.grade(), planning.getSelectedRun().grade());

        planning.remove(i -> true, i -> false);
        assertEquals(1, getResort().runs().size());
        planning.remove(i -> false, i -> true);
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
        planning.setGrade(Grade.RED);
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
     * Test that a lift with a mid station is placed with three clicks, and that a step back removes it.
     */
    @Test
    void testMidStation()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.EXPRESS_6, i -> false);
        planning.toggleMiddle(i -> false);
        assertTrue(planning.isBent());
        click(town);
        move(getMiddle());
        assertNull(planning.getLift());
        planning.click();
        assertEquals(2, planning.getPoints().size());
        planning.cancel();
        assertEquals(1, planning.getPoints().size());
        planning.click();
        click(top);

        final Lift lift = getResort().lifts().get(0);
        assertEquals(LiftType.EXPRESS_6, lift.type());
        assertTrue(lift.hasMidStation());
        assertFalse(planning.isBent());
    }

    /**
     * Test that a cabin lift has no middle: asking for one takes back the turn being drawn.
     */
    @Test
    void testStraight()
    {
        planning.choose(Tool.LIFT);
        planning.toggleMiddle(i -> false);
        click(town);
        click(getMiddle());
        planning.setLiftType(LiftType.GONDOLA, i -> false);
        assertFalse(planning.isBent());
        assertEquals(1, planning.getPoints().size());
        planning.toggleMiddle(i -> false);
        assertFalse(planning.isBent());
    }

    /**
     * Test that the lift selected gets another type, a mid station and a straight line again, if it may be changed.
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

        planning.setLiftType(LiftType.EXPRESS_4, i -> true);
        assertEquals(LiftType.EXPRESS_4, planning.getSelectedLift().type());
        planning.setLiftType(LiftType.ROPE_TOW, i -> true);
        assertEquals(LiftType.EXPRESS_4, planning.getSelectedLift().type());
        assertEquals(Problem.LONG, planning.getRefusal());

        planning.toggleMiddle(i -> true);
        assertEquals(Tool.MIDDLE, planning.getTool());
        click(getMiddle());
        assertEquals(Tool.SELECT, planning.getTool());
        assertTrue(planning.getSelectedLift().hasMidStation());
        planning.toggleMiddle(i -> true);
        assertNull(planning.getSelectedLift().middle());

        planning.toggleMiddle(i -> true);
        planning.undo();
        assertEquals(Tool.SELECT, planning.getTool());
        assertNull(planning.getSelectedLift());
    }
}
