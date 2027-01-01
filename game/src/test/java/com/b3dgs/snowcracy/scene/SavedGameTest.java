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
package com.b3dgs.snowcracy.scene;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Order;
import com.b3dgs.snowcracy.operation.Orders;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.CannonDraft;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.resort.TestTrail;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.TestPark;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownProblem;

/**
 * Test {@link SavedGame}, with all that an area keeps.
 */
final class SavedGameTest
{
    /** The file. */
    private static final ResourceKey KEY = new ResourceKey("test.json");
    /** What the days follow. */
    private static final SeasonRules RULES = SeasonRules.load(Game.createResources());
    /** Gives the same ground for all the areas. */
    private static final MapSource SOURCE = new MapSource()
    {
        @Override
        public PisteMap create(MapSettings settings, Start start)
        {
            return TestArea.create(start);
        }

        @Override
        public MapView open(PisteMap map, int width, int height)
        {
            throw new UnsupportedOperationException();
        }
    };

    /**
     * Create the test.
     */
    SavedGameTest()
    {
        super();
    }

    /**
     * Let days pass, each in a few steps.
     * 
     * @param season The days.
     * @param days The number of days.
     */
    private static void pass(Season season, int days)
    {
        final int last = season.getDate().number() + days;
        while (season.getDate().number() < last)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            TestArea.pass(season);
        }
    }

    /**
     * Read a saved game.
     * 
     * @param data The content of the file.
     * @return The area to prepare.
     */
    private static AreaRequest read(byte[] data)
    {
        return new SavedGame.Codec().decode(KEY, data).getRequest();
    }

    /**
     * Check that a game read again is the same, and that it goes on the same way.
     * 
     * @param map The area.
     * @param start What was on it at the start.
     * @param season Its days.
     * @param days The days to go on.
     */
    private static void check(PisteMap map, Start start, Season season, int days)
    {
        final byte[] saved = SavedGame.of(map, start, season, List.of()).getData();
        final AreaRequest request = read(saved);
        final PisteMap otherMap = request.createMap(SOURCE);
        final Season other = request.createSeason(otherMap, RULES);
        assertArrayEquals(saved, SavedGame.of(otherMap, request.start(), other, List.of()).getData());
        assertTrue(other.isPaused());
        assertEquals(season.getSpeed(), other.getSpeed());
        assertEquals(season.getTime(), other.getTime());
        assertEquals(season.getOperation().countRuns(), other.getOperation().countRuns());
        assertEquals(season.getVisitors().getSummary().getSatisfaction(),
                     other.getVisitors().getSummary().getSatisfaction());

        pass(season, days);
        pass(other, days);
        assertEquals(new String(SavedGame.of(map, start, season, List.of()).getData(), StandardCharsets.UTF_8),
                     new String(SavedGame.of(otherMap, start, other, List.of()).getData(), StandardCharsets.UTF_8));
    }

    /**
     * Test a developed resort before, during and after the winter, and in the next one.
     */
    @Test
    void testDeveloped()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, true);
        check(map, Start.DEVELOPED, season, 60);
        assertFalse(season.getVisitors().getParties().isEmpty());
        check(map, Start.DEVELOPED, season, 40);
        pass(season, 100);
        assertNotNull(season.getReport().getAccounts());
        check(map, Start.DEVELOPED, season, 250);
        final int size = SavedGame.of(map, Start.DEVELOPED, season, List.of()).getData().length;
        assertTrue(size < 1024 * 1024, "Size " + size);
    }

    /**
     * Test what the player placed: a lift that turns, one without a turn, snow cannons, and a plan not built yet.
     */
    @Test
    void testPlaced()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, true);
        final ResortEditor editor = map.getEditor();
        final Path path = editor.getResort().runs().get(0).path();
        final CannonDraft cannons = editor.draftCannons(path, 0, path.size() / 2, CannonType.LANCE, CannonMode.FULL);
        editor.add(cannons);
        season.refresh();
        pass(season, 45);
        assertTrue(season.getSnowmaking().getWater() > 0);

        final GroundPoint town = editor.getResort().stations().get(0).getPoint();
        for (int angle = -3; angle <= 3 && !hasTurn(editor); angle++)
        {
            final List<GroundPoint> line = List.of(town,
                                                   new GroundPoint(town.x() + angle * 100.0, town.y() + 700),
                                                   new GroundPoint(town.x() + angle * 220.0, town.y() + 1400));
            final LiftDraft draft = editor.draftLift(line, LiftType.GONDOLA);
            if (draft.problem() == Problem.NONE)
            {
                editor.add(draft);
            }
        }
        editor.removeRun(editor.getResort().runs().size() - 1);
        final TownEditor built = season.getTownEditor();
        built.remove(built.getGround().getRoad() + 1, findBuilding(built), true);
        season.refresh();
        check(map, Start.DEVELOPED, season, 30);

        final AreaRequest request = read(SavedGame.of(map, Start.DEVELOPED, season, List.of()).getData());
        final PisteMap other = request.createMap(SOURCE);
        assertEquals(editor.getResort().lifts(), other.getEditor().getResort().lifts());
        assertEquals(editor.getResort().services(), other.getEditor().getResort().services());
        assertEquals(built.getPlan().getStructures(),
                     request.createSeason(other, RULES).getTownEditor().getPlan().getStructures());
        assertTrue(other.getEditor().isChanged());
        assertFalse(other.getEditor().isUndoable());
    }

    /**
     * Find a building beside the road of the valley.
     * 
     * @param town The town.
     * @return Its row.
     */
    private static int findBuilding(TownEditor town)
    {
        int ty = 0;
        while (town.checkRemoval(town.getGround().getRoad() + 1, ty, true) != TownProblem.NONE)
        {
            ty++;
        }
        return ty;
    }

    /**
     * Check if a resort has a lift that turns.
     * 
     * @param editor The resort.
     * @return <code>true</code> if it has.
     */
    private static boolean hasTurn(ResortEditor editor)
    {
        return editor.getResort().lifts().stream().anyMatch(lift -> lift.middle() != null);
    }

    /**
     * Test that the settings of the area are kept, and not only its seed.
     */
    @Test
    void testSettings()
    {
        final MapSettings settings = new MapSettings(5, 2500, 80, 0.1, 0.2, 0.3, TestArea.TERRAIN.getSettings().exposure());
        final PisteMap map = new PisteMap(new Terrain(settings), Start.EMPTY);
        final byte[] data = SavedGame.of(map, Start.EMPTY, TestArea.createSeason(map, false), List.of()).getData();
        assertEquals(settings, read(data).settings());
        assertEquals(Start.EMPTY, read(data).start());

        final AreaRequest request = read(data);
        assertThrows(IllegalArgumentException.class, () -> request.createMap(SOURCE), "Another ground");
    }

    /**
     * Test that the start and the difficulty are kept, and that a game of the first version is still read.
     */
    @Test
    void testDifficulty()
    {
        final Difficulty difficulty = new Difficulty(Map.of(Weight.CASH, Integer.valueOf(200)));
        final Start half = new Start(50);
        final PisteMap map = TestArea.create(half);
        final Season season = new Season(RULES.weigh(difficulty), map.getTerrain(), map.getEditor(), half.getShare());
        assertEquals(2 * 10_000_000, season.getBudget().getCash());
        check(map, half, season, 30);
        final byte[] data = SavedGame.of(map, half, season, List.of()).getData();
        assertEquals(difficulty, read(data).difficulty());
        assertEquals(half, read(data).start());

        final String first = new String(data, StandardCharsets.UTF_8).replace("\"version\":2", "\"version\":1")
                                                                     .replace("\"development\":50",
                                                                              "\"start\":\"DEVELOPED\"")
                                                                     .replace("\"difficulty\"", "\"unknown\"");
        final AreaRequest request = read(first.getBytes(StandardCharsets.UTF_8));
        assertEquals(Start.DEVELOPED, request.start());
        assertEquals(Difficulty.USUAL, request.difficulty());
    }

    /**
     * Test that the game of a mountain made by hand is read again, and refused by an older game, which would read it as a
     * random one.
     */
    @Test
    void testArea()
    {
        final PisteMap map = new PisteMap(new Terrain(Area.HILLS.createSettings(4)), Start.EMPTY);
        final byte[] data = SavedGame.of(map, Start.EMPTY, TestArea.createSeason(map, true), List.of()).getData();
        assertEquals(Area.HILLS.createSettings(4), read(data).settings());
        assertEquals(Area.HILLS.createSettings(5), read(data).next().settings());
        assertTrue(new String(data, StandardCharsets.UTF_8).replace(" ", "").contains("\"version\":4"));
    }

    /**
     * Test that a file of a version without the days gives those of the start.
     */
    @Test
    void testOlder()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Season season = TestArea.createSeason(map, false);
        final byte[] data = SavedGame.of(map, Start.EMPTY, season, List.of()).getData();
        final String text = new String(data, StandardCharsets.UTF_8);
        final String older = text.replace("\"reputation\"", "\"unknown\"").replace("\"budget\"", "\"other\"");
        assertNotEquals(text, older);
        final AreaRequest request = read(older.getBytes(StandardCharsets.UTF_8));
        final Season other = request.createSeason(request.createMap(SOURCE), RULES);
        assertEquals(season.getBudget().getCash(), other.getBudget().getCash());
        assertEquals(season.getVisitors().getReputation(), other.getVisitors().getReputation());
    }

    /**
     * Test that a day goes on at its speed, in the middle of the night.
     */
    @Test
    void testSpeed()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Season season = TestArea.createSeason(map, false);
        season.setSpeed(Pace.FAST);
        while (!season.isNight())
        {
            TestArea.pass(season);
        }
        check(map, Start.EMPTY, season, 2);
    }

    /**
     * Test what the player took over from the game: the orders, the price of the lifts and the loan.
     */
    @Test
    void testManual()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, true);
        final Resort resort = map.getEditor().getResort();
        final Orders orders = season.getOperation().getOrders();
        orders.setRun(resort.runs().get(0), Order.CLOSED);
        orders.setRun(resort.runs().get(1), Order.OPEN);
        orders.setLift(resort, resort.lifts().get(1), Order.CLOSED);
        orders.toggleGrooming(resort.runs().get(2));
        for (final Automation automation : Automation.values())
        {
            season.toggle(automation);
        }
        season.getBudget().changeFare(3);
        season.getStaff().changePay(2);
        season.getBudget().getTreasury().borrow();
        season.refresh();
        check(map, Start.DEVELOPED, season, 60);
        assertTrue(season.getBudget().getLoan().getOwed() > 0);
        check(map, Start.DEVELOPED, season, 20);
    }

    /**
     * Test that the snowpark goes on the same way: what is planned, then what is shaped and ridden.
     */
    @Test
    void testPark()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, true);
        TestPark.fill(season.getPark().getEditor(), map.getEditor().getResort());
        season.refresh();
        check(map, Start.DEVELOPED, season, 70);
        assertEquals(Feature.values().length, season.getPark().getEditor().getPlan().fixtures().size());
        assertEquals(0, season.getPark().getEditor().getPlanned());
        for (int i = 0; i < 30 && season.getPark().getToday().getRiders() == 0; i++)
        {
            pass(season, 1);
        }
        assertTrue(season.getPark().getToday().getRiders() > 0);
        check(map, Start.DEVELOPED, season, 10);
    }

    /**
     * Test that the ski routes go on the same way, planned then built, as well as a run being made one.
     */
    @Test
    void testRoute()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, true);
        map.getEditor().setGrade(0, Grade.ROUTE);
        season.refresh();
        assertEquals(Status.PLANNED, season.getOperation().getRun(0), "It is one more work");
        check(map, Start.DEVELOPED, season, 60);
        assertNotEquals(Status.PLANNED, season.getOperation().getRun(0));
        assertEquals(Grade.ROUTE, map.getEditor().getResort().runs().get(0).grade());
    }

    /**
     * Test that the cross-country ski trails go on the same way, planned then built and with their skiers.
     */
    @Test
    void testTrail()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Season season = TestArea.createSeason(map, false);
        TestTrail.add(map.getEditor());
        season.refresh();
        check(map, Start.EMPTY, season, 200);
        assertEquals(1, map.getEditor().getResort().trails().size());
        while (season.getNordic().countSkiers() == 0)
        {
            pass(season, 1);
        }
        check(map, Start.EMPTY, season, 3);
    }

    /**
     * Test that a blasting line, its works and the charges it dropped today are kept.
     */
    @Test
    void testBlast()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        TestBlast.add(map.getEditor(), TestArea.TERRAIN);
        final Season season = TestArea.createSeason(map, false);
        season.refresh();
        pass(season, 1);
        check(map, Start.DEVELOPED, season, 15);
        assertEquals(1, map.getEditor().getResort().blasts().size());
        while (!season.getBlasts().isFired(0))
        {
            pass(season, 1);
        }
        check(map, Start.DEVELOPED, season, 3);
    }

    /**
     * Test that the works go on from where they were, and start again in a file that does not tell their days.
     */
    @Test
    void testWorks()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = TestArea.createSeason(map, false);
        season.refresh();
        pass(season, 3);
        final Resort resort = map.getEditor().getResort();
        final Progress progress = season.getOperation().getWorks().getProgress(resort, resort.lifts().get(0));
        assertTrue(progress.isStarted());

        final String text = new String(SavedGame.of(map, Start.DEVELOPED, season, List.of()).getData(),
                                       StandardCharsets.UTF_8);
        assertEquals(progress, getFirst(text));
        final String older = text.replace("_days\"", "_other\"");
        assertNotEquals(text, older);
        assertEquals(new Progress(0, progress.days()), getFirst(older));
        check(map, Start.DEVELOPED, season, 15);
    }

    /**
     * Get the works on the first lift of a saved game.
     * 
     * @param text The text of the file.
     * @return How far they are.
     */
    private static Progress getFirst(String text)
    {
        final AreaRequest request = read(text.getBytes(StandardCharsets.UTF_8));
        final PisteMap map = request.createMap(SOURCE);
        final Resort resort = map.getEditor().getResort();
        return request.createSeason(map, RULES).getOperation().getWorks().getProgress(resort, resort.lifts().get(0));
    }
}
