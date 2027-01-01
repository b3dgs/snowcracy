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

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.ToIntFunction;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.economy.Ledger;
import com.b3dgs.snowcracy.goals.Goal;
import com.b3dgs.snowcracy.goals.GoalRules;
import com.b3dgs.snowcracy.goals.Goals;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.town.Amenities;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.visitors.Attendance;

/**
 * Measures the goals in the resorts of the player, all together.
 */
final class ResortRecord
{
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;
    /** The percents of a whole. */
    private static final double PERCENT = 100;
    /** A million. */
    private static final double MILLION = 1_000_000;

    /** The days. */
    private final Country country;
    /** The resorts, the first one first. */
    private final List<ResortDays> resorts;
    /** The visitors a winter needs for their opinion to count. */
    private final double people;
    /** What is achieved. */
    private final Goals goals;
    /** How each goal is measured. */
    private final Map<Goal, DoubleSupplier> measures = new EnumMap<>(Goal.class);

    /**
     * Create the measures.
     * 
     * @param country The days.
     * @param resorts The resorts of the player, which can grow.
     * @param rules The goals of the game.
     */
    ResortRecord(Country country, List<ResortDays> resorts, GoalRules rules)
    {
        super();
        this.country = country;
        this.resorts = resorts;
        people = rules.people();
        goals = new Goals(rules);
        measures.put(Goal.RUNS, this::getRuns);
        measures.put(Goal.DROP, this::getDrop);
        measures.put(Goal.COLORS, this::countColors);
        measures.put(Goal.TYPES, this::countTypes);
        measures.put(Goal.VISITORS, () -> sum(resort -> getAttendance(resort).getPeople()));
        measures.put(Goal.CROWD, this::countCrowd);
        measures.put(Goal.SATISFACTION, this::getSatisfaction);
        measures.put(Goal.SEASON, this::getOpenDays);
        measures.put(Goal.PROFIT, this::getProfit);
        measures.put(Goal.BEDS, () -> sum(resort -> getAmenities(resort).getCapacity(Service.BEDS)));
        measures.put(Goal.RESORTS, resorts::size);
        measures.put(Goal.WINTERS, this::getWinters);
    }

    /**
     * Take what the resorts have at the start as achieved.
     */
    void start()
    {
        goals.start(this::measure);
    }

    /**
     * Follow what the resorts have today.
     */
    void follow()
    {
        goals.follow(this::measure, country.getDate().number());
    }

    /**
     * Get what is achieved.
     * 
     * @return The goals.
     */
    Goals getGoals()
    {
        return goals;
    }

    /**
     * Measure a goal today.
     * 
     * @param goal The goal.
     * @return What the resorts have.
     */
    private double measure(Goal goal)
    {
        return measures.get(goal).getAsDouble();
    }

    /**
     * Get the winters lived, once the last one is over.
     * 
     * @return Their number.
     */
    private int getWinters()
    {
        return isOver() ? country.getDate().getYear() - getStart().getYear() : 0;
    }

    /**
     * Get the first day of the game.
     * 
     * @return The day.
     */
    private GameDate getStart()
    {
        return country.getCalendar().start();
    }

    /**
     * Tell whether a winter just ended.
     * 
     * @return <code>true</code> on the day after it.
     */
    private boolean isOver()
    {
        return country.getCalendar().winter().isOver(country.getDate());
    }

    /**
     * Get the visitors of the winter of a resort.
     * 
     * @param resort The resort.
     * @return The visitors.
     */
    private static Attendance getAttendance(ResortDays resort)
    {
        return resort.getReport().getAttendance();
    }

    /**
     * Get what the town of a resort offers.
     * 
     * @param resort The resort.
     * @return What it offers.
     */
    private static Amenities getAmenities(ResortDays resort)
    {
        return resort.getTownEditor().getAmenities();
    }

    /**
     * Add up a figure of the resorts.
     * 
     * @param figure The figure of each one.
     * @return The sum.
     */
    private int sum(ToIntFunction<ResortDays> figure)
    {
        return resorts.stream().mapToInt(figure).sum();
    }

    /**
     * Get the days with open lifts of the winter, in the best resort.
     * 
     * @return The days.
     */
    private int getOpenDays()
    {
        return resorts.stream().mapToInt(resort -> resort.getReport().getOpenDays()).max().orElse(0);
    }

    /**
     * Get the length of the runs that are built.
     * 
     * @return The length, in kilometers.
     */
    private double getRuns()
    {
        double length = 0;
        for (final ResortDays resort : resorts)
        {
            for (final Run run : resort.getResort().runs())
            {
                length += resort.getOperation().getWorks().isBuilt(run) ? run.profile().length() : 0;
            }
        }
        return length / KILOMETER;
    }

    /**
     * Get the height from the town to the highest station of a lift that is built, in the best resort.
     * 
     * @return The height, in meters.
     */
    private double getDrop()
    {
        double drop = 0;
        for (final ResortDays days : resorts)
        {
            final Resort resort = days.getResort();
            final double town = resort.stations().get(0).altitude();
            for (final Lift lift : resort.lifts())
            {
                if (days.getOperation().getWorks().isBuilt(resort, lift))
                {
                    drop = Math.max(drop, resort.stations().get(lift.to()).altitude() - town);
                }
            }
        }
        return drop;
    }

    /**
     * Count the levels of the runs that are built.
     * 
     * @return Their number.
     */
    private int countColors()
    {
        final Set<Grade> grades = EnumSet.noneOf(Grade.class);
        for (final ResortDays resort : resorts)
        {
            // A ski route has no level of its own.
            resort.getResort()
                  .runs()
                  .stream()
                  .filter(run -> !run.grade().isRoute() && resort.getOperation().getWorks().isBuilt(run))
                  .forEach(run -> grades.add(run.grade()));
        }
        return grades.size();
    }

    /**
     * Count the types of the lifts that are built.
     * 
     * @return Their number.
     */
    private int countTypes()
    {
        final Set<LiftType> types = EnumSet.noneOf(LiftType.class);
        for (final ResortDays days : resorts)
        {
            final Resort resort = days.getResort();
            resort.lifts()
                  .stream()
                  .filter(lift -> days.getOperation().getWorks().isBuilt(resort, lift))
                  .forEach(lift -> types.add(lift.type()));
        }
        return types.size();
    }

    /**
     * Count the visitors of a day of winter.
     * 
     * @return The people.
     */
    private int countCrowd()
    {
        final boolean winter = country.getCalendar().winter().contains(country.getDate());
        return winter ? sum(resort -> resort.getVisitors().getSummary().getPeople()) : 0;
    }

    /**
     * Get what the visitors of the winter thought.
     * 
     * @return The satisfaction, in percent, 0 when too few came.
     */
    private double getSatisfaction()
    {
        if (!isOver())
        {
            return 0;
        }
        double count = 0;
        double opinions = 0;
        for (final ResortDays resort : resorts)
        {
            final Attendance attendance = getAttendance(resort);
            count += attendance.getPeople();
            opinions += attendance.getPeople() * attendance.getSatisfaction();
        }
        return count < people ? 0 : PERCENT * opinions / count;
    }

    /**
     * Get what the year that ends brought. What is invested, borrowed and paid back is left out: a player who builds
     * would never earn anything otherwise.
     * 
     * @return The money, in millions of Flakes.
     */
    private double getProfit()
    {
        if (!isOver())
        {
            return 0;
        }
        final Ledger year = resorts.get(0).getBudget().getLast();
        final long invested = year.get(Entry.WORKS) + year.get(Entry.RESORTS);
        return (year.getResult() + invested + year.get(Entry.REPAID) - year.get(Entry.BORROWED)) / MILLION;
    }
}
