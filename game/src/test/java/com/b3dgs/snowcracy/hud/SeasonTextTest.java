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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Notice;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.visitors.DayCrowding;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * Test {@link SeasonText} over a year, in each language.
 */
final class SeasonTextTest
{

    /** The area. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its resort. */
    private final Resort resort = map.getEditor().getResort();
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);

    /**
     * Create the test.
     */
    SeasonTextTest()
    {
        super();
    }

    /**
     * Check that texts are complete.
     * 
     * @param lines The lines.
     */
    private static void check(List<String> lines)
    {
        for (final String line : lines)
        {
            assertFalse(line.isBlank());
            assertFalse(line.contains("{"), line);
        }
    }

    /**
     * Check that a figure with a name is complete.
     * 
     * @param figure The figure.
     */
    private static void check(SeasonText.Figure figure)
    {
        check(List.of(figure.label(), figure.value()));
        assertFalse(figure.detail().contains("{"), figure.detail());
    }

    /**
     * Let the time run until it stops by itself, and check the texts on the way.
     * 
     * @param text The text.
     */
    private void run(SeasonText text)
    {
        season.setSpeed(2);
        while (!season.isPaused())
        {
            TestArea.pass(season);
            final List<String> lines = text.getLines(season);
            assertEquals(2, lines.size());
            check(lines);
            text.getFigures(season, resort).forEach(SeasonTextTest::check);
            check(text.getVisitors(season));
            check(text.getForecast(season, 1));
            check(text.getStatus(season, new Selection(true, 0)));
            check(text.getStatus(season, new Selection(false, 0)));
        }
    }

    /**
     * Test the texts of the snow cannons over a year, in each language.
     */
    @Test
    void testCannons()
    {
        final Path path = resort.runs().get(0).path();
        map.getEditor().add(map.getEditor().draftCannons(path, 0, path.size() - 1, CannonType.FAN_GUN, CannonMode.AUTOMATIC));
        season.refresh();
        final Selection cannons = new Selection(Selection.Kind.CANNONS, 0);
        assertTrue(SeasonText.isRemovable(season, cannons));
        final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
        final SeasonText text = new SeasonText(strings);
        assertTrue(text.getStatus(season, cannons).get(0).startsWith("Planned. Days of works: "));
        season.setSpeed(2);
        while (text.getStatus(season, cannons).get(0).startsWith("Planned"))
        {
            TestArea.pass(season);
        }
        assertTrue(text.getStatus(season, cannons).get(0).startsWith("Under construction: "));

        run(text);
        assertFalse(SeasonText.isRemovable(season, cannons));
        assertTrue(text.getStatus(season, cannons).contains(strings.get("status.kept")));
        season.setSpeed(2);
        while (!season.isPaused())
        {
            TestArea.pass(season);
            check(text.getStatus(season, cannons));
        }
        assertTrue(season.getReport().getWater() > 0);
        assertTrue(season.getReport().getEnergy() > 0);
        assertTrue(text.getStatus(season, cannons).get(0).contains("1 November"));
        for (final String language : Strings.LANGUAGES)
        {
            final SeasonText other = new SeasonText(Strings.load(Game.createResources(), language));
            assertEquals(11, other.getNotice(season, resort).size());
            check(other.getNotice(season, resort));
            check(other.getStatus(season, cannons));
        }
    }

    /**
     * Test the texts of a year.
     */
    @Test
    void testYear()
    {
        final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
        final SeasonText text = new SeasonText(strings);
        assertEquals(1, text.getNotice(season, resort).size());
        assertTrue(text.getLines(season).get(0).contains("15 November"));

        run(text);
        assertEquals(Notice.WINTER_STARTS, season.getNotice());
        assertEquals(strings.get("notice.winter_starts"), text.getNotice(season, resort).get(0));
        assertEquals(2, text.getNotice(season, resort).size(), "The staff is told too");
        assertFalse(SeasonText.isRemovable(season, new Selection(false, 0)));
        assertFalse(SeasonText.isRemovable(season, null));
        assertTrue(text.getStatus(season, new Selection(true, 0)).contains(strings.get("status.kept")));

        run(text);
        final List<String> report = text.getNotice(season, resort);
        assertEquals(10, report.size());
        assertTrue(report.get(1).contains("146"), report.get(1));
        assertTrue(SeasonText.isRemovable(season, new Selection(false, 0)));
        assertTrue(text.getStatus(season, new Selection(true, 0)).get(0).contains("1 December"));
        for (final String language : Strings.LANGUAGES)
        {
            check(new SeasonText(Strings.load(Game.createResources(), language)).getNotice(season, resort));
        }
    }

    /**
     * Test that the lifts are told closed in the night, in each language.
     */
    @Test
    void testNight()
    {
        season.setSpeed(2);
        while (season.getOperation().countRuns() == 0)
        {
            season.setSpeed(2);
            TestArea.pass(season);
        }
        season.setSpeed(Pace.FAST);
        final Selection run = new Selection(false, findOpen());
        final StringTable strings = Strings.load(Game.createResources(), Strings.REFERENCE);
        final SeasonText text = new SeasonText(strings);
        while (season.isNight())
        {
            TestArea.pass(season);
        }
        assertTrue(text.getStatus(season, run).contains(strings.get("status.open")));
        while (!season.isNight())
        {
            TestArea.pass(season);
        }
        assertTrue(text.getLines(season).contains("Closed for the night, opens at 9:00"));
        assertEquals("Closed for the night, opens at 9:00", text.getStatus(season, run).get(0));
        for (final String language : Strings.LANGUAGES)
        {
            check(new SeasonText(Strings.load(Game.createResources(), language)).getLines(season));
        }
    }

    /**
     * Test that the snow of an open run is told for the whole day in the morning, and only what is left of it later.
     */
    @Test
    void testSnow()
    {
        while (season.getOperation().countRuns() == 0)
        {
            season.setSpeed(2);
            TestArea.pass(season);
        }
        final Selection run = new Selection(false, findOpen());
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(Game.createResources(), language);
            final SeasonText text = new SeasonText(strings);
            final String snow = text.getStatus(season, run).get(2);
            check(List.of(snow));
            final String first = strings.get(season.getOperation()
                                                   .getQuality(run.index(), season.getSnowDay(), SnowDay.FIRST)
                                                   .getShortKey());
            assertTrue(snow.contains(first), snow);
        }

        final StringTable english = Strings.load(Game.createResources(), Strings.REFERENCE);
        final SeasonText text = new SeasonText(english);
        final DayCrowding crowding = season.getVisitors().getTraffic().getCrowding();
        assertTrue(text.getStatus(season, run)
                       .get(3)
                       .endsWith("skiers per hectare, " + english.get(crowding.getRun(run.index()).getKey())));
        int lift = 0;
        while (season.getOperation().getLift(lift) != Status.OPEN)
        {
            lift++;
        }
        assertTrue(text.getStatus(season, new Selection(true, lift))
                       .contains("Seats taken: " + Math.round(crowding.getUse(lift) * 100) + " %, "
                                 + english.get(crowding.getLift(lift).getKey())));
        season.setSpeed(Pace.FAST);
        while (DayHours.getHour(season.getTime()) < season.getSnowDay().getClosing() - 1)
        {
            TestArea.pass(season);
        }
        final String last = text.getStatus(season, run).get(2);
        assertFalse(last.contains(":00"), last);
    }

    /**
     * Test that the snow of no run goes back and forth while the lifts run, over a winter: it is loosened, then it
     * softens, and may freeze again once.
     */
    @Test
    void testSteadySnow()
    {
        season.setSpeed(2);
        while (!season.isWinter())
        {
            season.setSpeed(2);
            TestArea.pass(season);
        }
        season.setSpeed(2);
        while (!season.isPaused())
        {
            TestArea.pass(season);
            for (int run = 0; run < resort.runs().size(); run++)
            {
                final List<SnowQuality> told = new ArrayList<>();
                for (int hour = SnowDay.FIRST; hour < season.getSnowDay().getClosing(); hour++)
                {
                    final SnowQuality quality = season.getOperation().getQuality(run, season.getSnowDay(), hour);
                    if (told.isEmpty() || told.get(told.size() - 1) != quality)
                    {
                        told.add(quality);
                    }
                }
                assertTrue(Collections.frequency(told, SnowQuality.PACKED) < 2, told::toString);
                assertTrue(Collections.frequency(told, SnowQuality.WET) < 2, told::toString);
            }
        }
    }

    /**
     * Find a run that is open.
     * 
     * @return Its index.
     */
    private int findOpen()
    {
        int index = 0;
        while (season.getOperation().getRun(index) != Status.OPEN)
        {
            index++;
        }
        return index;
    }

}
