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

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.evening.Evening;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.goals.Goals;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Shift;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.snowmaking.Snowmaking;
import com.b3dgs.snowcracy.staff.Staff;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.visitors.Visitors;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;
import com.b3dgs.snowcracy.weather.WeatherSource;

/**
 * Lets the days pass on a resort of the player. The time is stopped at the start, and stops by itself when a winter
 * starts or ends. It runs fast when there is nothing to do. The resorts of the player share the time, the weather, the
 * snow and the money.
 */
public final class Season // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** What the days follow. */
    private final SeasonRules rules;
    /** What the resorts of the player share: the days, the weather and the snow. */
    private final Country country;
    /** What the days change in the resort. */
    private final ResortDays days;

    /**
     * Create the days of the area of the player, from the first one of the calendar.
     * 
     * @param rules What the days follow.
     * @param terrain The ground.
     * @param editor What the player plans.
     * @param development How much of a whole resort is on it, already built, from 0 to 1.
     */
    public Season(SeasonRules rules, Terrain terrain, ResortEditor editor, double development)
    {
        super();
        this.rules = rules;
        country = new Country(rules, terrain);
        days = new ResortDays(rules, terrain, editor, development, country, null);
        country.add(days);
        country.startGoals();
        days.refresh();
    }

    /**
     * Create the days of a resort.
     * 
     * @param rules What the days follow.
     * @param country What it shares with the other resorts of the player.
     * @param days What the days change in the resort.
     */
    private Season(SeasonRules rules, Country country, ResortDays days)
    {
        super();
        this.rules = rules;
        this.country = country;
        this.days = days;
    }

    /**
     * Prepare the days of another resort, which is not one of the player yet: nothing happens in it before it
     * {@link #join joins}.
     * 
     * @param ground The ground of the resort.
     * @param plan What is built, which the player changes later.
     * @param development How much of a whole resort it is, from 0 to 1.
     * @return The days of the resort.
     */
    public Season prepare(Terrain ground, ResortEditor plan, double development)
    {
        final ResortDays other = new ResortDays(rules, ground, plan, development, country, getBudget());
        other.setLink(new ResortLink(days, other));
        return new Season(rules, country, other);
    }

    /**
     * Get the cable car to the first resort.
     * 
     * @return The cable car, planned or not, <code>null</code> in the first resort.
     */
    public ResortLink getLink()
    {
        return days.getLink();
    }

    /**
     * Get the money that is not set aside for what is planned.
     * 
     * @return The money, in Flakes, negative if more is planned.
     */
    public long getFree()
    {
        return days.getFree();
    }

    /**
     * Buy a resort: from now on it lives with this one, with the same money, the same days and the same weather.
     * 
     * @param other The resort, prepared by this one.
     * @return <code>true</code> if it was bought, <code>false</code> if there is not enough money.
     */
    public boolean buy(Season other)
    {
        final boolean bought = !isOwned(other) && getBudget().buy(other.getBudget());
        if (bought)
        {
            join(other);
        }
        return bought;
    }

    /**
     * Merge with a resort: it joins without being paid, and its owners keep a share of what it earns.
     * 
     * @param other The resort, prepared by this one.
     * @return <code>true</code> if it was merged, <code>false</code> if the reputation of this one is too low.
     */
    public boolean merge(Season other)
    {
        final double least = rules.prices().budget().merger().reputation();
        final boolean merged = !getBudget().isLost() && !isOwned(other) && getVisitors().getFame() >= least;
        if (merged)
        {
            other.getBudget().merge();
            join(other);
        }
        return merged;
    }

    /**
     * Tell whether a resort is one of the player.
     * 
     * @param other The resort.
     * @return <code>true</code> if it is.
     */
    public boolean isOwned(Season other)
    {
        return country.isOwned(other.days);
    }

    /**
     * Add a resort to those of the player.
     * 
     * @param other The resort, prepared by this one.
     */
    public void join(Season other)
    {
        country.add(other.days);
        getBudget().join(other.getBudget());
        other.refresh();
    }

    /**
     * Let the time pass.
     * 
     * @param seconds The time of the player, in seconds.
     * @param busy Whether the player is placing something: the time then never runs fast by itself.
     */
    public void update(double seconds, boolean busy)
    {
        country.update(seconds, busy, getEvening());
    }

    /**
     * Write the days for a saved game. The resort is written apart, by its editor.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        days.write(file);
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
        days.read(file);
    }

    /**
     * Take a change of the plan.
     */
    public void refresh()
    {
        days.refresh();
    }

    /**
     * Give something the game does by itself to the player, or back to the game.
     * 
     * @param automation What is done.
     */
    public void toggle(Automation automation)
    {
        days.toggle(automation);
    }

    /**
     * Stop the time, or let it run again.
     */
    public void togglePause()
    {
        country.togglePause();
    }

    /**
     * Let the time run at a speed.
     * 
     * @param index The index of the speed, brought back in the ones there are.
     */
    public void setSpeed(int index)
    {
        country.setSpeed(index);
    }

    /**
     * Get the speed.
     * 
     * @return The index of the speed.
     */
    public int getSpeed()
    {
        return country.getSpeed();
    }

    /**
     * Tell whether the time is stopped.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isPaused()
    {
        return country.isPaused();
    }

    /**
     * Tell whether the days fly by, too fast to live their hours. They do not while the player places something, nor
     * while an evening is shown.
     * 
     * @return <code>true</code> if they do.
     */
    public boolean isFlying()
    {
        return country.isFlying();
    }

    /**
     * Get how fast people are seen moving, which follows the speed of the clock.
     * 
     * @return How many times faster than at the normal speed, 0 when the days fly by.
     */
    public double getHaste()
    {
        return country.getHaste();
    }

    /**
     * Get why the time stopped by itself.
     * 
     * @return The reason, <code>null</code> once it runs again.
     */
    public Notice getNotice()
    {
        return country.getNotice();
    }

    /**
     * Get what happens to the resorts of the player. After an answer, {@link #refresh()} lets the lifts, the runs and
     * the visitors follow at once.
     * 
     * @return The events.
     */
    public Events getEvents()
    {
        return country.getEvents();
    }

    /**
     * Get what the resorts of the player achieved.
     * 
     * @return The goals.
     */
    public Goals getGoals()
    {
        return country.getGoals();
    }

    /**
     * Get the report of the current winter, or of the last one.
     * 
     * @return The report.
     */
    public WinterReport getReport()
    {
        return days.getReport();
    }

    /**
     * Get the current day.
     * 
     * @return The day.
     */
    public GameDate getDate()
    {
        return country.getDate();
    }

    /**
     * Get the day the clock is in: the next one after midnight, while the weather and the visitors stay the ones of
     * the current day until the morning.
     * 
     * @return The day.
     */
    public GameDate getClockDate()
    {
        return country.getClockDate();
    }

    /**
     * Get the evening of the day.
     * 
     * @return What is planned for it.
     */
    public Evening getEvening()
    {
        return days.getEvening();
    }

    /**
     * Get the minute the clock shows.
     * 
     * @return The minutes since midnight, under 0 while the days fly by.
     */
    public int getMinute()
    {
        return country.getMinute();
    }

    /**
     * Tell whether the lifts are closed until the morning. When the days fly by, the hours are not lived.
     * 
     * @return <code>true</code> if they are.
     */
    public boolean isNight()
    {
        return country.isNight();
    }

    /**
     * Tell whether the last skiers are down too, some time after the lifts close.
     * 
     * @return <code>true</code> if nobody is left on the runs.
     */
    public boolean isDeserted()
    {
        return country.isDeserted();
    }

    /**
     * Get the time.
     * 
     * @return The days since the first one of the first year, with what is passed of this one.
     */
    public double getTime()
    {
        return country.getTime();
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
     * Get the weather of the current day or of one of the next ones.
     * 
     * @param ahead The days after the current one, from 0 to {@link WeatherSource#FORECAST}.
     * @return The weather.
     */
    public Weather getWeather(int ahead)
    {
        return country.getWeather(ahead);
    }

    /**
     * Get the snow.
     * 
     * @return The snow.
     */
    public Snowpack getSnowpack()
    {
        return country.getSnowpack();
    }

    /**
     * Get the snow of the current day, hour by hour.
     * 
     * @return The snow.
     */
    public SnowDay getSnowDay()
    {
        return days.getSnowDay();
    }

    /**
     * Get the visitors.
     * 
     * @return The visitors.
     */
    public Visitors getVisitors()
    {
        return days.getVisitors();
    }

    /**
     * Get the snow groomers. After one is bought or sold, {@link #refresh()} lets the people follow at once.
     * 
     * @return The groomers.
     */
    public Fleet getFleet()
    {
        return days.getFleet();
    }

    /**
     * Get what the groomers do in the night after the current day.
     * 
     * @return What each groomer that goes out does, none out of the winter.
     */
    public List<Shift> getShifts()
    {
        return days.getShifts();
    }

    /**
     * Get the town.
     * 
     * @return The town, which the player changes: the days have to be {@link #refresh refreshed} after a change.
     */
    public TownEditor getTownEditor()
    {
        return days.getTownEditor();
    }

    /**
     * Get the snowpark.
     * 
     * @return Its plan and its day.
     */
    public SnowparkDays getPark()
    {
        return days.getPark();
    }

    /**
     * Get the cross-country ski trails.
     * 
     * @return Their days.
     */
    public NordicDays getNordic()
    {
        return days.getNordic();
    }

    /**
     * Get how the visitors reach the resort.
     * 
     * @return The road, the car parks away from the town and the shuttles.
     */
    public RoadAccess getRoad()
    {
        return days.getRoad();
    }

    /**
     * Get the people hired.
     * 
     * @return The people hired for the winter.
     */
    public Staff getStaff()
    {
        return days.getStaff();
    }

    /**
     * Get the money.
     * 
     * @return The budget.
     */
    public Budget getBudget()
    {
        return days.getBudget();
    }

    /**
     * Get what is open.
     * 
     * @return The operation.
     */
    public Operation getOperation()
    {
        return days.getOperation();
    }

    /**
     * Tell whether the lifts may run.
     * 
     * @return <code>true</code> in winter.
     */
    public boolean isWinter()
    {
        return rules.calendar().winter().contains(getDate());
    }

    /**
     * Tell whether a lift may be removed: one that is built waits for the works.
     * 
     * @param index The index of the lift.
     * @return <code>true</code> if it may.
     */
    public boolean isLiftRemovable(int index)
    {
        return days.isLiftRemovable(index);
    }

    /**
     * Get the snow made by the cannons.
     * 
     * @return The snow making.
     */
    public Snowmaking getSnowmaking()
    {
        return days.getSnowmaking();
    }

    /**
     * Tell whether a run may be removed: one that is built waits for the works.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if it may.
     */
    public boolean isRunRemovable(int index)
    {
        return days.isRunRemovable(index);
    }

    /**
     * Get the place where the snow of the town is measured.
     * 
     * @return The place.
     */
    public Site getTown()
    {
        return days.getTown();
    }

    /**
     * Get the place where the snow of the top is measured: the highest station, or the summit without any lift.
     * 
     * @return The place.
     */
    public Site getTop()
    {
        return days.getTop();
    }

    /**
     * Get the count of what the player saw change, to show it again only then.
     * 
     * @return The count.
     */
    public int getRevision()
    {
        return country.getRevision();
    }
}
