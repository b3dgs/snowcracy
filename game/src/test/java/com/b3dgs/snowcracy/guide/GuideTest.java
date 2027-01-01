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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Tests what the guide tells a new player.
 */
final class GuideTest
{
    /** The width of the picture. */
    private static final int WIDTH = 1280;
    /** The height of the picture. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.1;
    /** More steps than a search or a winter needs. */
    private static final int MANY = 100_000;

    /** The area. */
    private final PisteMap map = TestArea.create(Start.EMPTY);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, false);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** What the player does. */
    private final Planning planning = new Planning(map.getEditor(), view);
    /** The guide. */
    private final Guide guide = new Guide();

    /**
     * Create the test.
     */
    GuideTest()
    {
        super();
    }

    /**
     * Get what is told now.
     * 
     * @return The advice.
     */
    private Advice ask()
    {
        guide.update(STEP, planning, season);
        return guide.getAdvice();
    }

    /**
     * Search the first lift to the end.
     */
    private void search()
    {
        for (int i = 0; i < MANY && guide.getLiftTop() == null; i++)
        {
            guide.update(STEP, planning, season);
        }
        assertNotNull(guide.getLiftTop());
    }

    /**
     * Click a place.
     * 
     * @param place The place.
     * @param miss How far the pointer is from it, in pixels.
     */
    private void click(GroundPoint place, double miss)
    {
        planning.move(view.getX(place) + miss, view.getY(place));
        planning.click();
    }

    /**
     * Do what the guide tells until the time can run.
     */
    private void follow()
    {
        final GroundPoint town = Guide.getTown(planning);
        search();
        planning.choose(Tool.LIFT);
        assertEquals(Advice.LIFT_START, ask());
        click(town, 0);
        assertEquals(Advice.LIFT_END, ask());
        click(guide.getLiftTop(), 3);
        assertEquals(Advice.LIFT_PLAN, ask());
        assertEquals(guide.getLiftTop(), planning.getEnd(), "The pointer catches the end proposed");
        click(guide.getLiftTop(), 0);
        assertEquals(1, planning.getEditor().getResort().lifts().size());
        assertEquals(Advice.RUN, ask());
        assertNotNull(guide.getWay());
        planning.choose(Tool.RUN);
        assertEquals(Advice.RUN_START, ask());
        click(guide.getRunTop(), 0);
        assertEquals(Advice.RUN_END, ask());
        click(town, 0);
        assertEquals(1, planning.getEditor().getResort().runs().size());
        season.refresh();
        assertEquals(Advice.TIME, ask());
    }

    /**
     * Test the way of a new player who follows the guide, from the first lift until the guide leaves.
     */
    @Test
    void testFollow()
    {
        assertEquals(Advice.LIFT, ask());
        follow();
        season.setSpeed(Pace.FLYING);
        assertNull(ask(), "Nothing to do while the works go on");
        assertEquals(Tool.SELECT, planning.getTool(), "The days fly by without a tool");
        assertFalse(guide.meet(), "Nobody is there yet");
        for (int i = 0; i < MANY && !season.isPaused(); i++)
        {
            TestArea.pass(season);
        }
        assertEquals(Advice.WINTER, ask());
        season.togglePause();
        for (int i = 0; i < MANY && ask() != Advice.SKIERS; i++)
        {
            assertEquals(Advice.SNOW, guide.getAdvice());
            TestArea.pass(season);
        }
        assertEquals(Advice.SKIERS, ask());
        assertTrue(season.getVisitors().countSkiers() > 0);
        assertTrue(guide.meet());
        assertFalse(guide.meet());
        assertEquals(Advice.TOWN, ask());
        assertTrue(guide.visit());
        assertFalse(guide.visit());
        assertEquals(Advice.END, ask());
        assertTrue(guide.isOn());
        guide.update(Guide.LAST, planning, season);
        assertNull(guide.getAdvice());
        assertFalse(guide.isOn());
    }

    /**
     * Test that the guide goes back when something is undone, and does not disturb who draws elsewhere.
     */
    @Test
    void testOtherWay()
    {
        follow();
        planning.undo();
        assertEquals(Advice.RUN_START, ask());
        planning.undo();
        planning.choose(Tool.SELECT);
        assertEquals(Advice.LIFT, ask());
        final GroundPoint town = Guide.getTown(planning);
        final ResortEditor editor = planning.getEditor();
        final GroundPoint low = guide.getLiftTop();
        planning.choose(Tool.LIFT);
        click(new GroundPoint(town.x(), town.y() + 900), 0);
        assertNull(ask(), "The lift starts elsewhere");
        planning.choose(Tool.SELECT);
        editor.add(editor.draftLift(List.of(low, new GroundPoint(town.x(), town.y() + 3000)), null));
        planning.choose(Tool.SELECT);
        assertEquals(Access.Link.UNREACHED, editor.getAccess().getLift(0));
        assertEquals(Advice.LIFT, ask(), "Nobody can reach this lift");
    }

    /**
     * Test that the guide can be closed, asked again from the start, and is kept.
     */
    @Test
    void testKept()
    {
        guide.visit();
        guide.toggle();
        assertNull(ask());
        assertFalse(copy().isOn());
        guide.toggle();
        assertEquals(Advice.LIFT, ask());
        assertTrue(guide.visit(), "It starts again");
        assertTrue(copy().isOn());
        assertFalse(copy().visit());
    }

    /**
     * Write the guide and read it back.
     * 
     * @return The guide read.
     */
    private Guide copy()
    {
        final StateWriter file = new StateWriter();
        guide.write(file);
        final Guide read = new Guide();
        read.read(new StateReader(new JsonReader().read(file.end(), "guide").asObject()));
        return read;
    }

    /**
     * Test that a first lift with a run back is found on each kind of mountain, and that both can be planned.
     * 
     * @param area The mountain.
     */
    @ParameterizedTest
    @EnumSource(Area.class)
    void testIdea(Area area)
    {
        final PisteMap other = new PisteMap(new Terrain(area.createSettings(TestArea.SEED)), Start.EMPTY);
        final ResortEditor editor = other.getEditor();
        final LiftIdea idea = new LiftIdea(editor, TestArea.open(other, WIDTH, HEIGHT));
        assertNull(idea.getTop());
        int slices = 0;
        while (!idea.search())
        {
            slices++;
            assertTrue(slices < 100, "The search ends");
        }
        assertFalse(idea.search());
        final GroundPoint town = editor.getResort().stations().get(0).getPoint();
        editor.add(editor.draftLift(List.of(town, idea.getTop()), null));
        editor.add(editor.draftRun(List.of(idea.getTop(), town), null));
        assertEquals(Access.Link.LINKED, editor.getAccess().getLift(0));
    }
}
