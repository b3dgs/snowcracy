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
package com.b3dgs.snowcracy.setup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Preset;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.MapSettings;
import org.junit.jupiter.api.Test;

/**
 * Test {@link NewGame}.
 */
final class NewGameTest
{
    /** The game. */
    private final NewGame game = new NewGame();

    /**
     * Create the test.
     */
    NewGameTest()
    {
        super();
    }

    /**
     * Test that the first settings are those of the average mountain and of the usual game.
     */
    @Test
    void testUsual()
    {
        assertEquals(MapSettings.of(1), game.getMountain());
        assertEquals(Start.EMPTY, game.getStart());
        assertEquals(Difficulty.USUAL, game.getDifficulty());
        assertEquals(8 + Weight.values().length, game.getSettings().size());
    }

    /**
     * Test that the settings of a game are taken, on the next mountain, then set back but the mountain number.
     */
    @Test
    void testCopy()
    {
        final Difficulty difficulty = new Difficulty(Map.of(Weight.CASH, Integer.valueOf(150)));
        final MapSettings last = new MapSettings(38, 3000, 60, 0.1, 0.9, 0.7, Exposure.NORTH);
        game.copy(last, new Start(40), difficulty);
        assertEquals(new MapSettings(39, 3000, 60, 0.1, 0.9, 0.7, Exposure.NORTH), game.getMountain());
        assertEquals(new Start(40), game.getStart());
        assertEquals(difficulty, game.getDifficulty());

        game.reset();
        assertEquals(MapSettings.of(39), game.getMountain());
        assertEquals(Start.EMPTY, game.getStart());
        assertEquals(Difficulty.USUAL, game.getDifficulty());

        game.copy(MapSettings.of(NewGame.LAST), Start.EMPTY, Difficulty.USUAL);
        assertEquals(1, game.getMountain().seed());
    }

    /**
     * Test that a preset sets every weight and nothing else, that no slider then looks changed, and that the values of
     * the player belong to no preset.
     */
    @Test
    void testPreset()
    {
        for (final Preset preset : Preset.values())
        {
            game.choose(preset);
            assertEquals(preset, game.getPreset());
            assertEquals(preset.getDifficulty(), game.getDifficulty());
            assertEquals(MapSettings.of(1), game.getMountain());
            assertEquals(Start.EMPTY, game.getStart());
            game.getSettings().forEach(setting -> assertFalse(setting.isChanged(), setting.getKey()));
        }
        final Setting last = game.getSettings().get(game.getSettings().size() - 1);
        last.move(1);
        assertTrue(last.isChanged());
        assertNull(game.getPreset());
        game.movePreset(-1);
        assertEquals(Preset.REALISTIC, game.getPreset());
        game.movePreset(-1);
        assertEquals(Preset.BALANCED, game.getPreset());
        game.reset();
        assertEquals(Preset.BALANCED, game.getPreset());
    }

    /**
     * Test that a random mountain changes nothing else.
     */
    @Test
    void testRandom()
    {
        game.drawMountain(new RandomSource(3));
        final MapSettings first = game.getMountain();
        assertNotEquals(MapSettings.of(first.seed()), first);
        assertEquals(Start.EMPTY, game.getStart());
        assertEquals(Difficulty.USUAL, game.getDifficulty());
        game.drawMountain(new RandomSource(4));
        assertNotEquals(first, game.getMountain());
    }

    /**
     * Test that a mountain made by hand has its own settings, whatever its number, until one of them is changed, and
     * that the random mountain is found again after it.
     */
    @Test
    void testArea()
    {
        game.drawMountain(new RandomSource(3));
        final MapSettings random = game.getMountain();
        for (final Area area : Area.values())
        {
            game.choose(area);
            assertEquals(area, game.getArea());
            assertEquals(area == Area.RANDOM ? random : area.createSettings(random.seed()), game.getMountain());
            assertEquals(random, game.getRandomMountain());
        }
        final Setting number = game.getSettings().get(0);
        number.move(1);
        assertEquals(Area.BALCONY.createSettings(random.seed() + 1), game.getMountain());
        final Setting height = game.getSettings().get(1);
        assertFalse(height.isChanged());
        height.move(1);
        assertTrue(height.isChanged());
        assertEquals(Area.RANDOM, game.getArea());
        assertEquals(game.getMountain(), game.getRandomMountain());
        height.move(-1);
        assertEquals(Area.BALCONY, game.getArea());

        game.moveArea(1);
        assertEquals(Area.BALCONY, game.getArea());
        game.moveArea(-1);
        assertEquals(Area.NEEDLES, game.getArea());
        game.copy(game.getMountain(), Start.EMPTY, Difficulty.USUAL);
        assertEquals(Area.NEEDLES.createSettings(random.seed() + 2), game.getMountain());
        game.moveArea(-Area.values().length);
        assertEquals(MapSettings.of(random.seed() + 2), game.getMountain());
        game.choose(Area.CONE);
        game.drawMountain(new RandomSource(4));
        assertEquals(Area.RANDOM, game.getMountain().area());
    }

    /**
     * Test that a new game after one saved when a mountain made by hand had another height takes the present one.
     */
    @Test
    void testOldArea()
    {
        final MapSettings own = Area.HILLS.createSettings(4);
        final MapSettings old = new MapSettings(4,
                                                own.maxHeight() - 400,
                                                own.maxSlope(),
                                                own.flatness(),
                                                own.trees(),
                                                own.liftAccess(),
                                                own.exposure(),
                                                Area.HILLS);
        game.copy(old, Start.EMPTY, Difficulty.USUAL);
        assertEquals(Area.HILLS, game.getArea());
        assertEquals(Area.HILLS.createSettings(5), game.getMountain());
    }

    /**
     * Test that a setting goes by steps and stays between its bounds.
     */
    @Test
    void testSetting()
    {
        for (final Setting setting : game.getSettings())
        {
            assertFalse(setting.isChanged());
            assertEquals(setting.getShare(), setting.getUsualShare());
            setting.setShare(2);
            assertEquals(setting.getMost(), setting.getValue(), setting.getKey());
            setting.move(1);
            assertEquals(setting.getMost(), setting.getValue());
            assertEquals(1, setting.getShare());
            setting.move(-1);
            assertTrue(setting.getValue() < setting.getMost());
            setting.setShare(0);
            setting.move(-1);
            assertEquals(setting.getLeast(), setting.getValue());
        }
    }
}
