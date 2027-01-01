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

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownPlanning;

/**
 * Test {@link TownHud}, {@link TownCardText} and {@link TownText}.
 */
final class TownHudTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1600;
    /** The height of the frame. */
    private static final int HEIGHT = 900;
    /** The size of the letters. */
    private static final int SIZE = 16;

    /** The resources of the game. */
    private final Resources resources = Game.createResources();
    /** The fonts. */
    private final Fonts fonts = Fonts.load(resources);
    /** The area. */
    private final PisteMap map = TestArea.create(Start.EMPTY);
    /** What is planned on the mountain. */
    private final Resort resort = map.getEditor().getResort();
    /** Its days. */
    private final Season season = TestArea.createSeason(map, false);
    /** What the player does. */
    private final TownPlanning planning = new TownPlanning(season.getTownEditor());

    /**
     * Create the test.
     */
    TownHudTest()
    {
        super();
    }

    /**
     * Find the buttons of the whole frame.
     * 
     * @param hud The buttons.
     * @return Their commands.
     */
    private static Set<Command> findAll(TownHud hud)
    {
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int i = 0; i < WIDTH / 10 * (HEIGHT / 10); i++)
        {
            final int x = i % (WIDTH / 10) * 10;
            final int y = i / (WIDTH / 10) * 10;
            final Command command = hud.find(x, y);
            if (command != null)
            {
                found.add(command);
                assertTrue(hud.contains(x, y));
            }
        }
        return found;
    }

    /**
     * Find the first line with a building.
     * 
     * @param hud The buttons.
     * @return The line, in pixels.
     */
    private static int findBuildings(TownHud hud)
    {
        int y = 0;
        while (hud.find(20, y) == null)
        {
            y++;
        }
        return y;
    }

    /**
     * Test that a groomer is sold from its garage.
     */
    @Test
    void testGroomers()
    {
        final TownHud hud = new TownHud(resources,
                                        new RecordingBackend().getTextureStore(),
                                        fonts,
                                        Strings.load(resources, Strings.REFERENCE),
                                        new Volumes(),
                                        true);
        hud.setFrame(WIDTH, HEIGHT);
        hud.setTime(600, 700);
        final Structure garage = season.getTownEditor()
                                       .getPlan()
                                       .getStructures()
                                       .stream()
                                       .filter(structure -> structure.type() == StructureType.GROOMER_GARAGE)
                                       .findFirst()
                                       .orElseThrow();
        planning.move(garage.tx(), garage.ty());
        planning.click();
        assertEquals(garage, planning.getSelectedStructure());
        hud.show(planning, season, resort, null, null);
        final Set<Command> found = findAll(hud);
        assertTrue(found.contains(Command.GROOMER_BUY));
        assertTrue(found.contains(Command.GROOMER_SELL));
        assertFalse(hud.isOff(Command.GROOMER_BUY), "A garage has three places");
        while (season.getOperation().getCare().getFleet().hasPlace())
        {
            assertTrue(season.getOperation().getCare().getFleet().buy());
        }
        hud.show(planning, season, resort, null, null);
        assertTrue(hud.isOff(Command.GROOMER_BUY), "The pointer tells why");
        hud.close();
    }

    /**
     * Test that all the tools and buildings can be pressed, and do not move when the panel says less.
     */
    @Test
    void testButtons()
    {
        final TownHud hud = new TownHud(resources,
                                        new RecordingBackend().getTextureStore(),
                                        fonts,
                                        Strings.load(resources, Strings.REFERENCE),
                                        new Volumes(),
                                        true);
        hud.setFrame(WIDTH, HEIGHT);
        hud.setTime(600, 700);
        hud.show(planning, season, resort, null, null);
        final Set<Command> expected = EnumSet.copyOf(Command.getTownTools(true));
        expected.addAll(Command.BUILDINGS);
        expected.addAll(Command.SPEEDS);
        expected.addAll(EnumSet.of(Command.CLOSER, Command.FARTHER));
        expected.remove(Command.GROOMER_SELL);
        expected.addAll(Command.FOLDS);
        assertEquals(expected, findAll(hud));

        final int before = findBuildings(hud);
        planning.choose(StructureType.HOTEL);
        hud.show(planning, season, resort, null, null);
        assertEquals(before, findBuildings(hud));
        assertFalse(hud.contains(WIDTH / 2.0, HEIGHT / 2.0));
        hud.toggle(Command.BUDGET);
        hud.show(planning, season, resort, Command.EXIT, null);
        expected.remove(Command.FOLD_CARD);
        assertEquals(expected, findAll(hud));
        hud.show(planning, season, resort, Command.EXIT, "hud.unsaved");
        expected.remove(Command.FOLD_PANEL);
        assertEquals(expected, findAll(hud));
        hud.toggle(Command.SCHOOL);
        hud.show(planning, season, resort, null, null);
        expected.add(Command.FOLD_PANEL);
        assertEquals(expected, findAll(hud));
        hud.close();
    }

    /**
     * Count what is drawn.
     * 
     * @param hud The buttons.
     * @param renderer The renderer.
     * @return The number of commands of the frame.
     */
    private static int count(TownHud hud, RecordingBackend renderer)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 4096);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            hud.draw(commands, shapes);
        }
        return commands.size();
    }

    /**
     * Test that each button that does something is lit under the pointer, and only then.
     */
    @Test
    void testLight()
    {
        final RecordingBackend renderer = new RecordingBackend();
        final TownHud hud = new TownHud(resources,
                                        renderer.getTextureStore(),
                                        fonts,
                                        Strings.load(resources, Strings.REFERENCE),
                                        new Volumes(),
                                        true);
        hud.setFrame(WIDTH, HEIGHT);
        hud.show(planning, season, resort, null, null);
        hud.setZoom(true, false);
        final int plain = count(hud, renderer);
        final Set<Command> lit = EnumSet.noneOf(Command.class);
        for (int i = 0; i < WIDTH / 10 * (HEIGHT / 10); i++)
        {
            final int x = i % (WIDTH / 10) * 10;
            final int y = i / (WIDTH / 10) * 10;
            final Command command = hud.find(x, y);
            if (command != null && !lit.contains(command))
            {
                hud.unlight();
                hud.light(x, y, Hover.DURATION);
                hud.light(x, y, Hover.DURATION);
                if (count(hud, renderer) > plain)
                {
                    lit.add(command);
                }
            }
        }
        final Set<Command> expected = findAll(hud);
        expected.removeAll(EnumSet.of(Command.REMOVE, Command.UNDO, Command.FARTHER));
        assertEquals(expected, lit);

        hud.unlight();
        assertEquals(plain, count(hud, renderer));
        hud.close();
    }

    /**
     * Get the height of the card.
     * 
     * @param card The card, at the top right of the frame.
     * @return The height, in pixels.
     */
    private static int getHeight(FigureCard card)
    {
        int y = 0;
        while (card.contains(WIDTH - 1.0, y))
        {
            y++;
        }
        return y;
    }

    /**
     * Test that the card has one size with room for all it shows in each language, for the town, each building and a road.
     */
    @Test
    void testCard()
    {
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(resources, language);
            final TownCardText text = new TownCardText(strings);
            final FigureCard card = new FigureCard(new RecordingBackend().getTextureStore(), fonts, text);
            text.read(planning, season);
            card.show(SIZE);
            assertTrue(card.getLeast() <= card.getWidth(), language);
            card.setPlace(WIDTH, 0, 0, HEIGHT);
            final int height = getHeight(card);
            for (final StructureType type : StructureType.values())
            {
                if (!type.isLandmark())
                {
                    planning.choose(type);
                    text.read(planning, season);
                    card.show(SIZE);
                    assertTrue(card.getLeast() <= card.getWidth(), language + type);
                    assertEquals(height, getHeight(card));
                }
            }
            planning.chooseRoad();
            text.read(planning, season);
            card.show(SIZE);
            assertTrue(card.getLeast() <= card.getWidth(), language);
            planning.cancel();
            card.close();
        }
    }

    /**
     * Test that each part is hidden, that the volumes bring the panel back, and that a card is closed.
     */
    @Test
    void testFolds()
    {
        final TownHud hud = new TownHud(resources,
                                        new RecordingBackend().getTextureStore(),
                                        fonts,
                                        Strings.load(resources, "de"),
                                        new Volumes(),
                                        true);
        final Folds folds = new Folds();
        hud.setFolds(folds);
        hud.setFrame(WIDTH, HEIGHT);
        hud.show(planning, season, resort, null, null);
        assertTrue(findAll(hud).containsAll(Command.FOLDS));
        Command.FOLDS.forEach(folds::toggle);
        hud.show(planning, season, resort, null, null);
        final Set<Command> expected = EnumSet.copyOf(Command.FOLDS);
        expected.addAll(Command.SPEEDS);
        expected.addAll(EnumSet.of(Command.CLOSER, Command.FARTHER));
        assertEquals(expected, findAll(hud));
        assertFalse(hud.hasPopup());

        hud.toggleSound();
        hud.show(planning, season, resort, null, null);
        assertTrue(hud.hasPopup());
        assertTrue(findAll(hud).containsAll(Command.VOLUMES));
        hud.closePopup();
        hud.toggle(Command.BUDGET);
        hud.show(planning, season, resort, null, null);
        assertTrue(hud.hasPopup());
        assertFalse(findAll(hud).contains(Command.FOLD_CARD));
        planning.choose(StructureType.HOTEL);
        assertFalse(hud.hasPopup(), "The click is for the building");
        planning.cancel();
        hud.closePopup();
        hud.show(planning, season, resort, null, null);
        assertFalse(hud.hasPopup());
        assertEquals(expected, findAll(hud));
        hud.close();
    }
}
