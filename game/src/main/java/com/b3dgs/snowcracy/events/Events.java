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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What happens to the resorts of the player, one event at a time and in winter only. An event the player does not
 * answer goes its own way: nothing ever has to be answered. The same area always has the same chances on the same days.
 */
public final class Events
{
    /** The name of the type in a saved game. */
    private static final String TYPE_KEY = "type";
    /** The name of the phase. */
    private static final String PHASE_KEY = "phase";
    /** The name of the days left. */
    private static final String LEFT_KEY = "left";
    /** The name of the days it lasts once it starts. */
    private static final String LENGTH_KEY = "length";
    /** The name of whether the player can still answer. */
    private static final String ASKING_KEY = "asking";
    /** The name of whether it takes its other way. */
    private static final String OTHER_KEY = "other";
    /** The name of the days of rest. */
    private static final String REST_KEY = "rest";
    /** The name of the last events. */
    private static final String PAST_KEY = "past";
    /** What makes the numbers of the events other than those of the weather, of the visitors and of the lifts. */
    private static final long SALT = 0x4556_454E_5453_2121L;

    /** The days something is new. */
    private static final int FRESH = 2;

    /** The rules. */
    private final EventRules rules;
    /** What makes this area different from another. */
    private final long seed;
    /** Where they happen. */
    private final EventPlace place;
    /** The numbers of a day. */
    private final RandomSource random = new RandomSource(SALT);
    /** The last events, the newest last: they do not come back at once. */
    private final Deque<EventType> past = new ArrayDeque<>();
    /** What happens, <code>null</code> when nothing does. */
    private EventType type;
    /** How far it is. */
    private Phase phase = Phase.RUNNING;
    /** The days left in this phase, the current one included. */
    private int left;
    /** The days it lasts once it starts. */
    private int length;
    /** Whether the player can still answer. */
    private boolean asking;
    /** Whether the player acted on it, or whether what was accepted goes wrong. */
    private boolean other;
    /** The days before another one can happen. */
    private int rest;

    /**
     * Create the events of an area, where nothing happened yet.
     * 
     * @param rules The rules.
     * @param seed What makes this area different from another.
     * @param place Where they happen.
     */
    public Events(EventRules rules, long seed, EventPlace place)
    {
        super();
        this.rules = rules;
        // Mixed first: the days of an area are not those of the next one, a day later.
        this.seed = RandomSource.mix64(seed ^ SALT);
        this.place = place;
    }

    /**
     * Go to the next day.
     * 
     * @param day The number of the day that starts.
     * @return <code>true</code> if something new happens.
     */
    public boolean pass(int day)
    {
        if (place.getDaysLeft() <= 0)
        {
            end();
            rest = 0;
            return false;
        }
        boolean happens = false;
        if (type != null)
        {
            go();
        }
        else if (rest > 0)
        {
            rest--;
        }
        else
        {
            happens = draw(day);
        }
        return happens;
    }

    /**
     * Let a day pass on what happens.
     */
    private void go()
    {
        left--;
        if (left <= 0)
        {
            if (phase == Phase.COMING)
            {
                other = !place.isReady(type);
                start();
            }
            else
            {
                end();
            }
        }
    }

    /**
     * End what happens.
     */
    private void end()
    {
        type = null;
        asking = false;
        other = false;
        rest = rules.rest();
    }

    /**
     * Let what happens change the resort.
     */
    private void start()
    {
        phase = Phase.RUNNING;
        left = length;
        place.pay(Math.round(getEffect().money()));
        place.tell(getEffect().reputation());
    }

    /**
     * Draw whether something happens.
     * 
     * @param day The number of the day.
     * @return <code>true</code> if something does.
     */
    private boolean draw(int day)
    {
        // Each day has its own numbers: a saved game goes on as if it had not stopped.
        random.reseed(RandomSource.mix64(seed + day));
        final double chance = random.nextDouble();
        if (chance >= rules.chance())
        {
            return false;
        }
        final EventType drawn = choose(random.nextDouble());
        if (drawn != null)
        {
            happen(drawn, rules.get(drawn).getLength(random.nextDouble()));
        }
        return drawn != null;
    }

    /**
     * Choose between the events that are possible today.
     * 
     * @param share What was drawn, from 0 to 1.
     * @return The event, <code>null</code> if none is possible.
     */
    private EventType choose(double share)
    {
        final List<EventType> possible = new ArrayList<>();
        double total = 0;
        for (final EventType next : EventType.values())
        {
            if (!past.contains(next) && isInTime(next) && place.isPossible(next))
            {
                possible.add(next);
                total += rules.get(next).weight();
            }
        }
        double sum = share * total;
        EventType chosen = null;
        for (final EventType next : possible)
        {
            if (sum >= 0)
            {
                chosen = next;
            }
            sum -= rules.get(next).weight();
        }
        return chosen;
    }

    /**
     * Check if what is proposed can end before the winter.
     * 
     * @param next The event.
     * @return <code>true</code> if there is enough time.
     */
    private boolean isInTime(EventType next)
    {
        final EventRule rule = rules.get(next);
        return !next.isOffer() || rules.answer() + rule.delay() + rule.longest() <= place.getDaysLeft();
    }

    /**
     * Let something happen, or be proposed.
     * 
     * @param next The event.
     * @param days The days it lasts.
     */
    void happen(EventType next, int days)
    {
        past.addLast(next);
        while (past.size() > rules.memory())
        {
            past.removeFirst();
        }
        type = next;
        length = days;
        other = false;
        asking = next.isOffer() || rules.get(next).isActed();
        if (next.isOffer())
        {
            phase = Phase.OFFERED;
            left = rules.answer();
        }
        else
        {
            start();
        }
    }

    /**
     * Tell whether the player can act on what happens, or accept it.
     * 
     * @return <code>true</code> if there is something to answer and enough money.
     */
    public boolean isPayable()
    {
        return asking && getPrice() <= Math.max(0, place.getFree());
    }

    /**
     * Act on what happens, or accept it. Nothing changes without enough money.
     */
    public void act()
    {
        if (isPayable())
        {
            place.pay(-getPrice());
            asking = false;
            if (type.isOffer())
            {
                phase = Phase.COMING;
                left = Math.max(1, rules.get(type).delay());
            }
            else
            {
                other = true;
                left = Math.min(left, rules.get(type).acted());
            }
        }
    }

    /**
     * Let what happens go its own way, or refuse it.
     */
    public void leave()
    {
        if (asking && type.isOffer())
        {
            end();
        }
        asking = false;
    }

    /**
     * Get what happens.
     * 
     * @return The type, <code>null</code> when nothing happens.
     */
    public EventType getType()
    {
        return type;
    }

    /**
     * Get how far it is.
     * 
     * @return The phase, to read only when something happens.
     */
    public Phase getPhase()
    {
        return phase;
    }

    /**
     * Get the days left in this phase.
     * 
     * @return The days, the current one included.
     */
    public int getLeft()
    {
        return left;
    }

    /**
     * Tell whether the player can still answer.
     * 
     * @return <code>true</code> if so.
     */
    public boolean isAsking()
    {
        return asking;
    }

    /**
     * Tell whether the player acted on it, or whether what was accepted goes wrong.
     * 
     * @return <code>true</code> if so.
     */
    public boolean isOther()
    {
        return other;
    }

    /**
     * Get what it costs to act or to accept.
     * 
     * @return The price, in Flakes, 0 when nothing happens.
     */
    public long getPrice()
    {
        return type == null ? 0 : rules.get(type).getPrice(place.countLifts());
    }

    /**
     * Tell whether it changes the resort since a moment only.
     * 
     * @return <code>true</code> on its first days.
     */
    public boolean isFresh()
    {
        return type != null && phase == Phase.RUNNING && length - left < FRESH;
    }

    /**
     * Get the money it brings by itself.
     * 
     * @return The money, in Flakes, 0 when nothing happens.
     */
    public long getGain()
    {
        return type == null ? 0 : Math.round(rules.get(type).usual().money());
    }

    /**
     * Get what it changes today.
     * 
     * @return The effect, {@link Effect#NONE} when nothing happens yet.
     */
    public Effect getEffect()
    {
        if (type == null || phase != Phase.RUNNING)
        {
            return Effect.NONE;
        }
        final EventRule rule = rules.get(type);
        return other ? rule.other() : rule.usual();
    }

    /**
     * Tell whether an event troubles the resort today, as nobody did anything about it.
     * 
     * @param trouble The type of the event.
     * @return <code>true</code> if it does.
     */
    public boolean isActive(EventType trouble)
    {
        return type == trouble && phase == Phase.RUNNING && !other;
    }

    /**
     * Get the rules.
     * 
     * @return The rules.
     */
    public EventRules getRules()
    {
        return rules;
    }

    /**
     * Write the state.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        if (type != null)
        {
            file.put(TYPE_KEY, type);
            file.put(PHASE_KEY, phase);
            file.put(LEFT_KEY, left);
            file.put(LENGTH_KEY, length);
            file.put(ASKING_KEY, asking);
            file.put(OTHER_KEY, other);
        }
        file.put(REST_KEY, rest);
        file.putList(PAST_KEY, past, (last, part) -> part.put(TYPE_KEY, last));
    }

    /**
     * Read the state. Nothing happened yet in a game saved before the events.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If a type or a phase is unknown.
     */
    public void read(StateReader file)
    {
        type = file.has(TYPE_KEY) ? file.getEnum(TYPE_KEY, EventType.ROCKFALL) : null;
        phase = file.getEnum(PHASE_KEY, Phase.RUNNING);
        left = file.getInt(LEFT_KEY, 1);
        length = file.getInt(LENGTH_KEY, 1);
        asking = file.getBoolean(ASKING_KEY, false);
        other = file.getBoolean(OTHER_KEY, false);
        rest = file.getInt(REST_KEY, 0);
        past.clear();
        if (file.has(PAST_KEY))
        {
            file.getList(PAST_KEY).forEach(part -> past.addLast(part.getEnum(TYPE_KEY, EventType.ROCKFALL)));
        }
    }
}
