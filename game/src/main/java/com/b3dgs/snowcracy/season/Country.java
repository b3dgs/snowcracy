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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.snowcracy.avalanche.Avalanches;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.economy.Solvency;
import com.b3dgs.snowcracy.economy.Treasury;
import com.b3dgs.snowcracy.evening.Evening;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.goals.Goals;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.staff.Labor;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;
import com.b3dgs.snowcracy.weather.WeatherSource;

/**
 * What the resorts of the player share: the time, the weather and the snow. It lets the days pass on all of them.
 */
final class Country // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The name of the date in a saved game. */
    private static final String DATE_KEY = "date";
    /** The name of the part of the day that passed. */
    private static final String PASSED_KEY = "passed";
    /** The name of what the player lived in the games saved before there was one list of speeds. */
    private static final String RHYTHM_KEY = "rhythm";
    /** The name of the speed. */
    private static final String SPEED_KEY = "speed";
    /** The name of the notice. */
    private static final String NOTICE_KEY = "notice";
    /** The name of the weather. */
    private static final String WEATHER_KEY = "weather";
    /** The name of the snow. */
    private static final String SNOW_KEY = "snow";
    /** The name of the danger of avalanches. */
    private static final String AVALANCHES_KEY = "avalanches";
    /** The name of what happens. */
    private static final String EVENTS_KEY = "events";
    /** The name of the evenings shown. */
    private static final String EVENINGS_KEY = "evenings";
    /** The name of what is achieved. */
    private static final String GOALS_KEY = "goals";
    /** The name of whether a run opened this winter. */
    private static final String OPENED_KEY = "opened";
    /** The time between two days shown while they fly by, in seconds: the eye can read each one. */
    private static final double SHOWN = 0.25;
    /** The hours the last skiers have to go down once the lifts are closed. */
    private static final double SWEEP = 0.5;
    /** The days before the first one, whose snow is on the ground at the start. */
    private static final int BEFORE = 75;

    /** The resorts of the player, the first one of the game first. */
    private final List<ResortDays> resorts = new ArrayList<>();
    /** The calendar. */
    private final Calendar calendar;
    /** The weather. */
    private final WeatherSource weather;
    /** The snow. */
    private final Snowpack snowpack;
    /** The danger of avalanches. */
    private final Avalanches avalanches;
    /** What happens. */
    private final Events events;
    /** The people who look for work. */
    private final Labor labor;
    /** What is achieved. */
    private final ResortRecord achieved;
    /** Shows the evenings of the holidays. */
    private final EveningWatch evenings = new EveningWatch();
    /** The current day. */
    private GameDate date;
    /** The part of the day that passed, from 0 to 1. */
    private double passed;
    /** Whether the time is stopped. */
    private boolean paused = true;
    /** The index of the speed. */
    private int speed;
    /** The hour at the last step: the lifts close, the date changes and the snow turns at a full one. */
    private int hour = SnowDay.FIRST;
    /** Whether the days fly by. */
    private boolean flying;
    /** Whether a day passed since they do. */
    private boolean flown;
    /** Whether a day passed that is not shown yet. */
    private boolean unseen;
    /** The time since a day was shown, in seconds. */
    private double waited;
    /** Whether a run opened this winter. */
    private boolean opened;
    /** Why the time stopped by itself, <code>null</code> once it runs again. */
    private Notice notice = Notice.START;
    /** Counts what the player sees change. */
    private int revision;

    /**
     * Create the days, from the first one of the calendar.
     * 
     * @param rules What the days follow.
     * @param terrain The ground of the first resort.
     */
    Country(SeasonRules rules, Terrain terrain)
    {
        super();
        calendar = rules.calendar();
        snowpack = new Snowpack(terrain.getBase(), terrain.getSettings().maxHeight());
        avalanches = new Avalanches(rules.avalanche(), terrain);
        // One year later, so that there are days before the first one.
        final int before = calendar.start().number() + GameDate.YEAR - BEFORE;
        weather = new WeatherSource(rules.climate(), terrain.getSettings().seed(), new GameDate(before));
        for (int i = 0; i < BEFORE; i++)
        {
            snowpack.update(weather.get(0));
            avalanches.update(weather.get(0));
            weather.advance();
        }
        date = calendar.start();
        labor = new Labor(rules.staff(), terrain.getSettings().seed(), calendar.winter());
        events = new Events(rules.events(), terrain.getSettings().seed(), new ResortPlace(this, resorts));
        achieved = new ResortRecord(this, resorts, rules.goals());
    }

    /**
     * Add a resort of the player.
     * 
     * @param resort The resort.
     */
    void add(ResortDays resort)
    {
        resorts.add(resort);
    }

    /**
     * Tell whether a resort is the first one of the player.
     * 
     * @param resort The resort.
     * @return <code>true</code> if it is.
     */
    boolean isFirst(ResortDays resort)
    {
        return resorts.get(0) == resort;
    }

    /**
     * Tell whether a resort is one of the player.
     * 
     * @param resort The resort.
     * @return <code>true</code> if it is.
     */
    boolean isOwned(ResortDays resort)
    {
        return resorts.stream().anyMatch(owned -> owned == resort);
    }

    /**
     * Take a change the player sees.
     */
    void change()
    {
        revision++;
    }

    /**
     * Follow what the player changed in a resort, and in those linked to it.
     * 
     * @param changed The resort.
     */
    void live(ResortDays changed)
    {
        final List<ResortDays> lived = isOwned(changed) ? resorts : List.of(changed);
        lived.forEach(ResortDays::open);
        link(lived);
        ski(lived);
        change();
    }

    /**
     * Let the time pass.
     * 
     * @param seconds The time of the player, in seconds.
     * @param busy Whether the player is placing something: the time then never runs fast by itself.
     * @param evening The evening of the resort the player looks at.
     */
    void update(double seconds, boolean busy, Evening evening)
    {
        evenings.look(evening);
        if (paused)
        {
            return;
        }
        // The player needs time to place something.
        setFlying(Pace.isFlying(speed) && !busy);
        move(seconds, busy);
        while (passed >= 1 && !paused)
        {
            passed -= 1;
            pass();
        }
        show(seconds);
        follow();
    }

    /**
     * Show the days that passed. Those that fly by are not all shown, so that the figures do not flicker.
     * 
     * @param seconds The time of the player, in seconds.
     */
    private void show(double seconds)
    {
        waited += seconds;
        if (unseen && (!isFlying() || waited >= SHOWN))
        {
            unseen = false;
            waited = 0;
            revision++;
        }
    }

    /**
     * Move the time in the day, slowly in an evening to see.
     * 
     * @param seconds The time of the player, in seconds.
     * @param busy Whether the player is placing something: the time then never slows down by itself.
     */
    private void move(double seconds, boolean busy)
    {
        final Pace pace = calendar.pace();
        final double step = seconds * pace.getDays(Pace.isFlying(speed) && !flying ? Pace.NORMAL : speed);
        if (!busy || evenings.isSlow())
        {
            passed = evenings.pass(passed, step, seconds, date.number(), !flying);
            flown &= !evenings.isSlow();
        }
        else
        {
            passed += step;
        }
    }

    /**
     * Tell that another hour or another part of the evening starts.
     */
    private void follow()
    {
        if (!isFlying() && hour != DayHours.getHour(getTime()))
        {
            hour = DayHours.getHour(getTime());
            revision++;
        }
        if (isFlying() ? evenings.hide() : evenings.follow(getTime()))
        {
            revision++;
        }
    }

    /**
     * Write the days for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(DATE_KEY, date.number());
        file.put(PASSED_KEY, flown ? 0 : passed);
        file.put(OPENED_KEY, opened);
        file.put(SPEED_KEY, speed);
        if (notice != null)
        {
            file.put(NOTICE_KEY, notice);
        }
        file.putPart(WEATHER_KEY, weather::write);
        file.putPart(SNOW_KEY, snowpack::write);
        file.putPart(AVALANCHES_KEY, avalanches::write);
        file.putPart(EVENTS_KEY, events::write);
        file.putPart(EVENINGS_KEY, evenings::write);
        file.putPart(GOALS_KEY, achieved.getGoals()::write);
    }

    /**
     * Take what the resort has at the start as achieved.
     */
    void startGoals()
    {
        achieved.start();
    }

    /**
     * Read what is achieved again from a saved game, once the resort is read. An older game starts with what it has.
     * 
     * @param file What was written.
     */
    void readGoals(StateReader file)
    {
        if (file.has(GOALS_KEY))
        {
            achieved.getGoals().read(file.getPart(GOALS_KEY));
        }
        else
        {
            startGoals();
        }
    }

    /**
     * Get what is achieved.
     * 
     * @return The goals.
     */
    Goals getGoals()
    {
        return achieved.getGoals();
    }

    /**
     * Get the money the resorts share.
     * 
     * @return The money.
     */
    private Treasury getTreasury()
    {
        return resorts.get(0).getBudget().getTreasury();
    }

    /**
     * Read the days again from a saved game, with the time stopped.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit the area.
     */
    void read(StateReader file)
    {
        date = new GameDate(file.getInt(DATE_KEY, date.number()));
        passed = Maths.clamp(file.getDouble(PASSED_KEY, 0), 0, 1);
        // The speeds of a game saved with a rhythm were other ones.
        speed = file.has(RHYTHM_KEY) ? Pace.NORMAL : Maths.clamp(file.getInt(SPEED_KEY, 0), 0, Pace.COUNT - 1);
        opened = file.getBoolean(OPENED_KEY, calendar.winter().contains(date));
        notice = file.has(NOTICE_KEY) ? file.getEnum(NOTICE_KEY, Notice.START) : null;
        paused = true;
        flying = false;
        flown = false;
        weather.read(file.getPart(WEATHER_KEY));
        snowpack.read(file.getPart(SNOW_KEY));
        avalanches.read(file.getPart(AVALANCHES_KEY), snowpack);
        events.read(file.getPart(EVENTS_KEY));
        evenings.read(file.getPart(EVENINGS_KEY));
    }

    /**
     * Stop the time, or let it run again.
     */
    void togglePause()
    {
        setPaused(!paused);
    }

    /**
     * Let the time run at a speed.
     * 
     * @param index The index of the speed, brought back in the ones there are.
     */
    void setSpeed(int index)
    {
        speed = Maths.clamp(index, 0, Pace.COUNT - 1);
        setFlying(flying && Pace.isFlying(speed));
        if (!paused)
        {
            evenings.skip(date.number());
            follow();
        }
        setPaused(false);
    }

    /**
     * Get the speed.
     * 
     * @return The index of the speed.
     */
    int getSpeed()
    {
        return speed;
    }

    /**
     * Tell whether the time is stopped.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isPaused()
    {
        return paused;
    }

    /**
     * Tell whether the days fly by, too fast to live their hours. They do not while the player places something, nor
     * while an evening is shown.
     * 
     * @return <code>true</code> if they do.
     */
    boolean isFlying()
    {
        return flying && !evenings.isSlow();
    }

    /**
     * Get how fast people are seen moving, which follows the speed of the clock.
     * 
     * @return How many times faster than at the normal speed, 0 when the days fly by.
     */
    double getHaste()
    {
        final double haste;
        if (isFlying())
        {
            haste = 0;
        }
        else
        {
            haste = evenings.isSlow() || Pace.isFlying(speed) ? 1 : calendar.pace().getHaste(speed);
        }
        return haste;
    }

    /**
     * Get why the time stopped by itself.
     * 
     * @return The reason, <code>null</code> once it runs again.
     */
    Notice getNotice()
    {
        return notice;
    }

    /**
     * Get the current day.
     * 
     * @return The day.
     */
    GameDate getDate()
    {
        return date;
    }

    /**
     * Get the day the clock is in: the next one after midnight, while the weather and the visitors stay the ones of
     * the current day until the morning.
     * 
     * @return The day.
     */
    GameDate getClockDate()
    {
        return !isFlying() && isLate() ? date.plus(1) : date;
    }

    /**
     * Get the minute the clock shows.
     * 
     * @return The minutes since midnight, under 0 while the days fly by.
     */
    int getMinute()
    {
        return isFlying() ? -1 : DayHours.getMinute(getTime());
    }

    /**
     * Tell whether the lifts are closed until the morning. When the days fly by, the hours are not lived.
     * 
     * @return <code>true</code> if they are.
     */
    boolean isNight()
    {
        return isPassed(calendar.closing());
    }

    /**
     * Tell whether the last skiers are down too, some time after the lifts close.
     * 
     * @return <code>true</code> if nobody is left on the runs.
     */
    boolean isDeserted()
    {
        return isPassed(calendar.closing() + SWEEP);
    }

    /**
     * Tell whether an hour of the day is passed.
     * 
     * @param end The hour.
     * @return <code>true</code> if the hours are lived and it is.
     */
    private boolean isPassed(double end)
    {
        return !isFlying() && passed >= DayHours.getPassed(end);
    }

    /**
     * Get the time.
     * 
     * @return The days since the first one of the first year, with what is passed of this one.
     */
    double getTime()
    {
        return date.number() + passed;
    }

    /**
     * Get the weather of the current day or of one of the next ones.
     * 
     * @param ahead The days after the current one, from 0 to {@link WeatherSource#FORECAST}.
     * @return The weather.
     */
    Weather getWeather(int ahead)
    {
        return weather.get(ahead);
    }

    /**
     * Get the snow.
     * 
     * @return The snow.
     */
    Snowpack getSnowpack()
    {
        return snowpack;
    }

    /**
     * Get the danger of avalanches on the mountain today. It is never told lower than what an event closes
     * the steep runs for.
     * 
     * @return The level.
     */
    DangerLevel getDanger()
    {
        final DangerLevel level = avalanches.getLevel(weather.get(0), snowpack);
        final boolean closed = events.isActive(EventType.AVALANCHE) && !level.isAtLeast(DangerLevel.CONSIDERABLE);
        return closed ? DangerLevel.CONSIDERABLE : level;
    }

    /**
     * Get the count of what the player saw change, to show it again only then.
     * 
     * @return The count.
     */
    int getRevision()
    {
        return revision;
    }

    /**
     * Tell whether midnight is passed.
     * 
     * @return <code>true</code> between midnight and the morning.
     */
    private boolean isLate()
    {
        return DayHours.getTime(getTime()) >= date.number() + 1.0;
    }

    /**
     * Stop the time, or let it run.
     * 
     * @param stopped Whether it is stopped.
     */
    private void setPaused(boolean stopped)
    {
        // A bankrupt resort lives no more day.
        paused = stopped || getTreasury().getSolvency().isBankrupt();
        setFlying(flying && !paused);
        if (!paused)
        {
            notice = null;
        }
        revision++;
    }

    /**
     * Let the days fly by, or live their hours again. They are lived again from a morning: no hour was shown.
     * 
     * @param fast Whether the days fly by.
     */
    private void setFlying(boolean fast)
    {
        if (flying != fast)
        {
            flying = fast;
            passed = flown ? 0 : passed;
            flown = false;
            revision++;
        }
    }

    /**
     * Stop the time by itself.
     * 
     * @param reason Why.
     */
    private void stop(Notice reason)
    {
        notice = reason;
        paused = true;
        passed = 0;
        flying = false;
    }

    /**
     * Go to the next day.
     */
    private void pass()
    {
        resorts.forEach(ResortDays::endDay);
        snowpack.update(weather.get(0));
        avalanches.update(weather.get(0));
        resorts.forEach(ResortDays::settle);
        getTreasury().pass();
        weather.advance();
        date = date.plus(1);
        if (calendar.winter().isStart(date))
        {
            opened = false;
            resorts.forEach(ResortDays::startWinter);
            stop(Notice.WINTER_STARTS);
        }
        else if (calendar.winter().isOver(date))
        {
            resorts.forEach(ResortDays::endWinter);
            getTreasury().close();
            resorts.forEach(ResortDays::report);
            stop(Notice.WINTER_ENDS);
        }
        followBank();
        happen();
        resorts.forEach(ResortDays::startDay);
        open();
        link(resorts);
        resorts.forEach(ResortDays::welcome);
        ski(resorts);
        resorts.forEach(ResortDays::count);
        achieved.follow();
        flown = flying && !paused;
        unseen = true;
    }

    /**
     * Stop the time on the first day of a winter with an open run, when the days fly by.
     */
    private void open()
    {
        if (!opened && calendar.winter().contains(date)
            && resorts.stream().anyMatch(resort -> resort.getOperation().countRuns() > 0))
        {
            opened = true;
            if (flying && !paused)
            {
                stop(Notice.FIRST_RUNS);
            }
        }
    }

    /**
     * Stop the time when the bank starts to wait, soon stops to, or closes the resorts. The report of the winter is
     * more important than a warning, but not than the end.
     */
    private void followBank()
    {
        final Solvency bank = getTreasury().getSolvency();
        final boolean told = bank.follow(date, getTreasury().getCash(), calendar.winter());
        if (bank.isBankrupt())
        {
            stop(Notice.BANKRUPT);
        }
        else if (told && !paused)
        {
            stop(Notice.DEBT);
        }
    }

    /**
     * Go on with what happens, once the weather of the day is known.
     */
    private void happen()
    {
        if (calendar.winter().contains(date))
        {
            // What can happen depends on what would be open today.
            resorts.forEach(ResortDays::open);
        }
        final boolean automatic = resorts.stream()
                                     .allMatch(resort -> resort.getOperation()
                                                               .getOrders()
                                                               .isAutomatic(Automation.EVENTS));
        if (events.pass(date.number()) && (flying || !automatic) && !paused)
        {
            stop(Notice.EVENT);
        }
    }

    /**
     * Get what happens.
     * 
     * @return The events.
     */
    Events getEvents()
    {
        return events;
    }

    /**
     * Get the people who can be hired for the winter, or for the coming one.
     * 
     * @return The part of the people wanted who come at the usual pay, over 1 when there are more than wanted.
     */
    double getWorkers()
    {
        return labor.getWorkers(date);
    }

    /**
     * Get the calendar.
     * 
     * @return The calendar.
     */
    Calendar getCalendar()
    {
        return calendar;
    }

    /**
     * Send the visitors on what is open.
     * 
     * @param open The resorts, which know the ones linked to them.
     */
    private static void ski(List<ResortDays> open)
    {
        open.forEach(ResortDays::ski);
        open.forEach(resort -> resort.getVisitors().judge());
    }

    /**
     * Tell each resort which ones its skiers can reach today: all the cable cars leave from the first one.
     * 
     * @param open The resorts, the first one of the map first.
     */
    private static void link(List<ResortDays> open)
    {
        final Map<ResortDays, Double> linked = new LinkedHashMap<>();
        for (int i = 1; i < open.size(); i++)
        {
            final ResortLink cable = open.get(i).getLink();
            cable.update();
            if (cable.isRunning())
            {
                linked.put(open.get(i), Double.valueOf(cable.getPlan().type().getFigures().capacity()));
            }
        }
        open.get(0).setBeside(linked);
        for (int i = 1; i < open.size(); i++)
        {
            final ResortDays resort = open.get(i);
            final Map<ResortDays, Double> others = new LinkedHashMap<>();
            final Double own = linked.get(resort);
            if (own != null)
            {
                others.put(open.get(0), own);
                linked.forEach((other, capacity) ->
                {
                    if (other != resort)
                    {
                        others.put(other, Double.valueOf(Math.min(own.doubleValue(), capacity.doubleValue())));
                    }
                });
            }
            resort.setBeside(others);
        }
    }
}
