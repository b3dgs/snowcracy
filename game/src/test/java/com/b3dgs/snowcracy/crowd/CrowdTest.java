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
package com.b3dgs.snowcracy.crowd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.overlay.Tunnel;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.school.Age;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.PictureFrame;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * Test {@link Crowd} and {@link CrowdPainter}.
 */
final class CrowdTest
{
    /** The width of the display. */
    private static final int WIDTH = 1280;
    /** The height of the display. */
    private static final int HEIGHT = 720;
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;

    /** How fast the skiers move: at the normal speed, at the fast one and when the days fly by. */
    private static final double[] HASTE =
    {
        1, 60, 0
    };

    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** The skiers. */
    private final Crowd crowd = new Crowd();
    /** The renderer. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** Draws them. */
    private final CrowdPainter painter = new CrowdPainter(crowd,
                                                          new PictureFiles(Game.createResources(),
                                                                           CrowdPainter.FILES,
                                                                           Pause.NONE),
                                                          renderer.getTextureStore());
    /** How the map is seen. */
    private final MapCamera camera = new MapCamera();
    /** A place. */
    private final Spot spot = new Spot();

    /**
     * Create the test, on a day of the winter with many visitors.
     */
    CrowdTest()
    {
        super();
        camera.setFrame(PictureFrame.of(WIDTH, HEIGHT), WIDTH, HEIGHT);
        season.setSpeed(2);
        while (season.getVisitors().getSummary().getPeople() < 2000)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            TestArea.pass(season);
        }
        crowd.show(view, season.getVisitors());
    }

    /**
     * Let the skiers move.
     * 
     * @param seconds The time, in seconds.
     * @param speed The speed.
     * @param paused Whether the time is stopped.
     */
    private void run(double seconds, int speed, boolean paused)
    {
        for (int i = 0; i < seconds / STEP; i++)
        {
            crowd.update(STEP, HASTE[speed], paused);
        }
    }

    /**
     * Get the place of each party.
     * 
     * @return The columns and the lines.
     */
    private List<Double> getPlaces()
    {
        final List<Double> places = new ArrayList<>();
        for (final Walker walker : crowd.getWalkers())
        {
            crowd.locate(walker, 0, spot);
            places.add(Double.valueOf(spot.x + spot.sideX));
            places.add(Double.valueOf(spot.y + spot.sideY));
        }
        return places;
    }

    /**
     * Test that the glass of a tunnel is drawn over the skiers of a moving carpet that is open, and gone with it.
     */
    @Test
    void testTunnel()
    {
        assertTrue(crowd.getTunnels().isEmpty());
        final PisteMap small = TestArea.create(Start.EMPTY);
        final LiftDraft carpet = TestArea.findCarpet(small.getEditor());
        small.getEditor().add(carpet);
        small.getEditor()
             .add(small.getEditor().draftRun(List.of(carpet.to().getPoint(), carpet.from().getPoint()), null));
        final Season days = TestArea.createSeason(small, true);
        days.setSpeed(2);
        while (days.getOperation().countLifts() == 0)
        {
            if (days.isPaused())
            {
                days.togglePause();
            }
            TestArea.pass(days);
        }
        crowd.clear();
        crowd.show(view, days.getVisitors());
        assertEquals(1, crowd.getTunnels().size());
        assertEquals(LiftFamily.CARPET, crowd.getTunnels().get(0).getFamily());

        final Shapes shapes = new Shapes(renderer.getTextureStore());
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        painter.draw(commands, shapes, camera, view);
        final int with = commands.size();
        crowd.getTunnels().clear();
        commands.clear();
        painter.draw(commands, shapes, camera, view);
        assertTrue(with > commands.size() + Tunnel.getParts(carpet.length()));
        crowd.clear();
        assertTrue(crowd.getTunnels().isEmpty());
    }

    /**
     * Test that a part of the visitors is seen, moving unless the time is stopped, on what is open.
     */
    @Test
    void testMove()
    {
        assertEquals(Crowd.MOST, crowd.getWalkers().size());
        run(5, 0, false);
        final List<Double> before = getPlaces();
        run(1, 0, true);
        assertEquals(before, getPlaces());
        run(1, 0, false);
        assertNotEquals(before, getPlaces());
        for (final Walker walker : crowd.getWalkers())
        {
            assertNotEquals(Walker.NONE, walker.getLeg());
            assertTrue(season.getVisitors().getParties().contains(walker.getParty()));
        }
        run(1, 2, false);
        assertEquals(0, crowd.getAlpha(), "Too fast to be seen");
        run(1, 2, true);
        assertEquals(1, crowd.getAlpha());
    }

    /**
     * Test that a class of the ski school is drawn behind an instructor, on the same equipment, all of one age.
     */
    @Test
    void testClass()
    {
        Walker group = null;
        while (group == null)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            TestArea.pass(season);
            crowd.clear();
            crowd.show(view, season.getVisitors());
            for (final Walker walker : crowd.getWalkers())
            {
                group = walker.getParty().getLessons().isTaught() ? walker : group;
            }
        }
        assertTrue(group.count() > 4);
        final Lessons lessons = group.getParty().getLessons();
        assertEquals(10, group.getOutfit(0, 7, 3), "The instructor");
        for (int i = 1; i < group.count(); i++)
        {
            final int outfit = group.getOutfit(i, 7, 3);
            assertTrue(outfit < 10);
            assertEquals(lessons.getAge() == Age.CHILD, outfit >= 7);
            assertEquals(group.isBoarder(0), group.isBoarder(i));
        }
    }

    /**
     * Test that those who went home leave their place, and that nobody is left once the winter is over.
     */
    @Test
    void testLeave()
    {
        run(1, 0, false);
        season.setSpeed(2);
        while (season.isWinter())
        {
            TestArea.pass(season);
            crowd.show(view, season.getVisitors());
            run(STEP, 1, false);
        }
        run(2, 0, false);
        assertTrue(crowd.getWalkers().isEmpty());

        crowd.clear();
        assertTrue(getPlaces().isEmpty());
    }

    /**
     * Test that a skier is found under the pointer from near only, then followed.
     */
    @Test
    void testFind()
    {
        run(5, 0, false);
        Walker target = null;
        for (final Walker walker : crowd.getWalkers())
        {
            crowd.locate(walker, 0, spot);
            if (spot.seen && !spot.waiting && spot.family == null)
            {
                target = walker;
            }
        }
        assertNotNull(target);
        crowd.locate(target, 0, spot);
        assertNull(painter.find(spot.x, spot.y, camera, view), "Too far");

        camera.zoom(4, spot.x, spot.y);
        for (int i = 0; i < 120; i++)
        {
            camera.update(STEP);
        }
        assertTrue(camera.getCloseness() >= CrowdPainter.CLICKED);
        final double x = camera.getLeft() + spot.x * camera.getScale();
        final double y = camera.getTop() + spot.y * camera.getScale();
        final Party found = painter.find(x, y - 2, camera, view);
        assertNotNull(found);
        crowd.follow(found);
        assertSame(found, crowd.getFollowed());
        assertNull(painter.find(-1000, -1000, camera, view));

        run(1, 2, false);
        assertNull(painter.find(x, y - 2, camera, view), "Nobody is seen");
        painter.close();
    }

    /**
     * Test that the skiers are drawn, with more of them from near, and that their textures are released.
     */
    @Test
    void testDraw()
    {
        run(5, 0, false);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        final Shapes shapes = new Shapes(renderer.getTextureStore());
        painter.draw(commands, shapes, camera, view);
        final int far = commands.size();
        assertTrue(far > Crowd.MOST / 2, () -> far + " drawn");

        crowd.follow(crowd.getWalkers().get(0).getParty());
        painter.draw(commands, shapes, camera, view);
        assertTrue(commands.size() > 2 * far, "The ring is added");
        final RenderCommand command = new RenderCommand();
        final List<Integer> textures = new ArrayList<>();
        for (int i = 0; i < commands.size(); i++)
        {
            commands.read(i, command);
            textures.add(Integer.valueOf(command.getTexture()));
        }
        painter.close();
        shapes.close();
        textures.forEach(texture -> assertFalse(renderer.isAlive(texture.intValue())));
    }

    /**
     * Test that everybody skis down and goes away in the night, and comes from the town in the morning.
     */
    @Test
    void testNight()
    {
        run(5, 0, false);
        crowd.setNight(true, false);
        run(1, 0, false);
        crowd.show(view, season.getVisitors());
        assertFalse(crowd.getWalkers().isEmpty(), "They ski down first");
        run(120, 0, false);
        crowd.show(view, season.getVisitors());
        assertTrue(crowd.getWalkers().isEmpty());

        crowd.setNight(false, false);
        run(STEP, 0, false);
        crowd.show(view, season.getVisitors());
        assertEquals(Crowd.MOST, crowd.getWalkers().size());
        run(1, 0, false);
        final long waiting = crowd.getWalkers().stream().filter(walker -> walker.getTime() < 0).count();
        assertTrue(waiting > Crowd.MOST / 2, () -> "They leave the town one after the other: " + waiting);
    }

    /**
     * Test that the skiers go as far in the same time of the resort at the normal speed and at the fast one.
     */
    @Test
    void testFast()
    {
        run(60, 0, false);
        final long[] slow = count(0);
        final long[] fast = count(1);
        assertEquals(1, (double) fast[0] / slow[0], 0.1, "Rides: " + fast[0] + " instead of " + slow[0]);
    }

    /**
     * Test that only the fast skiers leave trails, all in one piece of the frame, which take the place of those who ski
     * down, and give it back when the time stops.
     */
    @Test
    void testTrails()
    {
        run(60, 0, false);
        assertEquals(0, crowd.getStreaks().getStrength());
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        final Shapes shapes = new Shapes(renderer.getTextureStore());
        assertEquals(0, countMeshes(commands, shapes));

        run(1, 1, false);
        assertEquals(1, crowd.getStreaks().getStrength());
        assertEquals(1, countMeshes(commands, shapes));

        run(1, 1, true);
        assertEquals(0, crowd.getStreaks().getStrength());
        assertEquals(0, countMeshes(commands, shapes));
        shapes.close();
    }

    /**
     * Count the meshes of a frame.
     * 
     * @param commands The frame, drawn again.
     * @param shapes Draws shapes.
     * @return The meshes.
     */
    private int countMeshes(CommandBuffer commands, Shapes shapes)
    {
        commands.clear();
        painter.draw(commands, shapes, camera, view);
        final RenderCommand entry = new RenderCommand();
        int meshes = 0;
        for (int i = 0; i < commands.size(); i++)
        {
            commands.readEntry(i, entry);
            meshes += entry.getMesh() == null ? 0 : 1;
        }
        return meshes;
    }

    /**
     * Count the rides of all the skiers in ten minutes of the normal speed.
     * 
     * @param speed The speed.
     * @return The rides.
     */
    private long[] count(int speed)
    {
        final long[] rides = new long[1];
        final int[] legs = new int[crowd.getWalkers().size()];
        final double[] times = new double[legs.length];
        for (int step = 0; step < 600 / STEP / HASTE[speed]; step++)
        {
            crowd.update(STEP, HASTE[speed], false);
            for (int i = 0; i < legs.length; i++)
            {
                final Walker walker = crowd.getWalkers().get(i);
                rides[0] += walker.getLeg() != legs[i] || walker.getTime() < times[i] ? 1 : 0;
                legs[i] = walker.getLeg();
                times[i] = walker.getTime();
            }
        }
        return rides;
    }

    /**
     * Test that those who are left go away at once when everybody is down, and are not seen again when the night comes
     * while the map or the hours are not seen.
     */
    @Test
    void testDeserted()
    {
        run(5, 0, false);
        crowd.setNight(true, true);
        run(1, 0, false);
        assertTrue(crowd.getWalkers().isEmpty());

        crowd.setNight(false, false);
        crowd.show(view, season.getVisitors());
        run(5, 0, false);
        crowd.setNight(true, true);
        crowd.show(view, season.getVisitors());
        assertTrue(crowd.getWalkers().isEmpty(), "The map was not seen");

        crowd.setNight(false, false);
        crowd.show(view, season.getVisitors());
        run(1, 2, false);
        crowd.setNight(true, true);
        crowd.update(STEP, 1, false);
        assertTrue(crowd.getWalkers().isEmpty(), "The days flew by");
    }
}
