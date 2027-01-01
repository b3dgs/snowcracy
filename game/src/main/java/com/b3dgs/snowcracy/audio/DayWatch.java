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
package com.b3dgs.snowcracy.audio;

import java.util.function.Consumer;

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.events.Phase;
import com.b3dgs.snowcracy.season.Season;

/**
 * Tells what the days bring: the start and the end of the winter, a breakdown, an event, and the bell of the village
 * when the lifts open, at noon and when they close.
 */
final class DayWatch
{
    /** The hour of the middle of the day. */
    private static final int NOON = 12;

    /** Plays the effects. */
    private final Consumer<Effect> board;
    /** The days followed, <code>null</code> for none. */
    private Season season;
    /** The state of the days that was read. */
    private int revision;
    /** Whether it was winter. */
    private boolean winter;
    /** The lifts under repair. */
    private int broken;
    /** What happened, <code>null</code> for nothing. */
    private EventType type;
    /** How far it was. */
    private Phase phase;
    /** The minute of the clock. */
    private int minute;

    /**
     * Create the watch.
     * 
     * @param board Plays the effects.
     */
    DayWatch(Consumer<Effect> board)
    {
        super();
        this.board = board;
    }

    /**
     * Follow the days. Other days start without a sound.
     * 
     * @param days The days, <code>null</code> for none.
     */
    void update(Season days)
    {
        if (days != season)
        {
            season = days;
            if (days != null)
            {
                read();
                minute = days.getMinute();
            }
        }
        else if (days != null)
        {
            if (revision != days.getRevision())
            {
                compare();
                read();
            }
            ring();
        }
    }

    /**
     * Tell what changed. The seasons come first: they are heard once a year.
     */
    private void compare()
    {
        final Events events = season.getEvents();
        if (winter != season.isWinter())
        {
            board.accept(winter ? Effect.SEASON_ENDS : Effect.SEASON_OPENS);
        }
        else if (events.getType() != null && (events.getType() != type || isStarted(events)))
        {
            board.accept(isTrouble(events) ? Effect.TROUBLE : Effect.POSTCARD);
        }
        else if (season.getOperation().countBroken() > broken)
        {
            board.accept(Effect.BREAKDOWN);
        }
    }

    /**
     * Tell whether what the player accepted starts.
     * 
     * @param events What happens.
     * @return <code>true</code> if it was awaited.
     */
    private boolean isStarted(Events events)
    {
        return phase == Phase.COMING && events.getPhase() == Phase.RUNNING;
    }

    /**
     * Tell whether what happens is a trouble.
     * 
     * @param events What happens.
     * @return <code>false</code> for good news, a proposal, or one that goes well.
     */
    private static boolean isTrouble(Events events)
    {
        final EventType now = events.getType();
        return now.isOffer() ? events.getPhase() == Phase.RUNNING && events.isOther() : !now.isGood();
    }

    /**
     * Remember the state of the days.
     */
    private void read()
    {
        revision = season.getRevision();
        winter = season.isWinter();
        broken = season.getOperation().countBroken();
        type = season.getEvents().getType();
        phase = season.getEvents().getPhase();
    }

    /**
     * Ring the bell at its hours, at the normal speed only: it would ring all the time at a faster one.
     */
    private void ring()
    {
        final int now = season.getMinute();
        final double closing = season.getRules().calendar().closing();
        if (now != minute)
        {
            // Nothing rings when the days that flew by, without any hour, are lived again.
            final boolean heard = minute >= 0 && !season.isFlying() && season.getHaste() <= 1;
            if (heard && (isPassed(DayHours.OPENING, now) || isPassed(NOON, now) || isPassed(closing, now)))
            {
                board.accept(Effect.BELL);
            }
            minute = now;
        }
    }

    /**
     * Tell whether an hour is just passed.
     * 
     * @param hour The hour.
     * @param now The minute of the clock.
     * @return <code>true</code> if it is.
     */
    private boolean isPassed(double hour, int now)
    {
        final double time = hour * DayHours.MINUTES;
        return minute < time && now >= time;
    }
}
