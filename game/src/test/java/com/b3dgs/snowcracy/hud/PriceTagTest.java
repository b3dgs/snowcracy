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
package com.b3dgs.snowcracy.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link PriceTag}.
 */
final class PriceTagTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 800;
    /** The size of the letters. */
    private static final int SIZE = 13;

    /** The textures. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The area. */
    private final PisteMap map = TestArea.create(Start.EMPTY);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, false);
    /** What the player does. */
    private final Planning planning = new Planning(map.getEditor(), view);
    /** The town. */
    private final GroundPoint town = map.getEditor().getResort().stations().get(0).getPoint();
    /** The tag. */
    private final PriceTag tag;

    /**
     * Create the test.
     */
    PriceTagTest()
    {
        super();
        final Resources resources = Game.createResources();
        tag = new PriceTag(renderer.getTextureStore(),
                           Fonts.load(resources),
                           Strings.load(resources, Strings.REFERENCE));
        tag.setFrame(WIDTH, HEIGHT);
    }

    /**
     * Point at a place over the town.
     * 
     * @param distance The distance from the town, in meters.
     */
    private void move(double distance)
    {
        final GroundPoint point = new GroundPoint(town.x(), town.y() + distance);
        planning.move(view.getX(point), view.getY(point));
        tag.show(planning, season, SIZE);
    }

    /**
     * Count what is drawn.
     * 
     * @return The count.
     */
    private int draw()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        tag.draw(commands, new Shapes(renderer.getTextureStore()));
        renderer.present(commands);
        return renderer.getLastFrame().size();
    }

    /**
     * Test that there is a price only while something is drawn, for a lift and for a run.
     */
    @Test
    void testShown()
    {
        move(1000);
        assertFalse(tag.isShown());
        assertEquals(0, draw());

        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.PLATTER, index -> true);
        move(0);
        planning.click();
        tag.show(planning, season, SIZE);
        assertFalse(tag.isShown(), "A lift without length");
        move(700);
        assertEquals(Problem.NONE, planning.getLift().problem());
        assertTrue(tag.isShown());
        assertTrue(draw() > 1);
        planning.click();
        planning.click();
        planning.choose(Tool.RUN);
        move(700);
        planning.click();
        move(0);
        assertEquals(Problem.NONE, planning.getRun().problem());
        assertTrue(tag.isShown());

        planning.choose(Tool.SELECT);
        tag.show(planning, season, SIZE);
        assertFalse(tag.isShown());
        tag.close();
    }

    /**
     * Test that the tag is still there when there is not enough money, and not for another problem.
     */
    @Test
    void testProblem()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.CABLE_CAR, index -> true);
        move(0);
        planning.click();
        boolean poor = false;
        boolean other = false;
        for (int distance = 100; distance < 5000; distance += 100)
        {
            move(distance);
            final Problem problem = planning.getLift().problem();
            poor = poor || problem == Problem.MONEY;
            other = other || problem != Problem.MONEY && problem != Problem.NONE;
            assertEquals(problem == Problem.NONE || problem == Problem.MONEY, tag.isShown(), problem.name());
        }
        assertTrue(poor);
        assertTrue(other);
        tag.close();
    }

    /**
     * Test that the tag is over the pointer, and stays in the frame near its edges.
     */
    @Test
    void testPlace()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.PLATTER, index -> true);
        move(0);
        planning.click();
        move(700);
        tag.move(WIDTH / 2.0, HEIGHT / 2.0);
        assertTrue(tag.getX() > WIDTH / 2.0);
        assertTrue(tag.getY() < HEIGHT / 2.0);
        for (final double x : new double[]{0, WIDTH})
        {
            for (final double y : new double[]{0, HEIGHT})
            {
                tag.move(x, y);
                assertTrue(tag.getX() >= 0 && tag.getX() + tag.getWidth() <= WIDTH);
                assertTrue(tag.getY() >= 0 && tag.getY() <= HEIGHT - 2 * SIZE);
            }
        }
        tag.close();
    }
}
