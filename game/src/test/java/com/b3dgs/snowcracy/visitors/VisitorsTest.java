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
package com.b3dgs.snowcracy.visitors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.school.Age;
import com.b3dgs.snowcracy.school.BadgeBook;
import com.b3dgs.snowcracy.school.Course;
import com.b3dgs.snowcracy.school.Ground;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.school.SchoolDay;
import com.b3dgs.snowcracy.school.SchoolRules;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.TestPark;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.Amenities;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link Visitors}, {@link Traffic} and {@link DayJudge}.
 */
final class VisitorsTest
{
    /** A town where nothing is missing. */
    private static final TownDay FULL = new TownDay(Amenities.ENDLESS, new Summary(List.of()), false);
    /** The rules of the game. */
    private static final SeasonRules RULES = SeasonRules.load(Game.createResources());
    /** A cold day without wind. */
    private static final Weather FINE = new Weather(Sky.CLEAR, 0, 6, 0, 0.35, 10);
    /** The same day with a storm. */
    private static final Weather STORM = new Weather(Sky.STORM, 0, 6, 0, 0.35, 10);
    /** The tolerance on shares. */
    private static final double NEAR = 1.0E-6;

    /** The ground. */
    private final Terrain terrain = TestArea.TERRAIN;
    /** Changes the resort. */
    private final ResortEditor editor = TestArea.create(Start.DEVELOPED).getEditor();
    /** What is built. */
    private final Works works = new Works(SeasonRules.load(Game.createResources()).works());
    /** What is open. */
    private final Operation operation = new Operation(terrain,
                                                      RULES.operation(),
                                                      works,
                                                      RULES.snowmaking().create(terrain),
                                                      new Maintenance(RULES.maintenance(), 1, 146));
    /** The snow. */
    private final Snowpack snowpack = new Snowpack(terrain.getBase(), terrain.getSettings().maxHeight());
    /** The visitors. */
    private final Visitors visitors = RULES.visitors().create(terrain);

    /**
     * Create the test: all is open, with much snow.
     */
    VisitorsTest()
    {
        super();
        for (int i = 0; i < 5; i++)
        {
            snowpack.update(new Weather(Sky.WET, 0, 6, 40, 0.35, 10));
        }
        works.build(editor.getResort());
        open(true);
    }

    /**
     * Get the snow of a day of January.
     * 
     * @param weather The weather.
     * @return The snow, hour by hour.
     */
    private SnowDay getSnow(Weather weather)
    {
        return new SnowDay(snowpack, weather, new GameDate(15), 17);
    }

    /**
     * Get the next Saturday or another day of the same week.
     * 
     * @param weekday The day of the week.
     * @return The date.
     */
    private static GameDate getDay(int weekday)
    {
        GameDate date = new GameDate(400);
        while (date.getWeekday() != weekday)
        {
            date = date.plus(1);
        }
        return date;
    }

    /**
     * Open what can be.
     * 
     * @param winter Whether it is winter.
     */
    private void open(boolean winter)
    {
        operation.update(editor.getResort(), winter, FINE, snowpack);
    }

    /**
     * Count the people who come in an empty resort.
     * 
     * @param weekday The day of the week.
     * @param holidays Whether it is in the holidays.
     * @param weather The weather.
     * @return The visitors.
     */
    private Summary come(int weekday, boolean holidays, Weather weather)
    {
        final Visitors crowd = RULES.visitors().create(terrain);
        crowd.come(editor.getResort(), operation, getDay(weekday), holidays, weather, 1);
        crowd.open(editor.getResort(), operation);
        crowd.ski(getSnow(weather), Offer.USUAL);
        crowd.judge();
        return crowd.getSummary();
    }

    /**
     * Send skiers on the resort.
     * 
     * @param people The people of each level.
     * @return The traffic.
     */
    private Traffic send(int people)
    {
        return new Traffic(new Trails(editor.getResort(), operation), new int[]
        {
            people, people, people, people
        }, 0);
    }

    /**
     * Test that cabins with a mid station bring skiers down from each station to those under it.
     */
    @Test
    void testCabins()
    {
        final ResortEditor empty = TestArea.create(Start.EMPTY).getEditor();
        final List<GroundPoint> line = editor.getResort().getLine(editor.getResort().lifts().get(0));
        final GroundPoint town = line.get(0);
        final GroundPoint top = line.get(line.size() - 1);
        final GroundPoint middle = new GroundPoint((town.x() + top.x()) / 2, (town.y() + top.y()) / 2);
        empty.add(empty.draftLift(List.of(town, middle, top), LiftType.GONDOLA));
        empty.add(empty.draftRun(List.of(top, town), null));
        works.build(empty.getResort());
        operation.update(empty.getResort(), true, FINE, snowpack);

        final Lift lift = empty.getResort().lifts().get(0);
        final List<Leg> down = new ArrayList<>();
        for (final Leg leg : new Trails(empty.getResort(), operation).getLegs())
        {
            if (leg.isRideDown())
            {
                down.add(leg);
                assertFalse(Traffic.isQueued(leg));
            }
        }
        assertEquals(3, down.size());
        for (final Leg leg : down)
        {
            assertEquals(leg.kind() == Leg.Kind.DOWN_LOWER ? lift.mid() : lift.to(), leg.from());
            assertEquals(leg.kind() == Leg.Kind.DOWN_UPPER ? lift.mid() : lift.from(), leg.to());
        }
        final double whole = down.get(0).length() + down.get(1).length() + down.get(2).length();
        assertEquals(2 * lift.length(), whole, 1);
    }

    /**
     * Test that nobody comes when nothing is open.
     */
    @Test
    void testClosed()
    {
        open(false);
        assertEquals(0, come(GameDate.SATURDAY, true, FINE).getPeople());
        final Traffic traffic = send(100);
        assertTrue(traffic.getTrails().getLegs().isEmpty());
        assertEquals(-1, traffic.getSlowest());
    }

    /**
     * Test that people come according to the day, the holidays and the weather.
     */
    @Test
    void testDemand()
    {
        final Summary quiet = come(1, false, FINE);
        final Summary sunday = come(GameDate.SUNDAY, false, FINE);
        final Summary holidays = come(1, true, FINE);
        assertTrue(quiet.getPeople() > 0);
        assertTrue(sunday.getDayVisitors() > 2 * quiet.getDayVisitors());
        assertTrue(holidays.getPeople() > quiet.getPeople());
        assertTrue(come(GameDate.SUNDAY, false, STORM).getDayVisitors() < sunday.getDayVisitors() / 2);

        final Summary saturday = come(GameDate.SATURDAY, true, FINE);
        assertTrue(saturday.getPeople() - saturday.getDayVisitors() > 1000, "They come for a week on a Saturday");
        assertEquals(saturday.getPeople(),
                     saturday.getPeople(SkiLevel.BEGINNER) + saturday.getPeople(SkiLevel.INTERMEDIATE)
                                           + saturday.getPeople(SkiLevel.ADVANCED)
                                           + saturday.getPeople(SkiLevel.EXPERT));
        assertTrue(saturday.getRenting() > 0 && saturday.getRenting() < 1);
        assertTrue(saturday.getSize() > 1);
        assertTrue(saturday.getBudget() > 0);
    }

    /**
     * Test that a lift never carries more than it can, and that more skiers wait longer.
     */
    @Test
    void testQueues()
    {
        final Traffic few = send(20);
        final Traffic many = send(3000);
        final Resort resort = editor.getResort();
        double total = 0;
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            assertTrue(many.getLoad(i) <= resort.lifts().get(i).type().getFigures().capacity());
            total += many.getLoad(i);
        }
        assertTrue(total > 0);
        assertTrue(few.getWait(few.getSlowest()) < Traffic.MINUTE);
        assertTrue(many.getWait(many.getSlowest()) > 5 * Traffic.MINUTE);
        assertTrue(many.getFlow(0) >= 0);
    }

    /**
     * Test that the levels of a crowd fill up, and that only too many people raise the accidents.
     */
    @Test
    void testCrowdingLevels()
    {
        assertEquals(Crowding.NONE, Crowding.of(0));
        assertEquals(Crowding.QUIET, Crowding.of(0.01));
        assertEquals(Crowding.MODERATE, Crowding.of(0.5));
        assertEquals(Crowding.BUSY, Crowding.of(1));
        assertEquals(Crowding.CROWDED, Crowding.of(1.01));

        final CrowdingRules rules = RULES.visitors().crowding();
        assertEquals(1, rules.getDanger(0), NEAR);
        assertEquals(1, rules.getDanger(1), NEAR);
        assertEquals(1 + rules.risk(), rules.getDanger(2), NEAR);
        assertEquals(rules.most(), rules.getDanger(1000), NEAR);
        assertTrue(rules.comfort().get(Grade.GREEN) > rules.comfort().get(Grade.BLACK));
    }

    /**
     * Test that more skiers fill the runs and the lifts, and that a crowd is more dangerous.
     */
    @Test
    void testCrowding()
    {
        final Resort resort = editor.getResort();
        final Traffic traffic = send(3000);
        final DayCrowding few = new DayCrowding(RULES.visitors(), send(20), ParkDay.NONE);
        final DayCrowding many = new DayCrowding(RULES.visitors(), traffic, ParkDay.NONE);
        int skied = 0;
        boolean crowded = false;
        for (int i = 0; i < resort.runs().size(); i++)
        {
            assertEquals(1, few.getRunDanger(i), NEAR);
            assertEquals(traffic.getFlow(i) > 0, many.getRun(i) != Crowding.NONE);
            assertEquals(many.getRun(i) == Crowding.CROWDED, many.getRunDanger(i) > 1);
            assertEquals(many.getRun(i) == Crowding.CROWDED, many.getDensity(i) > many.getComfort(i));
            skied += many.getDensity(i) > few.getDensity(i) ? 1 : 0;
            crowded |= many.getRun(i) == Crowding.CROWDED;
        }
        assertTrue(skied > 0);
        assertTrue(crowded);
        final int slowest = traffic.getSlowest();
        assertEquals(Crowding.CROWDED, many.getLift(slowest));
        assertNotEquals(Crowding.CROWDED, few.getLift(slowest));
        assertTrue(many.getUse(slowest) > few.getUse(slowest));
        double danger = 1;
        for (final SkiLevel level : SkiLevel.values())
        {
            assertEquals(1, few.getDanger(level), NEAR);
            danger = Math.max(danger, many.getDanger(level));
        }
        assertTrue(danger > 1);
        assertFalse(many.isParkOpen());
        assertEquals(Crowding.NONE, many.getPark());
        assertEquals(1, many.getParkDanger(), NEAR);
    }

    /**
     * Test that a skier always goes on, on what fits the level.
     */
    @Test
    void testChoices()
    {
        final Traffic traffic = send(100);
        final Trails trails = traffic.getTrails();
        for (final SkiLevel level : SkiLevel.values())
        {
            for (int node = 0; node < trails.countNodes(); node++)
            {
                double chances = 0;
                for (final Integer exit : trails.getExits(node))
                {
                    chances += traffic.getChance(level, exit.intValue());
                }
                assertEquals(trails.getExits(node).isEmpty() ? 0 : 1, chances, NEAR);
            }
        }
        double beginners = 0;
        double experts = 0;
        for (int i = 0; i < trails.getLegs().size(); i++)
        {
            if (trails.getLegs().get(i).real() == Grade.BLACK)
            {
                beginners += traffic.getShare(SkiLevel.BEGINNER, i);
                experts += traffic.getShare(SkiLevel.EXPERT, i);
            }
        }
        assertTrue(beginners < experts);
    }

    /**
     * Get the opinion of a beginner on a day.
     * 
     * @return The party.
     */
    private Party judge()
    {
        final Party party = new Party(1, PartyKind.FAMILY, 0, SkiLevel.BEGINNER, 4, new Gear(true, 0), 100, 1);
        new DayJudge(RULES.visitors().opinion(), send(100), terrain, getSnow(FINE), Offer.USUAL, FULL).judge(party);
        return party;
    }

    /**
     * Test that runs shown easier than they are cost satisfaction and safety.
     */
    @Test
    void testWrongLevel()
    {
        final double before = judge().getSatisfaction();
        final Opinion opinion = RULES.visitors().opinion();
        final DayJudge usual = new DayJudge(opinion, send(100), terrain, getSnow(FINE), Offer.USUAL, FULL);
        final double safe = usual.getDanger(SkiLevel.BEGINNER);
        for (int i = 0; i < editor.getResort().runs().size(); i++)
        {
            editor.setGrade(i, Grade.GREEN);
        }
        works.build(editor.getResort());
        open(true);

        assertTrue(judge().getSatisfaction() < before);
        final DayJudge judge = new DayJudge(opinion, send(100), terrain, getSnow(FINE), Offer.USUAL, FULL);
        assertTrue(judge.getDanger(SkiLevel.BEGINNER) > safe);
    }

    /**
     * Test that some of the visitors are on a snowboard, more among friends than in families.
     */
    @Test
    void testBoarders()
    {
        final Summary saturday = come(GameDate.SATURDAY, true, FINE);
        assertTrue(saturday.getBoarding() > 0.1 && saturday.getBoarding() < 0.35);

        visitors.come(editor.getResort(), operation, getDay(GameDate.SATURDAY), true, FINE, 1);
        final double[] people = new double[PartyKind.values().length];
        final double[] boarders = new double[people.length];
        for (final Party party : visitors.getParties())
        {
            people[party.getKind().ordinal()] += party.getSize();
            boarders[party.getKind().ordinal()] += party.getBoarders();
            int seen = 0;
            for (int i = 0; i < party.getSize(); i++)
            {
                seen += party.isBoarder(i) ? 1 : 0;
            }
            assertEquals(party.getBoarders(), seen);
        }
        final int friends = PartyKind.FRIENDS.ordinal();
        final int family = PartyKind.FAMILY.ordinal();
        assertTrue(boarders[friends] / people[friends] > boarders[family] / people[family]);
    }

    /**
     * Test that lifts that pull people on the snow spoil the day on a snowboard, not on skis.
     */
    @Test
    void testDragLifts()
    {
        final Opinion opinion = RULES.visitors().opinion();
        final Boarding usual = new Boarding(opinion.gear(), send(100), terrain, getSnow(FINE));
        final ResortEditor small = TestArea.create(Start.EMPTY).getEditor();
        final GroundPoint town = small.getResort().stations().get(0).getPoint();
        final GroundPoint top = new GroundPoint(town.x(), town.y() + 900);
        small.add(small.draftLift(List.of(town, top), LiftType.T_BAR));
        small.add(small.draftRun(List.of(top, town), null));
        works.build(small.getResort());
        operation.update(small.getResort(), true, FINE, snowpack);
        final Traffic traffic = new Traffic(new Trails(small.getResort(), operation), new int[]
        {
            10, 10, 10, 10
        }, 0);
        final Boarding boarding = new Boarding(opinion.gear(), traffic, terrain, getSnow(FINE));
        assertEquals(opinion.gear().drag(), boarding.getLifts(SkiLevel.INTERMEDIATE), NEAR);

        assertTrue(boarding.getLifts(SkiLevel.INTERMEDIATE) < usual.getLifts(SkiLevel.INTERMEDIATE));

        final DayJudge judge = new DayJudge(opinion, traffic, terrain, getSnow(FINE), Offer.USUAL, FULL);
        final Party skier = new Party(1, PartyKind.ALONE, 0, SkiLevel.INTERMEDIATE, 1, new Gear(false, 0), 100, 1);
        final Party boarder = new Party(2, PartyKind.ALONE, 0, SkiLevel.INTERMEDIATE, 1, new Gear(false, 1), 100, 1);
        judge.judge(skier);
        judge.judge(boarder);
        assertTrue(boarder.getSatisfaction() < 0.7 * skier.getSatisfaction());
        assertEquals(Reason.DRAG, boarder.getReason());
        assertNotEquals(Reason.DRAG, skier.getReason());
    }

    /**
     * Test that a moving carpet does not tire those on a snowboard, unlike the lifts that pull them.
     */
    @Test
    void testCarpet()
    {
        final ResortEditor small = TestArea.create(Start.EMPTY).getEditor();
        final LiftDraft carpet = TestArea.findCarpet(small);
        small.add(carpet);
        small.add(small.draftRun(List.of(carpet.to().getPoint(), carpet.from().getPoint()), null));
        works.build(small.getResort());
        operation.update(small.getResort(), true, FINE, snowpack);
        assertEquals(1, operation.countLifts());
        final Traffic traffic = new Traffic(new Trails(small.getResort(), operation), new int[]
        {
            40, 0, 0, 0
        }, 0);
        final Boarding boarding = new Boarding(RULES.visitors().opinion().gear(), traffic, terrain, getSnow(FINE));
        assertEquals(1, boarding.getLifts(SkiLevel.BEGINNER), NEAR);
    }

    /**
     * Test that a village has not enough equipment for a crowd, that those who stay are served first, and that the
     * others complain.
     */
    @Test
    void testRental()
    {
        final Amenities village = new TownEditor(1, TownRules.load(Game.createResources()), 0).getAmenities();
        final Resort resort = editor.getResort();
        visitors.setAmenities(village);
        visitors.come(resort, operation, getDay(GameDate.SATURDAY), true, FINE, 1);
        visitors.open(resort, operation);
        visitors.ski(getSnow(FINE), Offer.USUAL);
        visitors.judge();
        int served = 0;
        int missing = 0;
        for (final Party party : visitors.getParties())
        {
            assertTrue(party.isRenting() || party.isEquipped());
            served += party.isRenting() && party.isEquipped() ? party.getSize() : 0;
            missing += party.isEquipped() ? 0 : party.getSize();
        }
        final int stock = village.getCapacity(Service.RENTAL);
        assertTrue(served <= stock && served > 0.9 * stock);
        assertTrue(missing > 0);
        assertTrue(visitors.getTown().getNeed(Service.RENTAL) > stock);
        assertTrue(visitors.getParties().stream().anyMatch(party -> party.getReason() == Reason.RENTAL));

        visitors.setAmenities(Amenities.ENDLESS);
        visitors.ski(getSnow(FINE), Offer.USUAL);
        assertTrue(visitors.getParties().stream().allMatch(Party::isEquipped));
    }

    /**
     * Test that the lessons start on the second day, for those who stay only, that the school has a place for a part of
     * them, that the others complain, and that badges make the pupils proud.
     */
    @Test
    void testSchool()
    {
        final Amenities village = new TownEditor(1, TownRules.load(Game.createResources()), 0).getAmenities();
        final Resort resort = editor.getResort();
        for (int i = 0; i < 3; i++)
        {
            visitors.come(resort, operation, getDay(GameDate.SATURDAY), true, FINE, 1);
        }
        visitors.setAmenities(village);
        spend();
        assertEquals(0, visitors.getSchool().getTaught());
        assertTrue(visitors.getParties()
                           .stream()
                           .allMatch(party -> party.getDays() > 1 || party.getLessons().getPupils() == 0));

        visitors.end(getDay(GameDate.SATURDAY));
        spend();
        final SchoolDay day = visitors.getSchool();
        final int places = village.getCapacity(Service.SCHOOL);
        assertTrue(day.getTaught() <= places && day.getTaught() > 0.9 * places, () -> "Pupils: " + day.getTaught());
        assertTrue(day.getMissing() > 0);
        assertTrue(visitors.getParties().stream().anyMatch(party -> party.getReason() == Reason.SCHOOL));
        assertEquals(0, visitors.getBadges().count());

        visitors.setAmenities(Amenities.ENDLESS);
        spend();
        assertEquals(0, visitors.getSchool().getMissing());
        for (int i = 1; i < 6; i++)
        {
            visitors.end(getDay(GameDate.SATURDAY).plus(i));
            spend();
        }
        final BadgeBook badges = visitors.getBadges();
        assertTrue(badges.get(Course.FIRST_SLIDES, Age.CHILD, false) > 0);
        assertTrue(badges.get(Course.FIRST_SLIDES, Age.CHILD, true) > 0);
        assertTrue(badges.get(Course.FIRST_TURNS, Age.ADULT, false) > 0);
        assertEquals(badges.count(), badges.getTotal());

        open(false);
        spend();
        assertEquals(0, visitors.getSchool().getTaught());
        assertEquals(0, visitors.getSchool().getMissing(), "Nobody waits for a place when nothing is open");
    }

    /**
     * Let the visitors ski a day.
     */
    private void spend()
    {
        visitors.open(editor.getResort(), operation);
        visitors.ski(getSnow(FINE), Offer.USUAL);
        visitors.judge();
    }

    /**
     * Test that those who all earn a badge are proud of it and ski better, and that the parents of pupils do not.
     */
    @Test
    void testBadge()
    {
        final SchoolRules rules = RULES.visitors().school();
        final Ground ground = new Ground(EnumSet.allOf(Grade.class), false);
        final Party alone = new Party(1, PartyKind.ALONE, 0, SkiLevel.BEGINNER, 1, new Gear(false, 1), 100, 7);
        final Party family = new Party(2, PartyKind.FAMILY, 0, SkiLevel.BEGINNER, 4, new Gear(false, 0), 100, 7);
        alone.setLessons(new Lessons(0, 1, Course.FIRST_TURNS));
        family.setLessons(new Lessons(2, 0, Course.FIRST_TURNS));
        final BadgeBook book = new BadgeBook();
        for (final Party party : List.of(alone, family))
        {
            party.getLessons().setTaught(true);
            party.setToday(0.5, null);
            for (int i = 0; i < rules.getDays(Course.FIRST_TURNS); i++)
            {
                assertEquals(0.5, party.getSatisfaction(), NEAR);
                party.learn(rules, ground, 0.5, book);
            }
        }
        assertEquals(0.75, alone.getSatisfaction(), NEAR);
        assertEquals(0.625, family.getSatisfaction(), NEAR);
        assertEquals(SkiLevel.INTERMEDIATE, alone.getLevel());
        assertEquals(SkiLevel.BEGINNER, family.getLevel());
        assertEquals(1, book.get(Course.FIRST_TURNS, Age.ADULT, true));
        assertEquals(2, book.get(Course.FIRST_TURNS, Age.CHILD, false));
        assertEquals(3, book.count());
    }

    /**
     * Test that people who see all closed say so, and that the reputation falls with them.
     */
    @Test
    void testDisappointed()
    {
        final Resort resort = editor.getResort();
        visitors.come(resort, operation, getDay(GameDate.SATURDAY), true, FINE, 1);
        open(false);
        visitors.open(resort, operation);
        visitors.ski(getSnow(FINE), Offer.USUAL);
        visitors.judge();
        assertEquals(Reason.CLOSED, visitors.getSummary().getReason());
        final double reputation = visitors.getReputation();
        visitors.end(new GameDate(0));
        assertTrue(visitors.getReputation() < reputation);
    }

    /**
     * Test that the visitors of a day go home, that the others stay, then that all of them leave.
     */
    @Test
    void testStay()
    {
        final Resort resort = editor.getResort();
        visitors.start();
        visitors.come(resort, operation, getDay(GameDate.SATURDAY), true, FINE, 1);
        visitors.open(resort, operation);
        visitors.ski(getSnow(FINE), Offer.USUAL);
        visitors.judge();
        final Summary first = visitors.getSummary();
        assertTrue(first.getSatisfaction() > 0.5);
        final Party guest = visitors.getParties().get(0);
        assertEquals(1, guest.getDay());
        assertTrue(guest.getDays() > 1);

        visitors.end(new GameDate(0));
        assertEquals(first.getDayVisitors(), visitors.getAttendance().getPeople());
        assertEquals(first.getPeople(), visitors.getAttendance().getDays());
        assertEquals(2, guest.getDay());
        assertFalse(guest.isGone());
        assertFalse(visitors.getParties().isEmpty());

        visitors.leave();
        assertTrue(guest.isGone());
        assertTrue(visitors.getParties().isEmpty());
        assertEquals(first.getPeople(), visitors.getAttendance().getPeople());
        assertTrue(visitors.getAttendance().getSatisfaction() > 0.5);

        visitors.start();
        assertEquals(0, visitors.getAttendance().getPeople());
    }

    /**
     * Test that the same area always has the same visitors.
     */
    @Test
    void testSame()
    {
        final Summary first = come(GameDate.SATURDAY, true, FINE);
        final Summary second = come(GameDate.SATURDAY, true, FINE);
        assertEquals(first.getPeople(), second.getPeople());
        assertEquals(first.getBudget(), second.getBudget());
        assertEquals(first.getSatisfaction(), second.getSatisfaction());
    }

    /**
     * Test that a high price keeps people away and makes the others complain, and that a low one draws more people.
     */
    @Test
    void testPrice()
    {
        final Resort resort = editor.getResort();
        final int[] people = new int[3];
        final double[] prices =
        {
            0.5, 1, 2
        };
        final double[] opinions = new double[prices.length];
        for (int i = 0; i < prices.length; i++)
        {
            final Visitors crowd = RULES.visitors().create(terrain);
            crowd.come(resort, operation, getDay(GameDate.SUNDAY), false, FINE, prices[i]);
            people[i] = crowd.getSummary().getPeople();
            crowd.open(resort, operation);
            crowd.ski(getSnow(FINE), new Offer(prices[i], run -> false, 1, Arrival.USUAL));
            crowd.judge();
            people[i] = crowd.getSummary().getPeople();
            opinions[i] = crowd.getSummary().getSatisfaction();
            assertEquals(i == 2, crowd.getSummary().getReason() == Reason.PRICE);
        }
        assertTrue(people[0] > people[1]);
        assertTrue(people[1] > people[2]);
        assertTrue(opinions[1] > opinions[2]);
    }

    /**
     * Test that the snow of the whole day counts: a day that thaws pleases less than a cold one, under the same sky.
     */
    @Test
    void testThaw()
    {
        for (int i = 0; i < 6; i++)
        {
            snowpack.update(new Weather(Sky.CLOUDY, 0, 6, 0, 0.35, 10));
        }
        final Opinion opinion = RULES.visitors().opinion();
        final double[] satisfactions = new double[2];
        for (int i = 0; i < satisfactions.length; i++)
        {
            final Party party = new Party(1, PartyKind.ALONE, 0, SkiLevel.INTERMEDIATE, 1, new Gear(false, 0), 100, 1);
            final SnowDay day = getSnow(new Weather(Sky.CLEAR, 4 + 14 * i, 6, 0, 0.35, 10));
            new DayJudge(opinion, send(100), terrain, day, Offer.USUAL, FULL).judge(party);
            satisfactions[i] = party.getSatisfaction();
        }
        assertTrue(satisfactions[0] > satisfactions[1]);
    }

    /**
     * Test that runs in a bad state please less and hurt more.
     */
    @Test
    void testRough()
    {
        final Opinion opinion = RULES.visitors().opinion();
        final Offer rough = new Offer(1, run -> true, 1, Arrival.USUAL);
        final Party party = new Party(1, PartyKind.ALONE, 0, SkiLevel.INTERMEDIATE, 1, new Gear(false, 0), 100, 1);
        final DayJudge good = new DayJudge(opinion, send(100), terrain, getSnow(FINE), Offer.USUAL, FULL);
        good.judge(party);
        final double before = party.getSatisfaction();
        final DayJudge bad = new DayJudge(opinion, send(100), terrain, getSnow(FINE), rough, FULL);
        bad.judge(party);
        assertTrue(party.getSatisfaction() < before);
        assertTrue(bad.getDanger(SkiLevel.INTERMEDIATE) > good.getDanger(SkiLevel.INTERMEDIATE));
    }

    /**
     * Judge the same day with a snowpark.
     * 
     * @param park The snowpark of the day.
     * @return The visitors.
     */
    private Visitors ride(ParkDay park)
    {
        final Visitors guests = RULES.visitors().create(terrain);
        guests.setPark(ParkDay.NONE);
        guests.come(editor.getResort(), operation, getDay(GameDate.SATURDAY), true, FINE, 1);
        guests.setPark(park);
        guests.open(editor.getResort(), operation);
        guests.ski(getSnow(FINE), Offer.USUAL);
        guests.judge();
        return guests;
    }

    /**
     * Count the parties who regret the snowpark.
     * 
     * @param guests The visitors.
     * @return The parties for whom it is the worst of the day.
     */
    private static long countPark(Visitors guests)
    {
        return guests.getParties().stream().filter(party -> party.getReason() == Reason.PARK).count();
    }

    /**
     * Test that a snowpark pleases those who ride, more of them on a snowboard, and that one that is too small does not.
     */
    @Test
    void testPark()
    {
        final Visitors without = ride(ParkDay.NONE);
        final ParkDay large = new ParkDay(TestPark.create(editor.getResort()), true, 200, 0);
        final Visitors with = ride(large);
        assertTrue(large.getRiders() > 0);
        assertEquals(without.getParties().size(), with.getParties().size());
        final double[] riders = new double[2];
        final double[] people = new double[2];
        for (final Party party : with.getParties())
        {
            assertTrue(party.getRiders() <= party.getSize());
            final double boards = (double) party.getBoarders() / party.getSize();
            riders[0] += party.getRiders() * (1 - boards);
            riders[1] += party.getRiders() * boards;
            people[0] += party.getSize() * (1 - boards);
            people[1] += party.getSize() * boards;
        }
        assertTrue(riders[1] / people[1] > riders[0] / people[0]);

        final ParkEditor small = new ParkEditor(terrain, TestPark.RULES, editor::getResort);
        small.place(TestPark.find(small, editor.getResort(), 0));
        small.add(new Fixture(Feature.BOX, 5, 5));
        small.build();
        final ParkDay full = new ParkDay(small, true, 200, 0);
        final Visitors crowded = ride(full);
        assertTrue(full.getRoom() < 0.5, () -> full.getRiders() + " riders");
        assertTrue(with.getSummary().getSatisfaction() > crowded.getSummary().getSatisfaction());
        assertTrue(with.getSummary().getSatisfaction() >= without.getSummary().getSatisfaction());
        assertTrue(countPark(crowded) > countPark(with));
        assertTrue(crowded.getTraffic().getCrowding().isParkOpen());
        assertEquals(Crowding.CROWDED, crowded.getTraffic().getCrowding().getPark());
        assertTrue(crowded.getTraffic().getCrowding().getParkDanger() > with.getTraffic().getCrowding().getParkDanger());
        assertEquals(0, countPark(without));
    }

    /**
     * Test that the torches please those who sleep in the town only.
     */
    @Test
    void testEvening()
    {
        final Opinion opinion = RULES.visitors().opinion();
        final double[] satisfactions = new double[4];
        for (int i = 0; i < satisfactions.length; i++)
        {
            final int days = i < 2 ? 1 : 5;
            final Party party = new Party(1, PartyKind.ALONE, 0, SkiLevel.BEGINNER, 1, new Gear(false, 0), 100, days);
            final SnowDay thaw = getSnow(new Weather(Sky.CLEAR, 18, 6, 0, 0.35, 10));
            final DayJudge judge = new DayJudge(opinion, send(100), terrain, thaw, Offer.USUAL, FULL);
            judge.setEvening(i % 2 == 0 ? 0 : 0.25);
            judge.judge(party);
            satisfactions[i] = party.getSatisfaction();
        }
        assertEquals(satisfactions[0], satisfactions[1]);
        assertTrue(satisfactions[2] < satisfactions[3]);
    }

    /**
     * Test that the ski routes are for good skiers, who like them as they are, and that they are more dangerous.
     */
    @Test
    void testRoute()
    {
        final double before = new DayJudge(RULES.visitors().opinion(),
                                           send(100),
                                           terrain,
                                           getSnow(FINE),
                                           Offer.USUAL,
                                           FULL).getDanger(SkiLevel.EXPERT);
        for (int i = 0; i < editor.getResort().runs().size(); i++)
        {
            editor.setGrade(i, Grade.ROUTE);
        }
        works.build(editor.getResort());
        open(true);
        final Traffic traffic = send(100);
        assertTrue(traffic.getTrails().getKilometers(SkiLevel.EXPERT) > 1);
        assertTrue(traffic.getTrails().getKilometers(SkiLevel.BEGINNER) < 0.1);
        final DayJudge judge =
            new DayJudge(RULES.visitors().opinion(), traffic, terrain, getSnow(FINE), Offer.USUAL, FULL);
        assertTrue(judge.getDanger(SkiLevel.EXPERT) > before);
        assertTrue(judge.getDanger(SkiLevel.BEGINNER) > judge.getDanger(SkiLevel.EXPERT));
        assertEquals(0, SkiLevel.EXPERT.getExcess(Grade.ROUTE));
    }
}
