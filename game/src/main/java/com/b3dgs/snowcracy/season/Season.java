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

import java.util.List;

import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Pace;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.maintenance.Breakdown;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.snowmaking.Snowmaking;
import com.b3dgs.snowcracy.terrain.SnowDepths;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.visitors.Offer;
import com.b3dgs.snowcracy.visitors.Party;
import com.b3dgs.snowcracy.visitors.Visitors;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;
import com.b3dgs.snowcracy.weather.WeatherSource;

/**
 * Lets the days pass on an area. The time is stopped at the start, and stops by itself when a winter starts or ends. It
 * runs fast when there is nothing to do.
 */
public final class Season // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** The name of the date in a saved game. */
    private static final String DATE_KEY = "date";
    /** The name of the share of the day that passed in a saved game. */
    private static final String PASSED_KEY = "passed";
    /** The name of the rhythm in a saved game. */
    private static final String RHYTHM_KEY = "rhythm";
    /** The name of the speed in a saved game. */
    private static final String SPEED_KEY = "speed";
    /** The name of the news in a saved game. */
    private static final String NOTICE_KEY = "notice";
    /** The name of the report of the winter in a saved game. */
    private static final String REPORT_KEY = "report";
    /** The name of what is built in a saved game. */
    private static final String WORKS_KEY = "works";
    /** The name of the weather in a saved game. */
    private static final String WEATHER_KEY = "weather";
    /** The name of the snow in a saved game. */
    private static final String SNOW_KEY = "snow";
    /** The name of the snow made in a saved game. */
    private static final String SNOWMAKING_KEY = "snowmaking";
    /** The name of the money in a saved game. */
    private static final String BUDGET_KEY = "budget";
    /** The name of the state of the lifts. */
    private static final String MAINTENANCE_KEY = "maintenance";
    /** The name of the orders. */
    private static final String ORDERS_KEY = "orders";
    /** The name of the town in a saved game. */
    private static final String TOWN_KEY = "town";
    /** The name of the visitors in a saved game. */
    private static final String VISITORS_KEY = "visitors";

    /** The days of weather before the first one of the game: the first snow is already there. */
    private static final int BEFORE = 75;

    /** The ground. */
    private final Terrain terrain;
    /** What the player plans. */
    private final ResortEditor editor;
    /** What the days follow. */
    private final SeasonRules rules;
    /** The calendar. */
    private final Calendar calendar;
    /** The weather. */
    private final WeatherSource weather;
    /** The snow. */
    private final Snowpack snowpack;
    /** The snow made by the cannons. */
    private final Snowmaking snowmaking;
    /** What is built. */
    private final Works works = new Works();
    /** The state of the lifts. */
    private final Maintenance maintenance;
    /** What is open. */
    private final Operation operation;
    /** The money. */
    private final Budget budget;
    /** The town. */
    private final TownEditor town;
    /** The visitors. */
    private final Visitors visitors;
    /** The current day. */
    private GameDate date;
    /** The part of the day that passed, from 0 to 1. */
    private double passed;
    /** Whether the time is stopped. */
    private boolean paused = true;
    /** What the player lives. */
    private Rhythm rhythm = Rhythm.SEASON;
    /** The index of the speed. */
    private int speed;
    /** Whether the lifts were closed for the night at the last step. */
    private boolean night;
    /** Whether midnight was passed at the last step. */
    private boolean late;
    /** Whether the time runs fast, with nothing to do. */
    private boolean quiet;
    /** Why the time stopped by itself, <code>null</code> once it runs again. */
    private Notice notice = Notice.START;
    /** The report of the current winter or of the last one. */
    private WinterReport report;
    /** Counts what the player sees change. */
    private int revision;

    /**
     * Create the days of an area, from the first one of the calendar.
     * 
     * @param rules What the days follow.
     * @param terrain The ground.
     * @param editor What the player plans.
     * @param development How much of a whole resort is on it, already built, from 0 to 1.
     */
    public Season(SeasonRules rules, Terrain terrain, ResortEditor editor, double development)
    {
        super();
        this.terrain = terrain;
        this.editor = editor;
        this.rules = rules;
        calendar = rules.calendar();
        snowmaking = rules.snowmaking().create(terrain);
        maintenance = new Maintenance(rules.maintenance(),
                                      terrain.getSettings().seed(),
                                      calendar.winter().getLength());
        operation = new Operation(terrain, rules.operation(), works, snowmaking, maintenance);
        visitors = rules.visitors().create(terrain);
        budget = rules.prices().create(works, development);
        editor.setPurse(budget::isAffordable);
        town = new TownEditor(terrain.getSettings().seed(), rules.town(), development);
        town.setPurse(cost -> budget.isPayable(editor.getResort(), cost));
        budget.setOverhauls(this::getOverhaulCost);
        budget.setTown(new TownBooks(town, visitors));
        report = new WinterReport(visitors.getAttendance());
        snowpack = new Snowpack(terrain.getBase(), terrain.getSettings().maxHeight());
        // One year later, so that there are days before the first one.
        final int before = calendar.start().number() + GameDate.YEAR - BEFORE;
        weather = new WeatherSource(rules.climate(), terrain.getSettings().seed(), new GameDate(before));
        for (int i = 0; i < BEFORE; i++)
        {
            snowpack.update(weather.get(0));
            weather.advance();
        }
        date = calendar.start();
        if (development > 0)
        {
            works.build(editor.getResort());
            maintenance.age(editor.getResort());
        }
        refresh();
    }

    /**
     * Let the time pass.
     * 
     * @param seconds The time of the player, in seconds.
     * @param busy Whether the player is placing something: the time then never runs fast by itself.
     */
    public void update(double seconds, boolean busy)
    {
        if (paused)
        {
            return;
        }
        // The player who lives a day wants to see it, even when nothing is open.
        setQuiet(rhythm == Rhythm.SEASON && !busy && isCalm());
        final Pace pace = calendar.pace();
        passed += seconds * (quiet ? pace.getQuietDays(speed) : pace.getDays(rhythm, speed));
        while (passed >= 1 && !paused)
        {
            passed -= 1;
            pass();
        }
        if (rhythm == Rhythm.DAY && (night != isNight() || late != isLate()))
        {
            night = isNight();
            late = isLate();
            revision++;
        }
    }

    /**
     * Write the days for a saved game. The resort is written apart, by its editor.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        final Resort resort = editor.getResort();
        file.put(DATE_KEY, date.number());
        file.put(PASSED_KEY, passed);
        file.put(RHYTHM_KEY, rhythm);
        file.put(SPEED_KEY, speed);
        if (notice != null)
        {
            file.put(NOTICE_KEY, notice);
        }
        file.putPart(REPORT_KEY, report::write);
        file.putPart(WORKS_KEY, part -> works.write(resort, part));
        file.putPart(MAINTENANCE_KEY, part -> maintenance.write(resort, part));
        file.putPart(ORDERS_KEY, part -> operation.getOrders().write(resort, part));
        file.putPart(WEATHER_KEY, weather::write);
        file.putPart(SNOW_KEY, snowpack::write);
        file.putPart(SNOWMAKING_KEY, part -> snowmaking.write(resort, part));
        file.putPart(BUDGET_KEY, budget::write);
        file.putPart(TOWN_KEY, town::write);
        file.putPart(VISITORS_KEY, visitors::write);
    }

    /**
     * Read the days again from a saved game, with the time stopped. The resort has to be read before, by its editor.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit the area.
     * @throws IndexOutOfBoundsException If it does not fit the resort.
     */
    public void read(StateReader file)
    {
        final Resort resort = editor.getResort();
        date = new GameDate(file.getInt(DATE_KEY, date.number()));
        passed = Maths.clamp(file.getDouble(PASSED_KEY, 0), 0, 1);
        rhythm = file.getEnum(RHYTHM_KEY, Rhythm.SEASON);
        speed = Maths.clamp(file.getInt(SPEED_KEY, 0), 0, Pace.getCount(rhythm) - 1);
        notice = file.has(NOTICE_KEY) ? file.getEnum(NOTICE_KEY, Notice.START) : null;
        paused = true;
        quiet = false;
        works.read(resort, file.getPart(WORKS_KEY));
        maintenance.read(resort, file.getPart(MAINTENANCE_KEY));
        operation.getOrders().read(resort, file.getPart(ORDERS_KEY));
        weather.read(file.getPart(WEATHER_KEY));
        snowpack.read(file.getPart(SNOW_KEY));
        snowmaking.read(resort, file.getPart(SNOWMAKING_KEY));
        budget.read(file.getPart(BUDGET_KEY));
        if (file.has(TOWN_KEY))
        {
            town.read(file.getPart(TOWN_KEY));
        }
        else
        {
            // A game saved before the town could be changed: its visitors need a town.
            town.found(works.isEmpty() ? 0 : 1);
        }
        visitors.read(file.getPart(VISITORS_KEY));
        report = new WinterReport(visitors.getAttendance());
        report.read(file.getPart(REPORT_KEY));
        refresh();
    }

    /**
     * Check if the time went on since the first day.
     * 
     * @return <code>true</code> if it did.
     */
    public boolean isStarted()
    {
        return getTime() > calendar.start().number();
    }

    /**
     * Take a change of the plan.
     */
    public void refresh()
    {
        open();
        visitors.setAmenities(town.getAmenities());
        ski();
        revision++;
    }

    /**
     * Give something the game does by itself to the player, or back to the game.
     * 
     * @param automation What is done.
     */
    public void toggle(Automation automation)
    {
        operation.getOrders().toggle(automation);
        if (automation == Automation.PRICE && !operation.getOrders().isAutomatic(automation))
        {
            budget.startFare(operation, editor.getResort());
        }
        refresh();
    }

    /**
     * Stop the time, or let it run again.
     */
    public void togglePause()
    {
        setPaused(!paused);
    }

    /**
     * Live the season or the day, from its first speed. The time stays stopped if it was.
     * 
     * @param next What the player lives.
     */
    public void setRhythm(Rhythm next)
    {
        if (rhythm != next)
        {
            rhythm = next;
            speed = 0;
            quiet = false;
            revision++;
        }
    }

    /**
     * Get what the player lives.
     * 
     * @return The rhythm.
     */
    public Rhythm getRhythm()
    {
        return rhythm;
    }

    /**
     * Let the time run at a speed.
     * 
     * @param index The index of the speed, brought back in the ones of the rhythm.
     */
    public void setSpeed(int index)
    {
        speed = Maths.clamp(index, 0, Pace.getCount(rhythm) - 1);
        setPaused(false);
    }

    /**
     * Get the speed.
     * 
     * @return The index of the speed.
     */
    public int getSpeed()
    {
        return speed;
    }

    /**
     * Tell whether the time is stopped.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isPaused()
    {
        return paused;
    }

    /**
     * Tell whether the time runs fast by itself, with nothing to do.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isQuiet()
    {
        return quiet && !paused;
    }

    /**
     * Get why the time stopped by itself.
     * 
     * @return The reason, <code>null</code> once it runs again.
     */
    public Notice getNotice()
    {
        return notice;
    }

    /**
     * Get the report of the current winter, or of the last one.
     * 
     * @return The report.
     */
    public WinterReport getReport()
    {
        return report;
    }

    /**
     * Get the current day.
     * 
     * @return The day.
     */
    public GameDate getDate()
    {
        return date;
    }

    /**
     * Get the day the clock is in: the next one after midnight, while the weather and the visitors stay the ones of
     * the current day until the morning.
     * 
     * @return The day.
     */
    public GameDate getClockDate()
    {
        return isLate() ? date.plus(1) : date;
    }

    /**
     * Get the minute the clock shows. When the days fly by only the hours can be read.
     * 
     * @return The minutes since midnight.
     */
    public int getMinute()
    {
        final int minute = DayHours.getMinute(getTime());
        return paused || rhythm == Rhythm.DAY ? minute : minute - minute % DayHours.MINUTES;
    }

    /**
     * Tell whether the lifts are closed until the morning. It is only so while the player lives the day.
     * 
     * @return <code>true</code> if they are.
     */
    public boolean isNight()
    {
        return rhythm == Rhythm.DAY
               && DayHours.getTime(getTime()) - date.number() >= calendar.closing() / DayHours.HOURS;
    }

    /**
     * Get the time.
     * 
     * @return The days since the first one of the first year, with what is passed of this one.
     */
    public double getTime()
    {
        return date.number() + passed;
    }

    /**
     * Get what the days follow.
     * 
     * @return The rules, with the difficulty the player chose.
     */
    public SeasonRules getRules()
    {
        return rules;
    }

    /**
     * Get the calendar.
     * 
     * @return The calendar.
     */
    public Calendar getCalendar()
    {
        return calendar;
    }

    /**
     * Get the weather of the current day or of one of the next ones.
     * 
     * @param ahead The days after the current one, from 0 to {@link WeatherSource#FORECAST}.
     * @return The weather.
     */
    public Weather getWeather(int ahead)
    {
        return weather.get(ahead);
    }

    /**
     * Get the snow.
     * 
     * @return The snow.
     */
    public Snowpack getSnowpack()
    {
        return snowpack;
    }

    /**
     * Get the snow of the day as the map shows it.
     * 
     * @return The snow.
     */
    public SnowDepths getSnow()
    {
        return snowpack.getDepths();
    }

    /**
     * Get the visitors.
     * 
     * @return The visitors.
     */
    public Visitors getVisitors()
    {
        return visitors;
    }

    /**
     * Get the town.
     * 
     * @return The town, which the player changes: the days have to be {@link #refresh refreshed} after a change.
     */
    public TownEditor getTownEditor()
    {
        return town;
    }

    /**
     * Tell whether what is built can be removed.
     * 
     * @return <code>true</code> in the works season.
     */
    public boolean isWorksSeason()
    {
        return calendar.works().contains(date);
    }

    /**
     * Get the money.
     * 
     * @return The budget.
     */
    public Budget getBudget()
    {
        return budget;
    }

    /**
     * Get what is open.
     * 
     * @return The operation.
     */
    public Operation getOperation()
    {
        return operation;
    }

    /**
     * Tell whether the lifts may run.
     * 
     * @return <code>true</code> in winter.
     */
    public boolean isWinter()
    {
        return calendar.winter().contains(date);
    }

    /**
     * Tell whether a lift may be removed: one that is built waits for the works.
     * 
     * @param index The index of the lift.
     * @return <code>true</code> if it may.
     */
    public boolean isLiftRemovable(int index)
    {
        final Resort resort = editor.getResort();
        return calendar.works().contains(date) || !works.isBuilt(resort, resort.lifts().get(index));
    }

    /**
     * Tell whether snow cannons can be removed or replaced: in the works season, or as long as they are only planned.
     * 
     * @param index The index of the cannons.
     * @return <code>true</code> if they can.
     */
    public boolean isCannonRemovable(int index)
    {
        return calendar.works().contains(date) || !works.isBuilt(editor.getResort().cannons().get(index));
    }

    /**
     * Get the least snow under snow cannons, fallen and made.
     * 
     * @param index The index of the cannons.
     * @return The depth, in centimeters.
     */
    public double getCannonDepth(int index)
    {
        return snowmaking.getDepth(editor.getResort().cannons().get(index), snowpack);
    }

    /**
     * Get the snow made by the cannons.
     * 
     * @return The snow making.
     */
    public Snowmaking getSnowmaking()
    {
        return snowmaking;
    }

    /**
     * Get the day for the cannons.
     * 
     * @return The day.
     */
    private Snowmaking.Day getDay()
    {
        return Snowmaking.Day.of(date, weather.get(0), snowpack);
    }

    /**
     * Tell whether a run may be removed: one that is built waits for the works.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if it may.
     */
    public boolean isRunRemovable(int index)
    {
        return calendar.works().contains(date) || !works.isBuilt(editor.getResort().runs().get(index));
    }

    /**
     * Get the place where the snow of the town is measured.
     * 
     * @return The place.
     */
    public Site getTown()
    {
        return Site.of(editor.getResort().stations().get(0), terrain);
    }

    /**
     * Get the place where the snow of the top is measured: the highest station, or the summit without any lift.
     * 
     * @return The place.
     */
    public Site getTop()
    {
        final Resort resort = editor.getResort();
        if (resort.lifts().isEmpty())
        {
            return new Site(terrain.getBase() + terrain.getRise(), terrain.getSettings().exposure());
        }
        Station top = resort.stations().get(0);
        for (final Station station : resort.stations())
        {
            if (station.altitude() > top.altitude())
            {
                top = station;
            }
        }
        return Site.of(top, terrain);
    }

    /**
     * Get the count of what the player saw change, to show it again only then.
     * 
     * @return The count.
     */
    public int getRevision()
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
        paused = stopped;
        if (!stopped)
        {
            notice = null;
        }
        revision++;
    }

    /**
     * Let the time run fast or not.
     * 
     * @param fast Whether it runs fast.
     */
    private void setQuiet(boolean fast)
    {
        if (quiet != fast)
        {
            quiet = fast;
            revision++;
        }
    }

    /**
     * Tell whether there is nothing to do: no run is open, and no snow comes in the winter.
     * 
     * @return <code>true</code> if there is nothing.
     */
    private boolean isCalm()
    {
        final boolean waiting = isWinter() && !works.isEmpty()
                                && (weather.get(0).sky().isWet() || weather.get(1).sky().isWet());
        return operation.countRuns() == 0 && !waiting;
    }

    /**
     * Open and close the lifts and runs, and let the snow cannons work.
     */
    private void open()
    {
        operation.update(editor.getResort(), isWinter(), weather.get(0), snowpack);
        snowmaking.plan(editor.getResort().cannons(), works::isBuilt, getDay());
    }

    /**
     * Send the visitors on what is open.
     */
    private void ski()
    {
        visitors.ski(editor.getResort(),
                     operation,
                     weather.get(0),
                     snowpack,
                     Offer.of(operation, budget.getDearness(operation, editor.getResort())));
    }

    /**
     * Go to the next day.
     */
    private void pass()
    {
        wear();
        // Those who go home tonight pay this day too.
        final List<Party> parties = List.copyOf(visitors.getParties());
        if (isWinter())
        {
            visitors.end(date);
        }
        final double water = snowmaking.getWater();
        final double energy = snowmaking.getEnergy();
        snowpack.update(weather.get(0));
        snowmaking.pass(editor.getResort().cannons(), works::isBuilt, getDay());
        budget.pass(editor.getResort(),
                    operation,
                    parties,
                    snowmaking.getWater() - water,
                    snowmaking.getEnergy() - energy);
        weather.advance();
        date = date.plus(1);
        if (calendar.winter().isStart(date))
        {
            build();
            editor.settle();
            town.build();
            visitors.setAmenities(town.getAmenities());
            visitors.start();
            report = new WinterReport(visitors.getAttendance());
            stop(Notice.WINTER_STARTS);
        }
        else if (calendar.winter().isOver(date))
        {
            endWinter();
        }
        open();
        breakDown();
        if (isWinter())
        {
            final boolean holidays = calendar.getHoliday(date) != null;
            visitors.come(editor.getResort(),
                          operation,
                          date,
                          holidays,
                          weather.get(0),
                          budget.getDearness(operation, editor.getResort()));
        }
        ski();
        revision++;
        if (isWinter())
        {
            final Site low = getTown();
            final Site top = getTop();
            report.add(operation.countRuns() > 0,
                       snowpack.getDepth(low.altitude(), low.exposure()),
                       snowpack.getDepth(top.altitude(), top.exposure()));
        }
    }

    /**
     * Wear the lifts that ran on the day that ends.
     */
    private void wear()
    {
        if (!operation.isOf(editor.getResort()))
        {
            // The plan changed on this very step.
            refresh();
        }
        maintenance.pass(editor.getResort(),
                         lift -> operation.getLift(lift) == Status.OPEN,
                         visitors.getTraffic()::getUse);
    }

    /**
     * Do what was planned, when the winter starts.
     */
    private void build()
    {
        final Resort resort = editor.getResort();
        budget.build(resort);
        maintenance.build(resort, lift -> works.isBuilt(resort, lift) && !operation.isOverhauled(resort, lift));
        operation.getOrders().endOverhauls();
        works.build(resort);
    }

    /**
     * Let lifts break down, among those that would run on this day, and close what depends on them.
     */
    private void breakDown()
    {
        final Resort resort = editor.getResort();
        final List<Breakdown> breakdowns = maintenance.breakDown(resort,
                                                                 date.number(),
                                                                 lift -> operation.getLift(lift) == Status.OPEN);
        if (!breakdowns.isEmpty())
        {
            breakdowns.forEach(breakdown -> budget.repair(rules.prices().getRepairCost(breakdown)));
            open();
        }
        if (isWinter())
        {
            final long stopped = resort.lifts()
                                       .stream()
                                       .filter(lift -> maintenance.getRepair(resort, lift) > 0)
                                       .count();
            report.addRepairs(breakdowns.size(), (int) stopped);
        }
    }

    /**
     * Get what the overhauls planned cost.
     * 
     * @param resort The resort.
     * @return The cost, in Flakes.
     */
    private long getOverhaulCost(Resort resort)
    {
        long cost = 0;
        for (final Lift lift : resort.lifts())
        {
            cost += operation.isOverhauled(resort, lift) ? rules.prices().getOverhaulCost(lift) : 0;
        }
        return cost;
    }

    /**
     * Send the visitors home and count the winter.
     */
    private void endWinter()
    {
        report.setSnowmaking(snowmaking.getWater(), snowmaking.getEnergy());
        snowmaking.report();
        visitors.leave();
        budget.close();
        report.setAccounts(budget.getLast());
        stop(Notice.WINTER_ENDS);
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
    }
}
