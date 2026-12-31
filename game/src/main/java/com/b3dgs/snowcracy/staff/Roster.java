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
package com.b3dgs.snowcracy.staff;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The people of a resort one by one: those at work in winter, and those who come back out of it.
 */
final class Roster
{
    /** The name of the people in a saved game. */
    private static final String PEOPLE_KEY = "people";
    /** The name of the number of the next one. */
    private static final String NEXT_KEY = "next";
    /** What makes these numbers other than those of the winters. */
    private static final long SALT = 0x524F_5354_4552_0000L;
    /** What makes the numbers of a day other than those of the next one. */
    private static final long DAY = 0x9E37_79B9L;

    /** The rules. */
    private final LifeRules rules;
    /** What makes the people of this resort different from others. */
    private final long seed;
    /** The people, those who came first before. */
    private final List<Worker> people = new ArrayList<>();
    /** The numbers of somebody for a day. */
    private final RandomSource random = new RandomSource(SALT);
    /** The number of the next one. */
    private int next;

    /**
     * Create the list, with nobody.
     * 
     * @param rules The rules.
     * @param seed What makes the people of this resort different from others.
     */
    Roster(LifeRules rules, long seed)
    {
        super();
        this.rules = rules;
        this.seed = seed ^ SALT;
    }

    /**
     * Have as many people as signed: new ones come, or the last ones leave.
     * 
     * @param trade The trade.
     * @param count The people who signed.
     * @param locals Those who live there.
     */
    void hire(Trade trade, int count, int locals)
    {
        for (int i = count(trade); i < count; i++)
        {
            people.add(new Worker(rules, seed, next, trade, i < locals));
            next++;
        }
        for (int i = people.size() - 1; i >= 0 && count(trade) > count; i--)
        {
            if (people.get(i).getTrade() == trade)
            {
                people.remove(i);
            }
        }
    }

    /**
     * End a day of winter, and tell who comes the next one.
     * 
     * @param loads Gives the work there was for each one at work, 1 as planned and 0 with nothing to do.
     * @param pay The pay, in percent of the usual one.
     * @param day The number of the day.
     */
    void pass(ToDoubleFunction<Trade> loads, int pay, int day)
    {
        people.forEach(worker -> worker.live(loads.applyAsDouble(worker.getTrade()), pay));
        for (final Worker worker : people)
        {
            // Some wait for the others to come back: a small team never stops as a whole.
            if (countAway(worker.getTrade()) < Math.ceil(rules.away() * count(worker.getTrade())))
            {
                reseed(worker, day);
                worker.draw(random);
            }
        }
    }

    /**
     * End the winter: only those who come back are kept.
     * 
     * @param day The number of the day.
     */
    void leave(int day)
    {
        people.removeIf(worker ->
        {
            reseed(worker, day);
            return !worker.isLoyal(random);
        });
        people.forEach(Worker::leave);
    }

    /**
     * Use the numbers of somebody for a day: a saved game goes on as if it had not stopped.
     * 
     * @param worker The person.
     * @param day The number of the day.
     */
    private void reseed(Worker worker, int day)
    {
        random.reseed(RandomSource.mix64(RandomSource.mix64(seed + worker.getId()) + DAY * day));
    }

    /**
     * Get the people of a trade.
     * 
     * @param trade The trade.
     * @return The people.
     */
    private Stream<Worker> stream(Trade trade)
    {
        return people.stream().filter(worker -> worker.getTrade() == trade);
    }

    /**
     * Count the people of a trade.
     * 
     * @param trade The trade.
     * @return The count, with those away.
     */
    int count(Trade trade)
    {
        return (int) stream(trade).count();
    }

    /**
     * Count the people of a trade who are off today.
     * 
     * @param trade The trade.
     * @return The count.
     */
    int countAway(Trade trade)
    {
        return (int) stream(trade).filter(Worker::isAway).count();
    }

    /**
     * Get what the people of a trade can do today.
     * 
     * @param trade The trade.
     * @return The work, about 1 for each one there.
     */
    double getWork(Trade trade)
    {
        return stream(trade).mapToDouble(Worker::getWork).sum();
    }

    /**
     * Get what people of a trade ask, compared to as many newcomers.
     * 
     * @param trade The trade.
     * @param count The people paid.
     * @return The usual pays there are to pay.
     */
    double getPays(Trade trade, int count)
    {
        final double known = stream(trade).limit(count).mapToDouble(Worker::getSeniority).sum();
        return known + Math.max(0, count - count(trade));
    }

    /**
     * Get the people.
     * 
     * @return The people, which cannot be changed.
     */
    List<Worker> getPeople()
    {
        return Collections.unmodifiableList(people);
    }

    /**
     * Write the people.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(NEXT_KEY, next);
        file.putList(PEOPLE_KEY, people, Worker::write);
    }

    /**
     * Read the people.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        next = file.getInt(NEXT_KEY, 0);
        people.clear();
        file.getList(PEOPLE_KEY).forEach(part -> people.add(Worker.read(rules, seed, part)));
    }
}
