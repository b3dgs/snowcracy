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
package com.b3dgs.snowcracy.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Tests what happens to a resort.
 */
final class EventsTest
{
    /** The days of the winters. */
    private static final int WINTER = 140;

    /** The rules. */
    private final EventRules rules = SeasonRules.load(Game.createResources()).events();
    /** The resort. */
    private final Place place = new Place();
    /** What happens to it. */
    private final Events events = new Events(rules, 7, place);

    /**
     * Create the test.
     */
    EventsTest()
    {
        super();
    }

    /**
     * Let a winter pass without any answer.
     * 
     * @param passed The events.
     * @param visited The resort.
     * @param days The days left in the winter.
     * @return What happened, in order.
     */
    private static List<EventType> pass(Events passed, Place visited, int days)
    {
        final List<EventType> happened = new ArrayList<>();
        for (int day = days; day > 0; day--)
        {
            visited.left = day;
            if (passed.pass(day))
            {
                happened.add(passed.getType());
            }
        }
        return happened;
    }

    /**
     * Test that the events of a winter are not the same twice in a row, nor too many, and come back the same.
     */
    @Test
    void testWinter()
    {
        final List<EventType> happened = pass(events, place, WINTER);
        assertTrue(happened.size() >= 4 && happened.size() <= 14, happened::toString);
        for (int i = 1; i < happened.size(); i++)
        {
            final int first = Math.max(0, i - rules.memory());
            assertFalse(happened.subList(first, i).contains(happened.get(i)), happened::toString);
        }
        final Place same = new Place();
        assertEquals(happened, pass(new Events(rules, 7, same), same, WINTER));
        final Place next = new Place();
        assertNotEquals(happened, pass(new Events(rules, 8, next), next, WINTER));
    }

    /**
     * Test that nothing happens out of the winter, and that what happens ends with it.
     */
    @Test
    void testSummer()
    {
        events.happen(EventType.STRIKE, 5);
        place.left = 0;
        for (int day = 0; day < WINTER; day++)
        {
            assertFalse(events.pass(day));
            assertNull(events.getType());
        }
        assertEquals(Effect.NONE, events.getEffect());
        assertEquals(0, events.getPrice());
        assertEquals(0, events.getGain());
        assertFalse(events.isFresh());
    }

    /**
     * Test that only what is possible happens.
     */
    @Test
    void testPossible()
    {
        place.only = EventType.VIDEO;
        assertTrue(pass(events, place, WINTER).stream().allMatch(type -> type == EventType.VIDEO));
    }

    /**
     * Test a trouble that ends sooner when the player pays.
     */
    @Test
    void testTrouble()
    {
        events.happen(EventType.STRIKE, 6);
        assertEquals(Phase.RUNNING, events.getPhase());
        assertTrue(events.isAsking());
        assertTrue(events.isActive(EventType.STRIKE));
        assertFalse(events.isActive(EventType.FLU));
        final double mood = events.getEffect().mood();
        assertTrue(mood < 1);
        final long price = events.getPrice();
        assertTrue(price > 0);

        place.money = price - 1;
        assertFalse(events.isPayable());
        events.act();
        assertTrue(events.isAsking(), "Nothing is done without the money");
        assertEquals(6, events.getLeft());

        place.money = price;
        events.act();
        assertEquals(0, place.money);
        assertFalse(events.isAsking());
        assertTrue(events.isOther());
        assertFalse(events.isActive(EventType.STRIKE));
        assertTrue(events.getEffect().mood() > mood);
        assertEquals(1, events.getLeft());
        events.act();
        assertEquals(0, place.money, "It is paid once");
        events.pass(1);
        assertNull(events.getType());
    }

    /**
     * Test a trouble that goes its own way.
     */
    @Test
    void testLeave()
    {
        events.happen(EventType.FLU, 3);
        assertTrue(events.isFresh());
        events.leave();
        assertFalse(events.isAsking());
        assertTrue(events.isActive(EventType.FLU));
        events.pass(1);
        assertTrue(events.isFresh());
        events.pass(2);
        assertFalse(events.isFresh());
        assertEquals(1, events.getLeft());
        events.pass(3);
        assertNull(events.getType());
    }

    /**
     * Test what is proposed: nothing happens without an answer, and it comes some days after one.
     */
    @Test
    void testOffer()
    {
        events.happen(EventType.RACE, 3);
        assertEquals(Phase.OFFERED, events.getPhase());
        assertEquals(Effect.NONE, events.getEffect());
        for (int day = 0; day < rules.answer(); day++)
        {
            assertEquals(EventType.RACE, events.getType());
            events.pass(day);
        }
        assertNull(events.getType(), "Without an answer, it goes elsewhere");

        events.happen(EventType.RACE, 3);
        events.leave();
        assertNull(events.getType());
        assertEquals(Place.MONEY, place.money);

        events.happen(EventType.RACE, 3);
        final long price = events.getPrice();
        events.act();
        assertEquals(Phase.COMING, events.getPhase());
        assertEquals(Place.MONEY - price, place.money);
        final int delay = rules.get(EventType.RACE).delay();
        for (int day = 0; day < delay; day++)
        {
            assertEquals(Phase.COMING, events.getPhase());
            events.pass(day);
        }
        assertEquals(Phase.RUNNING, events.getPhase());
        assertEquals(3, events.getLeft());
        assertFalse(events.isOther());
        assertTrue(events.getEffect().day() > 1);
        assertEquals(Place.MONEY - price + events.getGain(), place.money);
        assertTrue(place.reputation > 0);
    }

    /**
     * Test what was accepted and goes wrong.
     */
    @Test
    void testFailure()
    {
        place.ready = false;
        events.happen(EventType.PRESS, 8);
        events.act();
        for (int day = 0; day < rules.get(EventType.PRESS).delay(); day++)
        {
            events.pass(day);
        }
        assertTrue(events.isOther());
        assertTrue(place.reputation < 0);
        assertTrue(events.getEffect().day() < 1);
    }

    /**
     * Test the sliders.
     */
    @Test
    void testDifficulty()
    {
        final Difficulty none = new Difficulty(Map.of(Weight.EVENTS, 0));
        assertEquals(List.of(), pass(new Events(rules.weigh(none), 7, place), place, WINTER));

        final Difficulty hard = new Difficulty(Map.of(Weight.TROUBLES, 200));
        final EventRules weighed = rules.weigh(hard);
        final EventRule strike = rules.get(EventType.STRIKE);
        assertEquals(2 * strike.longest(), weighed.get(EventType.STRIKE).longest());
        assertEquals(2 * strike.getPrice(10), weighed.get(EventType.STRIKE).getPrice(10));
        assertEquals(rules.get(EventType.RACE), weighed.get(EventType.RACE));
        assertEquals(rules.get(EventType.VIDEO), weighed.get(EventType.VIDEO));
    }

    /**
     * Test that a saved game goes on as if it had not stopped.
     */
    @Test
    void testSave()
    {
        for (final int stop : new int[]
        {
            2, 40, 77
        })
        {
            final Events first = new Events(rules, 7, new Place());
            for (int day = WINTER; day > WINTER - stop; day--)
            {
                first.pass(day);
            }
            final StateWriter writer = new StateWriter();
            first.write(writer);
            final Events second = new Events(rules, 7, new Place());
            second.happen(EventType.FILM, 2);
            second.read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
            assertEquals(first.getType(), second.getType());
            assertEquals(first.getType() == null ? 0 : first.getLeft(), first.getType() == null ? 0 : second.getLeft());
            assertEquals(pass(first, place, WINTER - stop), pass(second, place, WINTER - stop));
        }
    }

    /**
     * A resort where everything is possible.
     */
    private static final class Place implements EventPlace
    {
        /** The money at the start. */
        private static final long MONEY = 5_000_000;

        /** The days left in the winter. */
        private int left = WINTER;
        /** The money. */
        private long money = MONEY;
        /** What was told of the resort. */
        private double reputation;
        /** Whether what was accepted goes well. */
        private boolean ready = true;
        /** The only event that is possible, <code>null</code> for all. */
        private EventType only;

        /**
         * Create the resort.
         */
        private Place()
        {
            super();
        }

        @Override
        public int getDaysLeft()
        {
            return left;
        }

        @Override
        public boolean isPossible(EventType type)
        {
            return only == null || type == only;
        }

        @Override
        public boolean isReady(EventType type)
        {
            return ready;
        }

        @Override
        public int countLifts()
        {
            return 10;
        }

        @Override
        public long getFree()
        {
            return money;
        }

        @Override
        public void pay(long amount)
        {
            money += amount;
        }

        @Override
        public void tell(double change)
        {
            reputation += change;
        }
    }
}
