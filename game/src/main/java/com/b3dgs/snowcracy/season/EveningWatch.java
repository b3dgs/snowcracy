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
package com.b3dgs.snowcracy.season;

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.evening.Evening;
import com.b3dgs.snowcracy.evening.EveningRules;
import com.b3dgs.snowcracy.evening.Outlook;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Slows the time down, so that the player sees the torches and the fireworks: each time for who lives the days or takes
 * the first speed, and the first time of a winter when the days fly by. A choice of the speed meanwhile lets the time
 * fly again.
 */
final class EveningWatch
{
    /** The name of the last evening shown in a saved game. */
    private static final String SEEN_KEY = "evening";
    /** No day. */
    private static final int NONE = -1;
    /** Longer than a winter and shorter than the time between two, in days. */
    private static final int WINTER = 180;

    /** The evening of the resort the player looks at, <code>null</code> before the first one. */
    private Evening evening;
    /** The day of the last evening shown. */
    private int seen = NONE;
    /** The day of the last evening the player did not want to see. */
    private int skipped = NONE;
    /** Whether the time is slowed down. */
    private boolean slow;

    /**
     * Create the watch.
     */
    EveningWatch()
    {
        super();
    }

    /**
     * Look at a resort.
     * 
     * @param shown The evening of the resort.
     */
    void look(Evening shown)
    {
        evening = shown;
    }

    /**
     * Let the time pass, at most up to the start of an evening to see.
     * 
     * @param passed The part of the day that passed.
     * @param step What would pass of it.
     * @param seconds The same for the player, in seconds.
     * @param day The number of the day.
     * @param wanted Whether the evening of each week is shown, rather than the first one of a winter.
     * @return The part of the day that passed then.
     */
    double pass(double passed, double step, double seconds, int day, boolean wanted)
    {
        final double next = passed + step;
        slow = false;
        if (evening != null && isShown(day, wanted))
        {
            final EveningRules rules = evening.getRules();
            final double start = DayHours.getPassed(rules.getStart(evening.getFirst()));
            final double end = DayHours.getPassed(rules.end());
            if (next >= start && passed < end)
            {
                slow = true;
                seen = day;
                final double whole = end - DayHours.getPassed(rules.descent());
                return Maths.clamp(passed + seconds * whole / rules.seconds(), start, next);
            }
        }
        return next;
    }

    /**
     * Tell whether the evening of a day is shown.
     * 
     * @param day The number of the day.
     * @param wanted Whether the evening of each week is.
     * @return <code>true</code> if it is.
     */
    private boolean isShown(int day, boolean wanted)
    {
        final boolean planned = evening.getFirst() != null && evening.getOutlook() == Outlook.PLANNED;
        final boolean fresh = seen == NONE || seen == day || day - seen > WINTER;
        return planned && skipped != day && (wanted || fresh);
    }

    /**
     * Let the time fly again, if it is slowed down.
     * 
     * @param day The number of the day.
     */
    void skip(int day)
    {
        if (slow)
        {
            slow = false;
            skipped = day;
        }
    }

    /**
     * Tell whether the time is slowed down.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isSlow()
    {
        return slow;
    }

    /**
     * Follow what goes on in the evening, when the time passes slowly enough to see it.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return <code>true</code> if another act starts, or if one ends.
     */
    boolean follow(double days)
    {
        return evening != null && evening.follow(days);
    }

    /**
     * Show nothing of the evening, when the days fly by.
     * 
     * @return <code>true</code> if an act was seen.
     */
    boolean hide()
    {
        return evening != null && evening.hide();
    }

    /**
     * Write what was shown for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(SEEN_KEY, seen);
    }

    /**
     * Read what was shown again from a saved game.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        seen = file.getInt(SEEN_KEY, NONE);
        skipped = NONE;
        slow = false;
    }
}
