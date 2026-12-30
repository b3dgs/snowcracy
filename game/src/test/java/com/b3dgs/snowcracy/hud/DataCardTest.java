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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.economy.CannonCosts;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.snowmaking.SnowmakingRules;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link DataCard}, {@link LiftText}, {@link CannonText} and {@link CardPictures}.
 */
final class DataCardTest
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
    /** The costs of the snow cannons. */
    private final CannonCosts cannonCosts = CannonCosts.load(resources);
    /** What things cost. */
    private final Prices prices = Prices.load(resources);
    /** The rules of the snow. */
    private final SnowmakingRules rules = SeasonRules.load(resources).snowmaking();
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
    DataCardTest()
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
        final int speed = text.getNames().indexOf(strings.get("card.speed"));
        assertEquals("2.3 m/s", text.getValues().get(speed));

        move(town);
        planning.click();
        move(new GroundPoint(town.x(), town.y() + 1000));
        text.read(planning);
        final double length = planning.getLift().length();
        assertTrue(text.isPriced());
        assertEquals(text.getNames().size(), text.getValues().size());
        assertEquals(strings.get("card.cost"), text.getNames().get(text.getNames().size() - 1));
        assertEquals(CardText.group(costs.getCost(LiftType.CHAIR_4, length)),
                     text.getValues().get(text.getValues().size() - 1));
        assertEquals(CardText.group(Math.round(length)) + " m", text.getValues().get(0));
    }

    /**
     * Test that the cost is the one of the difficulty of the game.
     */
    @Test
    void testDifficulty()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.CHAIR_4, index -> true);
        move(town);
        planning.click();
        move(new GroundPoint(town.x(), town.y() + 1000));
        final Prices high = prices.weigh(new Difficulty(Map.of(Weight.BUILDING, Integer.valueOf(200))));
        final LiftText text = new LiftText(strings, costs);
        text.setPrices(high);
        text.read(planning);
        final double length = planning.getLift().length();
        assertTrue(high.lifts().getCost(LiftType.CHAIR_4, length) > costs.getCost(LiftType.CHAIR_4, length));
        assertEquals(CardText.group(high.lifts().getCost(LiftType.CHAIR_4, length)),
                     text.getValues().get(text.getValues().size() - 1));
    }

    /**
     * Test that a turn is told.
     */
    @Test
    void testTurn()
    {
        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.PLATTER, index -> true);
        move(town);
        planning.click();
        move(new GroundPoint(town.x(), town.y() + 600));
        planning.click();
        move(new GroundPoint(town.x() + 500, town.y() + 1000));
        final LiftText text = new LiftText(strings, costs);
        text.read(planning);
        final int turn = text.getNames().indexOf(strings.get("card.turn"));
        assertEquals(Math.round(planning.getLift().getTurn()) + "°", text.getValues().get(turn));

        planning.cancel();
        text.read(planning);
        assertEquals(CardText.NONE, text.getValues().get(turn));
    }

    /**
     * Test that the thousands have a space.
     */
    @Test
    void testNumbers()
    {
        assertEquals("0", CardText.group(0));
        assertEquals("999", CardText.group(999));
        assertEquals("1 000", CardText.group(1000));
        assertEquals("12 345 678", CardText.group(12345678));
    }

    /**
     * Get the size of the card.
     * 
     * @param card The card, at the right of the frame.
     * @return Its width and its height, in pixels.
     */
    private static List<Double> getSize(DataCard card)
    {
        card.setPlace(0, 0, WIDTH, 0);
        card.fit(HEIGHT, WIDTH);
        return List.of(WIDTH - card.getX(), card.getHeight());
    }

    /**
     * Test that the card has the same size for each type and each model, drawn or not, with room for all it tells.
     */
    @Test
    void testSize()
    {
        for (final String language : Strings.LANGUAGES)
        {
            final RecordingBackend renderer = new RecordingBackend();
            final Fonts fonts = Fonts.load(resources);
            final StringTable words = Strings.load(resources, language);
            final DataCard card = new DataCard(resources, renderer.getTextureStore(), fonts, words);
            final Set<List<Double>> sizes = new HashSet<>();
            planning.choose(Tool.CANNONS);
            for (final CannonType type : CannonType.values())
            {
                planning.setCannonType(type, index -> true);
                card.show(planning, prices, SIZE);
                sizes.add(getSize(card));
            }
            planning.choose(Tool.LIFT);
            planning.setLiftType(null, index -> true);
            move(town);
            planning.click();
            for (final LiftType type : LiftType.values())
            {
                planning.setLiftType(type, index -> true);
                move(new GroundPoint(9000, 9000));
                card.show(planning, prices, SIZE);
                sizes.add(getSize(card));
                planning.leave();
                card.show(planning, prices, SIZE);
                sizes.add(getSize(card));
            }
            assertEquals(1, sizes.size(), language);
            card.close();

            planning.choose(Tool.SELECT);
            final LiftText text = new LiftText(words, costs);
            final int width = text.measure(fonts, SIZE);
            final int far = Caption.getWidth(fonts, List.of("8 888 m", "88 888 888"), SIZE);
            assertTrue(text.getValuesWidth() >= far, language);
            assertTrue(width > text.getValuesWidth() + Caption.getWidth(fonts, text.getNames(), SIZE), language);
        }
    }

    /**
     * Test that the card leaves the place of the pointer.
     */
    @Test
    void testAvoid()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final DataCard card = new DataCard(resources, renderer.getTextureStore(), Fonts.load(resources), strings);
        card.setPlace(10, 100, WIDTH, 100);
        card.show(planning, prices, SIZE);
        assertFalse(card.isShown());

        planning.choose(Tool.LIFT);
        planning.setLiftType(LiftType.EGG, index -> true);
        card.show(planning, prices, SIZE);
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
     * Test that the card stays in a small frame, beside the tools.
     */
    @Test
    void testFit()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final DataCard card = new DataCard(resources, renderer.getTextureStore(), Fonts.load(resources), strings);
        planning.choose(Tool.CANNONS);
        card.show(planning, prices, SIZE);
        card.setPlace(10, 100, WIDTH, 250);
        card.fit(HEIGHT, 900);
        assertEquals(250, card.getY());
        final double right = card.getX();
        final double whole = card.getHeight();

        card.show(planning, prices, SIZE);
        card.setPlace(10, 100, WIDTH, 250);
        card.fit(whole + 200, 900);
        assertEquals(whole, card.getHeight(), "It keeps its picture beside the tools");
        assertEquals(200, card.getY());
        assertEquals(WIDTH - 900, right - card.getX());

        card.show(planning, prices, SIZE);
        card.setPlace(10, 100, WIDTH, 250);
        card.fit(320, 900);
        assertTrue(card.getY() < 250);
        assertEquals(WIDTH - 900, right - card.getX());
        card.close();

        card.show(planning, prices, SIZE);
        card.setPlace(10, HEIGHT - 50, WIDTH, 250);
        card.fit(HEIGHT, 900);
        card.avoid(card.getX() + 1, 251);
        assertEquals(10, card.getX());
        assertEquals(HEIGHT, card.getY() + card.getHeight(), "It stays in the frame at the left too");
        card.close();
    }

    /**
     * Get the picture shown for each model of snow cannons.
     * 
     * @return The files.
     */
    private List<ResourceKey> getCannonPictures()
    {
        final CannonText text = new CannonText(strings, cannonCosts, rules);
        planning.choose(Tool.CANNONS);
        final List<ResourceKey> files = new ArrayList<>();
        for (final CannonType type : CannonType.values())
        {
            planning.setCannonType(type, index -> true);
            text.read(planning);
            assertEquals(strings.get(type.getKey()), text.getTitle());
            files.add(text.getPicture());
        }
        return files;
    }

    /**
     * Test that the card tells what a model of snow cannons can do, then how many the player draws and their cost.
     */
    @Test
    void testCannons()
    {
        final PisteMap developed = TestArea.create(Start.DEVELOPED);
        final Planning other = new Planning(developed.getEditor(), view);
        final CannonText text = new CannonText(strings, cannonCosts, rules);
        text.read(other);
        assertNull(text.getPicture());

        other.choose(Tool.CANNONS);
        text.read(other);
        assertFalse(text.isPriced());
        assertEquals(strings.get("card.start"), text.getNames().get(2));
        assertEquals("-3 °C", text.getValues().get(2));
        assertEquals(CardText.NONE, text.getValues().get(0));

        final Path path = developed.getEditor().getResort().runs().get(0).path();
        int index = 0;
        while (!view.isVisible(path.getPoint(index)))
        {
            index++;
        }
        other.move(view.getX(path.getPoint(index)), view.getY(path.getPoint(index)));
        text.read(other);
        assertTrue(text.isPriced());
        assertEquals("1", text.getValues().get(0));
        assertEquals(CardText.group(cannonCosts.getCost(other.getCannons().line())),
                     text.getValues().get(text.getValues().size() - 1));

        other.setCannonType(CannonType.SNOW_FACTORY, i -> true);
        text.read(other);
        assertTrue(text.getValues().contains(strings.get("card.any_weather")));
        assertTrue(text.getValues().contains(strings.get("card.any_wind")));
    }

    /**
     * Test that each type has its own picture, all of the same size.
     */
    @Test
    void testPictures()
    {
        final Set<List<Integer>> pictures = new HashSet<>();
        final List<ResourceKey> files = getCannonPictures();
        final LiftText text = new LiftText(strings, costs);
        planning.choose(Tool.LIFT);
        for (final LiftType type : LiftType.values())
        {
            planning.setLiftType(type, index -> true);
            text.read(planning);
            files.add(text.getPicture());
        }
        final PixelBuffer first = CardPictures.read(resources, files.get(0));
        for (final ResourceKey file : files)
        {
            final PixelBuffer picture = CardPictures.read(resources, file);
            assertEquals(first.getWidth(), picture.getWidth());
            assertEquals(first.getHeight(), picture.getHeight());
            final int[] small = CardPictures.resize(picture, 32, 18);
            pictures.add(List.of(small[0], small[200], small[300], small[400], small[500]));
        }
        assertEquals(LiftType.values().length + CannonType.values().length, pictures.size());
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
        }, CardPictures.resize(picture, 2, 1));
    }
}
