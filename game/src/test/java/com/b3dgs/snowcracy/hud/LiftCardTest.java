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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link LiftCard}, {@link LiftText} and {@link LiftPictures}.
 */
final class LiftCardTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 800;
    /** The size of the letters. */
    private static final int SIZE = 13;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The texts. */
    private final StringTable strings = Strings.load(resources, Strings.REFERENCE);
    /** The costs. */
    private final LiftCosts costs = LiftCosts.load(resources);
    /** The area. */
    private final PisteMap map = TestArea.create(Start.EMPTY);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** What the player does. */
    private final Planning planning = new Planning(map.getEditor(), view);
    /** The town. */
    private final GroundPoint town = map.getEditor().getResort().stations().get(0).getPoint();

    /**
     * Create the test.
     */
    LiftCardTest()
    {
        super();
    }

    /**
     * Point at a place of the ground.
     * 
     * @param point The place.
     */
    private void move(GroundPoint point)
    {
        planning.move(view.getX(point), view.getY(point));
    }

    /**
     * Test that the card tells about the type asked, then about the lift drawn, then about the one selected.
     */
    @Test
    void testText()
    {
        final LiftText text = new LiftText(strings, costs);
        text.read(planning);
        assertNull(text.getType());

        planning.choose(Tool.LIFT);
        text.read(planning);
        assertNull(text.getType(), "The type is not known yet");

        planning.setLiftType(LiftType.CHAIR_4, index -> true);
        text.read(planning);
        assertEquals(LiftType.CHAIR_4, text.getType());
        assertFalse(text.isPriced());

        move(town);
        planning.click();
        move(new GroundPoint(town.x(), town.y() + 1000));
        text.read(planning);
        final double length = planning.getLift().length();
        assertTrue(text.isPriced());
        assertEquals(text.getNames().size(), text.getValues().size());
        assertEquals(strings.get("card.cost"), text.getNames().get(text.getNames().size() - 1));
        assertEquals(LiftText.group(costs.getCost(LiftType.CHAIR_4, length)),
                     text.getValues().get(text.getValues().size() - 1));
        assertEquals(LiftText.group(Math.round(length)) + " m", text.getValues().get(0));
    }

    /**
     * Test that a turn is told.
     */
    @Test
    void testTurn()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.PLATTER, index -> true);
        planning.toggleMiddle(index -> true);
        move(town);
        planning.click();
        move(new GroundPoint(town.x(), town.y() + 600));
        planning.click();
        move(new GroundPoint(town.x() + 500, town.y() + 1000));
        final LiftText text = new LiftText(strings, costs);
        text.read(planning);
        assertTrue(text.getNames().contains(strings.get("card.turn")));
    }

    /**
     * Test that the thousands have a space.
     */
    @Test
    void testNumbers()
    {
        assertEquals("0", LiftText.group(0));
        assertEquals("999", LiftText.group(999));
        assertEquals("1 000", LiftText.group(1000));
        assertEquals("12 345 678", LiftText.group(12345678));
    }

    /**
     * Test that the card leaves the place of the pointer.
     */
    @Test
    void testAvoid()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final LiftCard card = new LiftCard(resources, renderer.getTextureStore(), Fonts.load(resources), strings);
        card.setPlace(10, 100, WIDTH, 100);
        card.show(planning, SIZE);
        assertFalse(card.isShown());

        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.EGG, index -> true);
        card.show(planning, SIZE);
        assertTrue(card.isShown());
        assertTrue(card.getX() > WIDTH / 2.0);

        card.avoid(WIDTH / 2.0, 120);
        assertTrue(card.getX() > WIDTH / 2.0);
        card.avoid(card.getX() + 1, 120);
        assertEquals(10, card.getX());
        card.avoid(11, 120);
        assertTrue(card.getX() > WIDTH / 2.0);
        card.close();
    }

    /**
     * Test that each type has its own picture, all of the same size.
     */
    @Test
    void testPictures()
    {
        final Set<List<Integer>> pictures = new HashSet<>();
        final PixelBuffer first = LiftPictures.read(resources, LiftType.ROPE_TOW);
        for (final LiftType type : LiftType.values())
        {
            final PixelBuffer picture = LiftPictures.read(resources, type);
            assertEquals(first.getWidth(), picture.getWidth());
            assertEquals(first.getHeight(), picture.getHeight());
            final int[] small = LiftPictures.resize(picture, 32, 18);
            pictures.add(List.of(small[0], small[200], small[300], small[400], small[500]));
        }
        assertEquals(LiftType.values().length, pictures.size());
    }

    /**
     * Test that a smaller picture has the mean of the colors.
     */
    @Test
    void testResize()
    {
        final PixelBuffer picture = new PixelBuffer(4, 2);
        picture.setPixels(new int[]
        {
            0xFF000000, 0xFF200000, 0xFF0000FF, 0xFF0000FF, 0xFF400000, 0xFF600000, 0xFF0000FF, 0xFF0000FF
        });
        assertArrayEquals(new int[]
        {
            0xFF300000, 0xFF0000FF
        }, LiftPictures.resize(picture, 2, 1));
    }
}
