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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.guide.Advice;
import com.b3dgs.snowcracy.guide.GuideMarks;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.TestBlast;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link Hud} and {@link PlanningText}.
 */
final class HudTest
{
    /** The width of the frame. */
    private static final int WIDTH = 1280;
    /** The height of the frame. */
    private static final int HEIGHT = 800;
    /** The place of the panel. */
    private static final int PANEL = 100;

    /** The buttons that hide a part. */
    private static final Set<Command> FOLDS = EnumSet.of(Command.FOLD_MENU, Command.FOLD_PANEL, Command.FOLD_REPORT);

    /** The texts. */
    private final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
    /** The textures. */
    private final RecordingBackend renderer = new RecordingBackend();
    /** The buttons and the panel. */
    private final Hud hud = create(Strings.REFERENCE);
    /** The area. */
    private final PisteMap map = TestArea.create(Start.EMPTY);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, false);
    /** What the player does. */
    private final Planning planning = new Planning(map.getEditor(), view);

    /**
     * Create the test.
     */
    HudTest()
    {
        super();
        hud.setPlace(WIDTH, HEIGHT, PANEL, PANEL);
        hud.setDayPlace(0, false, HEIGHT, HEIGHT);
    }

    /**
     * Create the buttons and the panel.
     * 
     * @param language The language.
     * @return What is over the map.
     */
    private Hud create(String language)
    {
        return new Hud(Game.createResources(),
                       renderer.getTextureStore(),
                       Fonts.load(Game.createResources()),
                       Strings.load(Game.createResources(), language),
                       new Volumes(),
                       true);
    }

    /**
     * Find the buttons of the whole frame.
     * 
     * @return Their commands.
     */
    private Set<Command> findAll()
    {
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int x = 0; x < WIDTH; x += 10)
        {
            for (int y = 0; y < HEIGHT; y += 10)
            {
                final Command command = hud.find(x, y);
                if (command != null)
                {
                    found.add(command);
                    assertTrue(hud.contains(x, y));
                }
            }
        }
        return found;
    }

    /**
     * Test that the levels are there only for a run, the types only for a lift, the models only for snow cannons.
     */
    @Test
    void testButtons()
    {
        hud.show(planning, season, null, null);
        final Set<Command> expected = EnumSet.copyOf(Command.TOOLS);
        expected.addAll(FOLDS);
        expected.addAll(Command.SPEEDS);
        expected.addAll(EnumSet.of(Command.CLOSER, Command.FARTHER));
        assertEquals(expected, findAll());
        assertTrue(hud.contains(PANEL + 1, PANEL + 1));
        assertNull(hud.find(PANEL + 60, PANEL + 1));
        assertTrue(hud.contains(PANEL + 60, PANEL + 1));
        assertFalse(hud.contains(WIDTH / 2.0, HEIGHT / 2.0));

        planning.choose(Tool.RUN);
        hud.show(planning, season, null, null);
        final Set<Command> levels = EnumSet.copyOf(expected);
        levels.addAll(Command.LEVELS);
        assertEquals(levels, findAll());

        planning.choose(Tool.LIFT);
        hud.show(planning, season, null, null);
        final Set<Command> types = EnumSet.copyOf(expected);
        types.addAll(Command.TYPES);
        assertEquals(types, findAll());

        planning.choose(Tool.CANNONS);
        hud.show(planning, season, null, null);
        final Set<Command> cannons = EnumSet.copyOf(expected);
        cannons.addAll(Command.SNOW);
        assertEquals(cannons, findAll());
        hud.close();
    }

    /**
     * Count what is drawn.
     * 
     * @return The number of commands of the frame.
     */
    private int count()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 4096);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            hud.draw(commands, shapes);
        }
        return commands.size();
    }

    /**
     * Test that each button but those of the time is explained once the pointer stays on it, also when it does nothing.
     */
    @Test
    void testTips()
    {
        hud.setKeys(command -> command == Command.LIFT ? "L" : null);
        planning.choose(Tool.LIFT);
        hud.show(planning, season, null, null);
        hud.setZoom(true, false);
        final int plain = count();
        final Set<Command> told = EnumSet.noneOf(Command.class);
        final Set<Command> expected = findAll();
        for (int x = 5; x < WIDTH; x += 10)
        {
            for (int y = 5; y < HEIGHT; y += 10)
            {
                final Command command = hud.find(x, y);
                if (command != null && !told.contains(command))
                {
                    hud.light(x, y, 0);
                    hud.light(x, y, Hover.DURATION);
                    final int lit = count();
                    hud.light(x, y, Tooltip.DELAY);
                    if (count() > lit)
                    {
                        told.add(command);
                    }
                    hud.light(WIDTH / 2.0, HEIGHT / 2.0, 1);
                }
            }
        }
        assertEquals(expected, told);

        hud.unlight();
        assertEquals(plain, count());
        hud.close();
    }

    /**
     * Test that each button that does something is lit under the pointer, and only then.
     */
    @Test
    void testLight()
    {
        planning.choose(Tool.LIFT);
        hud.show(planning, season, null, null);
        hud.setZoom(true, false);
        final int plain = count();
        final Set<Command> lit = EnumSet.noneOf(Command.class);
        for (int x = 5; x < WIDTH; x += 10)
        {
            for (int y = 5; y < HEIGHT; y += 10)
            {
                if (hud.find(x, y) != null)
                {
                    hud.unlight();
                    hud.light(x, y, Hover.DURATION);
                    hud.light(x, y, Hover.DURATION);
                    if (count() > plain)
                    {
                        lit.add(hud.find(x, y));
                    }
                }
            }
        }
        final Set<Command> expected = findAll();
        expected.removeAll(EnumSet.of(Command.REMOVE, Command.UNDO, Command.FARTHER));
        assertEquals(expected, lit);

        hud.light(WIDTH - 40.0, 30, 1);
        hud.unlight();
        assertEquals(plain, count());
        hud.close();
    }

    /**
     * Test that the button that ends the game can be left out.
     */
    @Test
    void testNoExit()
    {
        final Hud other = new Hud(Game.createResources(),
                                  renderer.getTextureStore(),
                                  Fonts.load(Game.createResources()),
                                  strings,
                                  new Volumes(),
                                  false);
        other.setPlace(WIDTH, HEIGHT, PANEL, PANEL);
        other.setDayPlace(0, false, HEIGHT, HEIGHT);
        hud.show(planning, season, null, null);
        other.show(planning, season, null, null);
        int count = 0;
        for (int y = 0; y < HEIGHT; y++)
        {
            assertNotEquals(Command.EXIT, other.find(WIDTH - 40.0, y));
            count += hud.find(WIDTH - 40.0, y) == Command.EXIT ? 1 : 0;
        }
        assertTrue(count > 0);
        other.close();
        hud.close();
    }

    /**
     * Test that the buttons of the tools and of the zoom are all in a small frame.
     */
    @Test
    void testSmallFrame()
    {
        hud.setPlace(640, 360, 0, 0);
        hud.show(planning, season, null, null);
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int i = 0; i < 640 / 5 * 360; i++)
        {
            final Command command = hud.find(i % (640 / 5) * 5.0, i / (640.0 / 5));
            if (command != null)
            {
                found.add(command);
            }
        }
        found.removeAll(Command.SPEEDS);
        // The button of the day is under the tools there.
        final Set<Command> expected = EnumSet.copyOf(Command.TOOLS);
        expected.addAll(EnumSet.of(Command.FOLD_MENU, Command.FOLD_PANEL));
        expected.addAll(EnumSet.of(Command.CLOSER, Command.FARTHER));
        assertEquals(expected, found);
        hud.close();
    }

    /**
     * Test that the buttons of the zoom, beside the tools in a low frame, leave the button that hides the tools whole.
     */
    @Test
    void testLowFrame()
    {
        hud.setPlace(1024, 600, 0, 0);
        hud.show(planning, season, null, null);
        final Map<Command, Integer> areas = new EnumMap<>(Command.class);
        for (int i = 0; i < 1024 * 600; i++)
        {
            final Command command = hud.find(i % 1024, i / 1024.0);
            if (command != null)
            {
                areas.merge(command, Integer.valueOf(1), Integer::sum);
            }
        }
        final double whole = areas.get(Command.FOLD_MENU).intValue();
        assertEquals(1.0, areas.get(Command.CLOSER).intValue() / whole, 0.1);
        assertEquals(1.0, areas.get(Command.FARTHER).intValue() / whole, 0.1);
        hud.close();
    }

    /**
     * Test that the day goes under the map when there is room, else over the legend, or on it on a small display.
     */
    @Test
    void testDayPlace()
    {
        hud.setDayPlace(0, false, 200, 300);
        hud.show(planning, season, null, null);
        assertTrue(hud.contains(1, 400));
        assertFalse(hud.contains(1, 280));

        hud.setDayPlace(0, false, HEIGHT - 60, HEIGHT);
        hud.show(planning, season, null, null);
        assertTrue(hud.contains(1, HEIGHT - 80));
        assertFalse(hud.contains(1, HEIGHT - 50));

        final int higher = HEIGHT + 100;
        hud.setPlace(WIDTH, higher, PANEL, PANEL);
        hud.setDayPlace(WIDTH, true, higher - 250, higher);
        hud.show(planning, season, null, null);
        assertTrue(hud.contains(WIDTH - 1, higher - 50));
        assertFalse(hud.contains(1, higher - 50));
        hud.close();
    }

    /**
     * Test that the day hides no button of the tools nor of the zoom, on both sides, from a phone to a large display,
     * in each language.
     * 
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "800, 480", "1280, 720", "1280, 800", "1920, 1080", "2560, 1080"
    })
    void testDayAndButtons(int frameWidth, int frameHeight)
    {
        for (final String language : Strings.LANGUAGES)
        {
            final Hud shown = create(language);
            checkButtons(shown, frameWidth, frameHeight, language);
            shown.close();
        }
    }

    /**
     * Test that the last tool is as high as the first one on a phone, not cut by the edge of the frame.
     * 
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "800, 480", "1280, 720", "1920, 1080"
    })
    void testLastTool(int frameWidth, int frameHeight)
    {
        final Hud shown = create("de");
        shown.setPlace(frameWidth, frameHeight, PANEL, PANEL);
        shown.show(planning, season, null, null);
        int first = 0;
        int last = 0;
        for (int y = 0; y < frameHeight; y++)
        {
            final Command command = shown.find(frameWidth - 20.0, y);
            first += command == Command.LIFT ? 1 : 0;
            last += command == Command.EXIT ? 1 : 0;
        }
        shown.close();
        assertTrue(first > 0);
        assertTrue(Math.abs(first - last) <= 1, first + " and " + last);
    }

    /**
     * Check that the day hides no button.
     * 
     * @param shown The buttons and the panel.
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     * @param language The language.
     */
    private void checkButtons(Hud shown, int frameWidth, int frameHeight, String language)
    {
        shown.setPlace(frameWidth, frameHeight, PANEL, PANEL);
        final Set<Command> expected = EnumSet.copyOf(Command.TOOLS);
        expected.addAll(FOLDS);
        expected.addAll(EnumSet.of(Command.CLOSER, Command.FARTHER));
        for (final boolean right : new boolean[]
        {
            false, true
        })
        {
            shown.setDayPlace(right ? frameWidth - 10.0 : 10, right, frameHeight * 0.88, frameHeight);
            shown.show(planning, season, null, null);
            final Set<Command> found = EnumSet.noneOf(Command.class);
            for (int y = 0; y < frameHeight; y += 5)
            {
                for (int x = 0; x < frameWidth; x += 5)
                {
                    final Command command = shown.find(x, y);
                    if (expected.contains(command))
                    {
                        found.add(command);
                        assertFalse(shown.isOnDay(x, y), command + " in " + language + " at " + frameWidth + " x " + frameHeight);
                    }
                }
            }
            assertEquals(expected, found);
        }
    }

    /**
     * Test that the panel gives the measures of a lift, why it cannot be placed, and what is not linked.
     */
    @Test
    void testText()
    {
        final PlanningText text = new PlanningText(strings);
        season.togglePause();
        assertEquals(List.of(strings.get("hint.start")), text.getLines(planning, season, Page.RESORT, null));
        assertEquals(List.of(strings.get("save.off"), strings.get("hint.start")),
                     text.getLines(planning, season, Page.RESORT, "save.off"));

        final GroundPoint town = map.getEditor().getResort().stations().get(0).getPoint();
        planning.choose(Tool.CANNONS);
        assertEquals(List.of(strings.get("hint.cannon_none")), text.getLines(planning, season, Page.RESORT, null));
        planning.choose(Tool.LIFT);
        assertEquals(List.of(strings.get("hint.lift_first")), text.getLines(planning, season, Page.RESORT, null));
        final GroundPoint start = new GroundPoint(town.x(), town.y() + 900);
        planning.move(view.getX(start), view.getY(start));
        planning.click();
        assertEquals(List.of(strings.get("hint.lift_second")), text.getLines(planning, season, Page.RESORT, null));
        planning.move(view.getX(start) + 15, view.getY(start));
        final List<String> lines = text.getLines(planning, season, Page.RESORT, null);
        assertEquals(strings.get("hint.lift_second"), lines.get(0));
        assertEquals(strings.get("problem.flat"), lines.get(1));

        map.getEditor().add(map.getEditor().draftLift(List.of(town, new GroundPoint(town.x(), town.y() + 900)), null));
        planning.cancel();
        planning.cancel();
        assertEquals(2, text.getLines(planning, season, Page.RESORT, null).size());
        assertTrue(text.getLines(planning, season, Page.RESORT, null).get(1).contains("1"));
        hud.close();
    }

    /**
     * Test that the note of the guide hides no button, in each language and from a phone to a large display, that it
     * stops the clicks, and that it can be closed.
     * 
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "800, 480", "1280, 720", "1920, 1080"
    })
    void testGuide(int frameWidth, int frameHeight)
    {
        final GuideMarks marks = new GuideMarks();
        for (final String language : Strings.LANGUAGES)
        {
            final Hud told = new Hud(Game.createResources(),
                                     renderer.getTextureStore(),
                                     Fonts.load(Game.createResources()),
                                     Strings.load(Game.createResources(), language),
                                     new Volumes(),
                                     true);
            told.setPlace(frameWidth, frameHeight, 0, frameHeight / 10.0);
            told.setDayPlace(0, false, frameHeight * 0.88, frameHeight);
            told.show(planning, season, null, null);
            final Set<Command> buttons = findAll(told, frameWidth, frameHeight);
            for (final Advice advice : Advice.values())
            {
                told.getNote().show(advice, season);
                told.setGuided(advice != null, true);
                told.show(planning, season, null, null);
                told.getNote().place(told, marks);
                final Set<Command> expected = EnumSet.copyOf(buttons);
                if (!advice.isOnMap())
                {
                    expected.add(Command.GUIDE_CLOSE);
                }
                assertEquals(expected, findAll(told, frameWidth, frameHeight), advice + " in " + language);
            }
            // The map takes the clicks under the note while something is drawn on it.
            planning.choose(Tool.LIFT);
            told.show(planning, season, null, null);
            assertTrue(findAll(told, frameWidth, frameHeight).contains(Command.GUIDE_CLOSE));
            final int stopped = count(told, frameWidth, frameHeight);
            told.getNote().show(null, season);
            told.setGuided(false, true);
            assertEquals(count(told, frameWidth, frameHeight), stopped, "The note stops no click");
            planning.cancel();
            told.close();
        }
        hud.close();
    }

    /**
     * Count the places where the map takes no click, without the button that closes the note.
     * 
     * @param shown The buttons and the panel.
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     * @return The number of places.
     */
    private static int count(Hud shown, int frameWidth, int frameHeight)
    {
        int stopped = 0;
        for (int i = 0; i < frameWidth / 5 * (frameHeight / 5); i++)
        {
            final double x = i % (frameWidth / 5) * 5.0;
            final double y = i / (frameWidth / 5) * 5.0;
            if (shown.contains(x, y) && shown.find(x, y) != Command.GUIDE_CLOSE)
            {
                stopped++;
            }
        }
        return stopped;
    }

    /**
     * Find the buttons of a frame.
     * 
     * @param shown The buttons and the panel.
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     * @return Their commands.
     */
    private static Set<Command> findAll(Hud shown, int frameWidth, int frameHeight)
    {
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int i = 0; i < frameWidth / 5 * (frameHeight / 5); i++)
        {
            final Command command = shown.find(i % (frameWidth / 5) * 5.0, i / (frameWidth / 5) * 5.0);
            if (command != null)
            {
                found.add(command);
            }
        }
        return found;
    }

    /**
     * Find a line of a button.
     * 
     * @param command What it asks.
     * @return The line, 0 without this button.
     */
    private int findLine(Command command)
    {
        for (int y = 0; y < HEIGHT; y += 10)
        {
            for (int x = 0; x < WIDTH; x += 10)
            {
                if (hud.find(x, y) == command)
                {
                    return y;
                }
            }
        }
        return 0;
    }

    /**
     * Test that the clocks are over the day, on both sides of the map, and change without another picture.
     */
    @Test
    void testClocks()
    {
        for (final boolean right : new boolean[]
        {
            false, true
        })
        {
            hud.setDayPlace(right ? WIDTH : 0, right, HEIGHT, HEIGHT);
            hud.show(planning, season, null, null);
            int buttons = 0;
            int plates = 0;
            final int y = findLine(Command.PAUSE);
            for (int x = 0; x < WIDTH; x++)
            {
                buttons += hud.find(x, y) == null ? 0 : 1;
                plates += hud.contains(x, y) && hud.find(x, y) == null ? 1 : 0;
            }
            assertTrue(buttons > 0);
            assertTrue(plates > 100, "The clocks stop the clicks");
        }
        hud.close();
    }

    /**
     * Test that the panel tells about the rules, the loans and the price the player chooses, in each language.
     */
    @Test
    void testPages()
    {
        for (final String language : Strings.LANGUAGES)
        {
            final Season days = TestArea.createSeason(map, false);
            final PlanningText text = new PlanningText(Strings.load(Game.createResources(), language));
            assertEquals(2, text.getLines(planning, days, Page.RULES, null).size());
            assertEquals(1, text.getLines(planning, days, Page.MONEY, null).size());
            days.getBudget().getTreasury().borrow();
            assertEquals(2, text.getLines(planning, days, Page.MONEY, null).size());
            for (final Automation automation : Automation.values())
            {
                days.toggle(automation);
            }
            assertEquals(11, text.getLines(planning, days, Page.RULES, null).size());
            assertEquals(3, text.getLines(planning, days, Page.MONEY, null).size());
            assertTrue(text.getLines(planning, days, Page.STAFF, null).size() >= 4);
        }
        hud.close();
    }

    /**
     * Test that a selected lift or run has the buttons to close it with all the boxes ticked, and that only a run can
     * open anyway, once the player opens the runs.
     */
    @Test
    void testOrders()
    {
        final PisteMap developed = TestArea.create(Start.DEVELOPED);
        final Season built = TestArea.createSeason(developed, true);
        final Planning plan = new Planning(developed.getEditor(), TestArea.open(developed, WIDTH, HEIGHT));
        final Set<Command> closing = EnumSet.of(Command.ORDER_AUTOMATIC, Command.ORDER_CLOSED);
        select(plan, () -> plan.getSelectedLift() != null);
        assertEquals(closing, findOrders(plan, built));
        select(plan, () -> plan.getSelectedRun() != null);
        assertEquals(closing, findOrders(plan, built));
        built.toggle(Automation.OPENING);
        assertEquals(EnumSet.of(Command.ORDER_AUTOMATIC, Command.ORDER_OPEN, Command.ORDER_CLOSED),
                     findOrders(plan, built));
    }

    /**
     * Click on the map until something is selected.
     * 
     * @param plan What the player is doing.
     * @param found Tells whether it is what is looked for.
     */
    private static void select(Planning plan, BooleanSupplier found)
    {
        for (int i = 0; i < WIDTH * HEIGHT && !found.getAsBoolean(); i += 7)
        {
            plan.move(i % WIDTH, i / WIDTH);
            plan.click();
        }
        assertTrue(found.getAsBoolean());
    }

    /**
     * Find the buttons of the orders.
     * 
     * @param plan What the player is doing.
     * @param days The days.
     * @return Those shown.
     */
    private Set<Command> findOrders(Planning plan, Season days)
    {
        hud.show(plan, days, null, null);
        final Set<Command> found = findAll();
        found.retainAll(Command.ORDERS);
        return found;
    }

    /**
     * Test that the buttons of the rules and of the money are under the panel, those of the price only when the player
     * chooses it, and that a box is ticked with the name of the rule.
     */
    @Test
    void testRows()
    {
        planning.cancel();
        assertEquals(EnumSet.noneOf(Command.class), findRow());
        hud.askRules(true);
        assertTrue(hud.isAsked(Page.RULES));
        assertEquals(EnumSet.of(Command.OPENING,
                                Command.SAFETY,
                                Command.GROOMING,
                                Command.OVERHAUL,
                                Command.BLASTING,
                                Command.EVENING,
                                Command.EVENTS,
                                Command.PRICE,
                                Command.HIRING,
                                Command.SHUTTLES,
                                Command.GUIDE),
                     findRow());
        season.toggle(Automation.PRICE);
        season.toggle(Automation.HIRING);
        season.toggle(Automation.SHUTTLES);
        assertEquals(EnumSet.copyOf(Command.AUTOMATIONS), findRow());
        hud.askCard(Command.BUDGET);
        assertFalse(hud.isAsked(Page.RULES));
        assertEquals(EnumSet.copyOf(Command.MONEY), findRow());
        assertEquals(0, countHidden(), "buttons under the card");
        hud.askCard(Command.STAFF);
        assertTrue(hud.isAsked(Page.STAFF));
        assertFalse(hud.isAsked(Page.MONEY));
        assertEquals(EnumSet.copyOf(Command.PEOPLE), findRow());
        assertEquals(0, countHidden(), "buttons under the card");
        hud.askCard(Command.BUDGET);
        assertFalse(hud.isAsked(Page.STAFF));
        season.toggle(Automation.PRICE);
        season.toggle(Automation.HIRING);
        assertEquals(EnumSet.of(Command.BORROW, Command.REPAY, Command.PRICE), findRow());
        hud.askCard(Command.STAMPS);
        assertTrue(hud.isAsked(Page.STAMPS));
        assertEquals(EnumSet.of(Command.STAMPS), findRow());
        assertEquals(0, countHidden(), "buttons under the card");
        hud.askSound(true);
        assertTrue(hud.isAsked(Page.SOUND));
        assertFalse(hud.isAsked(Page.STAMPS));
        assertEquals(EnumSet.copyOf(Command.VOLUMES), findRow());
        hud.askRules(false);
        assertFalse(hud.isAsked(Page.SOUND));
        assertEquals(EnumSet.noneOf(Command.class), findRow());
        planning.choose(Tool.LIFT);
        assertEquals(EnumSet.copyOf(Command.TYPES), findRow());
        hud.close();
    }

    /**
     * Test that the board of the ski school takes the place of the booklet of stamps, with its button alone.
     */
    @Test
    void testSchool()
    {
        planning.cancel();
        hud.askCard(Command.STAMPS);
        hud.askCard(Command.SCHOOL);
        assertTrue(hud.isAsked(Page.SCHOOL));
        assertFalse(hud.isAsked(Page.STAMPS));
        assertEquals(EnumSet.of(Command.SCHOOL), findRow());
        assertEquals(0, countHidden(), "buttons under the card");
        hud.askCard(null);
        assertFalse(hud.isAsked(Page.SCHOOL));
        hud.close();
    }

    /**
     * Test that the booklet of stamps opens by itself once when a game is lost, inside the frame, beside the button that
     * starts a new one.
     * 
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1280, 800", "800, 480", "640, 360"
    })
    void testLost(int frameWidth, int frameHeight)
    {
        hud.setPlace(frameWidth, frameHeight, 0, 0);
        hud.show(planning, season, null, null);
        assertFalse(hud.isAsked(Page.STAMPS));
        TestArea.lose(season);
        hud.show(planning, season, null, null);
        assertTrue(hud.isAsked(Page.STAMPS));
        final Set<Command> found = EnumSet.noneOf(Command.class);
        boolean covered = false;
        int card = 0;
        for (int y = 0; y < frameHeight; y += 2)
        {
            for (int x = 0; x < frameWidth; x += 2)
            {
                final boolean on = hud.isOnBudget(x, y);
                card += on ? 1 : 0;
                assertFalse(on && y >= frameHeight - 2, "The card goes out of the frame");
                // The button of the tools column is not the one beside the booklet.
                final Command command = x < frameWidth / 2 ? hud.find(x, y) : null;
                if (command == Command.STAMPS || command == Command.NEW)
                {
                    found.add(command);
                    covered |= on;
                }
            }
        }
        assertEquals(EnumSet.of(Command.STAMPS, Command.NEW), found);
        assertFalse(covered, "The card hides a button");
        assertTrue(card > 0);
        hud.askCard(null);
        hud.show(planning, season, null, null);
        assertFalse(hud.isAsked(Page.STAMPS), "It opens once");
        hud.close();
    }

    /**
     * Test that the buttons of the booklet and of the ski school come with the first lift, and not the one of a new game.
     */
    @Test
    void testBooklet()
    {
        final PisteMap built = TestArea.create(Start.DEVELOPED);
        hud.show(new Planning(built.getEditor(), view), TestArea.createSeason(built, true), null, null);
        boolean stamps = false;
        boolean school = false;
        for (int i = 0; i < WIDTH / 2 * HEIGHT; i += 7)
        {
            final Command command = hud.find(i % (WIDTH / 2), i / (WIDTH / 2.0));
            stamps |= command == Command.STAMPS;
            school |= command == Command.SCHOOL;
            assertNotEquals(Command.NEW, command);
        }
        assertTrue(stamps);
        assertTrue(school);
        hud.close();
    }

    /**
     * Count the points of the buttons that the card of the budget, or of the staff, hides.
     * 
     * @return The number of points.
     */
    private int countHidden()
    {
        hud.show(planning, season, null, null);
        hud.showPageCard(season, planning.getEditor().getResort());
        int hidden = 0;
        int card = 0;
        for (int y = 0; y < HEIGHT; y += 2)
        {
            for (int x = 0; x < WIDTH; x += 2)
            {
                final boolean covered = hud.isOnBudget(x, y);
                card += covered ? 1 : 0;
                hidden += covered && hud.find(x, y) != null ? 1 : 0;
            }
        }
        assertTrue(card > 0, "no card");
        return hidden;
    }

    /**
     * Find the buttons in the left half of the display, without those of the time.
     * 
     * @return What they ask.
     */
    private Set<Command> findRow()
    {
        hud.show(planning, season, null, null);
        final Set<Command> found = EnumSet.noneOf(Command.class);
        for (int y = 0; y < HEIGHT; y += 8)
        {
            for (int x = 0; x < WIDTH * 4 / 5; x += 8)
            {
                final Command command = hud.find(x, y);
                if (command != null && !Command.SPEEDS.contains(command) && !FOLDS.contains(command))
                {
                    found.add(command);
                }
            }
        }
        return found;
    }

    /**
     * Test that the signs to the resorts beside are found on their sides, on any display and over the day, and leave
     * their place to what the player does.
     * 
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     * @param right Whether the day is at the right.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1280, 800, false", "1280, 800, true", "800, 360, false", "800, 480, true", "1920, 1080, false",
        "1920, 1080, true"
    })
    void testWays(int frameWidth, int frameHeight, boolean right)
    {
        planning.cancel();
        final PanelWay way = new PanelWay("Far resort", "In the far valley", false);
        hud.setPlace(frameWidth, frameHeight, 14, PANEL);
        hud.setDayPlace(right ? frameWidth : 0, right, frameHeight, frameHeight);
        hud.show(planning, season, null, null);
        assertEquals(0, countWay(frameWidth, frameHeight, Command.LEFTWARD, 0));
        hud.showWays(way, way, way);
        assertTrue(countWay(frameWidth, frameHeight, Command.LEFTWARD, 0) > 0);
        assertTrue(countWay(frameWidth, frameHeight, Command.RIGHTWARD, frameWidth / 2) > 0);
        assertEquals(0, countWay(frameWidth / 2, frameHeight, Command.RIGHTWARD, 0));
        assertTrue(countWay(frameWidth, frameHeight / 2, Command.ACROSS, 0) > 0);
        final CommandBuffer commands = new CommandBuffer(frameWidth, frameHeight, 512);
        try (Shapes shapes = new Shapes(renderer.getTextureStore()))
        {
            hud.draw(commands, shapes);
            final int both = commands.size();
            hud.showWays(null, new PanelWay("Far resort", "Unfolding", true), null);
            commands.clear();
            hud.draw(commands, shapes);
            assertTrue(commands.size() < both);
        }
        assertEquals(0, countWay(frameWidth, frameHeight, Command.LEFTWARD, 0));
        assertEquals(0, countWay(frameWidth, frameHeight, Command.ACROSS, 0));
        hud.showVisitors(season, true, null);
        assertEquals(0, countWay(frameWidth, frameHeight, Command.RIGHTWARD, 0), "The card comes first");
        hud.close();
    }

    /**
     * Count the points of a sign.
     * 
     * @param right The column after the last one.
     * @param bottom The line after the last one.
     * @param command What the sign asks.
     * @param left The first column.
     * @return The number of points found.
     */
    private int countWay(int right, int bottom, Command command, int left)
    {
        int count = 0;
        for (int y = 0; y < bottom; y += 4)
        {
            for (int x = left; x < right; x += 4)
            {
                if (hud.find(x, y) == command)
                {
                    assertTrue(hud.contains(x, y));
                    assertFalse(hud.isOnDay(x, y));
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Tell whether a button is lit under the pointer.
     * 
     * @param command The command of the button, shown.
     * @return <code>true</code> if it does something.
     */
    private boolean isLit(Command command)
    {
        final int plain = count();
        for (int x = 0; x < WIDTH; x += 10)
        {
            for (int y = 0; y < HEIGHT; y += 10)
            {
                if (hud.find(x, y) == command)
                {
                    hud.light(x, y, Hover.DURATION);
                    hud.light(x, y, Hover.DURATION);
                    final int lit = count();
                    hud.unlight();
                    return lit > plain;
                }
            }
        }
        return false;
    }

    /**
     * Test that a blasting line has a button to drop its charges, used only when the line waits for the player.
     */
    @Test
    void testFire()
    {
        final PisteMap blasted = TestArea.create(Start.DEVELOPED);
        final MapView shown = TestArea.open(blasted, WIDTH, HEIGHT);
        TestBlast.add(blasted.getEditor(), TestArea.TERRAIN);
        final Season days = TestArea.createSeason(blasted, true);
        final Planning other = new Planning(blasted.getEditor(), shown);
        TestBlast.select(other, shown);
        days.toggle(Automation.BLASTING);
        hud.show(other, days, null, null);
        assertFalse(findAll().contains(Command.BLAST_FIRE), "Not before the winter");
        while (!days.getBlasts().isReady(0))
        {
            days.setSpeed(Pace.FLYING);
            days.update(0.1, false);
        }
        hud.show(other, days, null, null);
        assertTrue(isLit(Command.BLAST_FIRE));
        days.getBlasts().fire(0);
        hud.show(other, days, null, null);
        assertTrue(findAll().contains(Command.BLAST_FIRE));
        assertFalse(isLit(Command.BLAST_FIRE), "Once a day");
        hud.close();
    }

    /**
     * Test that each part is hidden and comes back with the same button, which stays there, in each language and from a
     * phone to a large display.
     * 
     * @param frameWidth The width of the frame.
     * @param frameHeight The height of the frame.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "800, 480", "1280, 720", "1920, 1080"
    })
    void testFolds(int frameWidth, int frameHeight)
    {
        for (final String language : Strings.LANGUAGES)
        {
            final Hud shown = create(language);
            final Folds folds = new Folds();
            shown.setFolds(folds);
            shown.setPlace(frameWidth, frameHeight, 10, frameHeight / 10.0);
            shown.setDayPlace(10, false, frameHeight * 0.88, frameHeight);
            shown.show(planning, season, null, null);
            final Set<Command> all = findAll(shown, frameWidth, frameHeight);
            final int covered = count(shown, frameWidth, frameHeight);
            assertTrue(all.containsAll(FOLDS), language);
            for (final Command part : FOLDS)
            {
                folds.toggle(part);
                shown.show(planning, season, null, null);
                assertTrue(count(shown, frameWidth, frameHeight) < covered, part + " in " + language);
                final Set<Command> left = EnumSet.copyOf(all);
                if (part == Command.FOLD_MENU)
                {
                    left.removeAll(Command.TOOLS);
                }
                assertEquals(left, findAll(shown, frameWidth, frameHeight), part + " in " + language);
                folds.toggle(part);
            }
            shown.show(planning, season, null, null);
            assertEquals(covered, count(shown, frameWidth, frameHeight));
            shown.close();
        }
        hud.close();
    }

    /**
     * Test that the panel comes back for a warning and for a page, and that the choices of a tool stay there.
     */
    @Test
    void testFoldedPanel()
    {
        final Folds folds = new Folds();
        folds.toggle(Command.FOLD_PANEL);
        hud.setFolds(folds);
        hud.show(planning, season, null, null);
        assertEquals(Command.FOLD_PANEL, hud.find(PANEL + 2, PANEL + 2));
        assertFalse(hud.contains(PANEL + 60, PANEL + 2));
        hud.show(planning, season, null, "save.off");
        assertTrue(hud.contains(PANEL + 60, PANEL + 2));
        assertNull(hud.find(PANEL + 2, PANEL + 2));
        hud.askCard(Command.STAFF);
        hud.show(planning, season, null, null);
        assertTrue(hud.contains(PANEL + 60, PANEL + 2));
        hud.closePopup();
        planning.choose(Tool.LIFT);
        hud.show(planning, season, null, null);
        assertEquals(Command.FOLD_PANEL, hud.find(PANEL + 2, PANEL + 2));
        assertTrue(findAll().containsAll(Command.TYPES));
        hud.close();
    }

    /**
     * Test that the guide shows the button that brings the tools back once they are hidden.
     */
    @Test
    void testFoldedGuide()
    {
        final Folds folds = new Folds();
        folds.toggle(Command.FOLD_MENU);
        folds.toggle(Command.FOLD_REPORT);
        hud.setFolds(folds);
        hud.show(planning, season, null, null);
        for (final Advice advice : List.of(Advice.LIFT, Advice.SNOW))
        {
            hud.getNote().show(advice, season);
            hud.getNote().place(hud, new GuideMarks());
            assertTrue(hud.getNote().isShown());
            assertTrue(findAll().containsAll(FOLDS), advice.name());
        }
        hud.close();
    }

    /**
     * Test what is a page over the map, and that the space between its buttons belongs to it.
     */
    @Test
    void testPopup()
    {
        hud.show(planning, season, null, null);
        assertFalse(hud.hasPopup());
        for (final Command command : List.of(Command.BUDGET, Command.STAFF, Command.ACCESS, Command.STAMPS, Command.SCHOOL))
        {
            hud.askCard(command);
            hud.show(planning, season, null, null);
            assertTrue(hud.hasPopup(), command.name());
            assertFalse(hud.isOnPopup(WIDTH / 2.0, HEIGHT - 2.0), command.name());
            hud.closePopup();
            assertFalse(hud.hasPopup(), command.name());
        }
        hud.askRules(true);
        hud.show(planning, season, null, null);
        final int line = findLine(Command.OPENING);
        for (int x = PANEL; hud.find(x, line) != Command.OVERHAUL; x++)
        {
            assertTrue(hud.isOnPopup(x, line), "column " + x);
        }
        hud.closePopup();
        hud.askSound(true);
        hud.show(planning, season, null, null);
        assertTrue(hud.hasPopup());
        assertTrue(hud.isOnPopup(PANEL + 60, PANEL + 2));
        hud.closePopup();
        assertFalse(hud.isAsked(Page.SOUND));
        hud.close();
    }
}
