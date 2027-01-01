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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * What the skiers of each level think of a day: the product of its concerns, so that one that is very bad is not
 * hidden by the others.
 */
final class DayJudge
{
    /** The concerns. */
    private static final Concern[] CONCERNS = Concern.values();
    /** The levels. */
    private static final SkiLevel[] LEVELS = SkiLevel.values();
    /** What depends on the resort where the day is spent. */
    private static final List<Concern> AWAY = List.of(Concern.LEVEL, Concern.SNOW, Concern.QUEUE);
    /** What is left of a run that is harder than the player tells. */
    private static final double SURPRISE = 0.6;
    /** The runs that make most of the pleasure of a first day, in kilometers. */
    private static final double RUNS = 5;
    /** A temperature that is too cold under it, in degrees. */
    private static final double COLD = -12;
    /** What each degree under it takes. */
    private static final double COLD_LOSS = 0.04;
    /** How much more dangerous each grade above the level is. */
    private static final double RISK = 4;
    /** How much more dangerous an icy run is. */
    private static final double ICE = 1.7;
    /** How much more dangerous a run in bad state is. */
    private static final double ROUGH = 1.5;

    /** What the visitors think of things. */
    private final Opinion rules;
    /** The concerns of each level, from 0 to 1. */
    private final double[][] opinions = new double[LEVELS.length][CONCERNS.length];
    /** The same ones, with what is found in the resorts linked. */
    private final double[][] joined = new double[LEVELS.length][];
    /** Whether the runs of each level are too hard, not too easy. */
    private final boolean[] hard = new boolean[LEVELS.length];
    /** How dangerous the day is for each level, 1 on good runs of its level. */
    private final double[] dangers = new double[LEVELS.length];
    /** What changes for each level on a snowboard. */
    private final Boarding board;
    /** The same, with what is found in the resorts linked. */
    private Boarding boarding;
    /** What the town offers. */
    private final TownDay town;
    /** Whether nothing is open. */
    private final boolean closed;
    /** What the opinions are multiplied by. */
    private final double mood;
    /** How the visitors reached the lifts. */
    private final Arrival arrival;
    /** What riders do with the snowpark, <code>null</code> before it is known. */
    private Riding riding;
    /** The snowpark. */
    private ParkDay park = ParkDay.NONE;
    /** How much the evening pleases those who stay. */
    private double evening;
    /** What the cross-country ski trails add to a day without any lift, from 0 to 1. */
    private double gliding;

    /**
     * Judge a day.
     * 
     * @param rules What the visitors think of things.
     * @param traffic The skiers of the day.
     * @param terrain The ground.
     * @param snow The snow and the weather, hour by hour.
     * @param offer What the resort offers.
     * @param town What the town offers.
     */
    DayJudge(Opinion rules,
             Traffic traffic,
             Terrain terrain,
             SnowDay snow,
             Offer offer,
             TownDay town)
    {
        super();
        this.rules = rules;
        this.town = town;
        mood = offer.mood();
        arrival = offer.arrival();
        closed = traffic.getTrails().getLegs().isEmpty();
        board = new Boarding(rules.gear(), traffic, terrain, snow);
        boarding = board;
        final double height = terrain.getBase() + terrain.getRise() / 2;
        final double cold = Math.max(0, COLD - snow.getWeather().getTemperature(height)) * COLD_LOSS;
        for (final SkiLevel level : LEVELS)
        {
            final double[] marks = opinions[level.ordinal()];
            judge(level, traffic, terrain, snow, offer);
            marks[Concern.VARIETY.ordinal()] = traffic.getTrails().getKilometers(level);
            marks[Concern.PRICE.ordinal()] = 1 / Math.max(1, offer.price());
            marks[Concern.WEATHER.ordinal()] = rules.skies().get(snow.getWeather().sky()).doubleValue() - cold;
            joined[level.ordinal()] = marks;
        }
    }

    /**
     * Take in the snowpark, for those who like to ride there.
     * 
     * @param rider What they do with it.
     * @param today The snowpark of the day.
     */
    void ride(Riding rider, ParkDay today)
    {
        riding = rider;
        park = today;
    }

    /**
     * Take in the evening, for those who sleep in the town.
     * 
     * @param pleasure The part of what their day lacked that they get back, from 0 to 1.
     */
    void setEvening(double pleasure)
    {
        evening = pleasure;
    }

    /**
     * Take in the cross-country ski trails, for a day without any lift.
     * 
     * @param pleasure What they add to the opinion of the day, from 0 to 1.
     */
    void setGliding(double pleasure)
    {
        gliding = pleasure;
    }

    /**
     * Count what the skiers of the resort find in those linked to it.
     * 
     * @param others What is found there, and the share of the day of each level spent there.
     */
    void join(Map<DayJudge, double[]> others)
    {
        for (int level = 0; level < LEVELS.length; level++)
        {
            final double[] marks = opinions[level].clone();
            for (final Map.Entry<DayJudge, double[]> other : others.entrySet())
            {
                add(marks, opinions[level], other.getKey().opinions[level], other.getValue()[level]);
            }
            joined[level] = marks;
        }
        final Map<Boarding, double[]> boards = new LinkedHashMap<>();
        others.forEach((other, shares) -> boards.put(other.board, shares));
        boarding = new Boarding(board, boards);
    }

    /**
     * Add what is found in another resort.
     * 
     * @param marks The opinions to change.
     * @param own Those of the resort.
     * @param there Those of the other one.
     * @param share The share of the day spent there.
     */
    private static void add(double[] marks, double[] own, double[] there, double share)
    {
        for (final Concern concern : AWAY)
        {
            marks[concern.ordinal()] += share * (there[concern.ordinal()] - own[concern.ordinal()]);
        }
        // The runs are there for all, whoever skis them.
        marks[Concern.VARIETY.ordinal()] += there[Concern.VARIETY.ordinal()];
    }

    /**
     * Judge the runs and the lifts.
     * 
     * @param level The level.
     * @param traffic The skiers of the day.
     * @param terrain The ground.
     * @param day The snow, hour by hour.
     * @param offer What the resort offers.
     */
    private void judge(SkiLevel level, Traffic traffic, Terrain terrain, SnowDay day, Offer offer)
    {
        double length = 0;
        double fit = 0;
        double snow = 0;
        double danger = 0;
        double excess = 0;
        double rides = 0;
        double waits = 0;
        int index = 0;
        for (final Leg leg : traffic.getTrails().getLegs())
        {
            final double share = traffic.getShare(level, index);
            if (leg.isRun())
            {
                final double skied = share * leg.length();
                final double shock = leg.real().compareTo(leg.grade()) > 0 ? SURPRISE : 1;
                final boolean rough = offer.rough().test(leg.index());
                length += skied;
                fit += skied * level.getTaste(leg.real()) * shock;
                snow += skied * getSnow(leg, terrain, day, this::getPleasure) * (rough ? rules.rough() : 1);
                excess += skied * level.getExcess(leg.real());
                danger += skied * (1 + RISK * level.getExcess(leg.real()) / shock)
                          * getSnow(leg, terrain, day, DayJudge::getRisk)
                          * (rough || leg.grade().isRoute() ? ROUGH : 1);
            }
            else if (Traffic.isQueued(leg))
            {
                rides += share;
                waits += share * traffic.getWait(leg.index()) / Traffic.MINUTE;
            }
            index++;
        }
        final double[] marks = opinions[level.ordinal()];
        final double all = Math.max(Double.MIN_NORMAL, length);
        marks[Concern.LEVEL.ordinal()] = fit / all;
        marks[Concern.SNOW.ordinal()] = snow / all;
        marks[Concern.QUEUE.ordinal()] = getQueueMark(waits / Math.max(Double.MIN_NORMAL, rides));
        dangers[level.ordinal()] = danger / all;
        // Skiers who meet no harder run than theirs are only bored.
        hard[level.ordinal()] = excess > 0 && excess >= all - fit;
    }

    /**
     * Get how dangerous a snow is.
     * 
     * @param quality The snow.
     * @return 1 for a good one.
     */
    private static double getRisk(SnowQuality quality)
    {
        return quality == SnowQuality.ICY ? ICE : 1;
    }

    /**
     * Get how pleasant a snow is.
     * 
     * @param quality The snow.
     * @return From 0 to 1.
     */
    private double getPleasure(SnowQuality quality)
    {
        return rules.snows().get(quality).doubleValue();
    }

    /**
     * Get how good a queue is.
     * 
     * @param minutes The mean wait at a lift, in minutes.
     * @return From 0 to 1, for no queue.
     */
    private double getQueueMark(double minutes)
    {
        final double queue = minutes / rules.patience();
        return 1 / (1 + queue * queue);
    }

    /**
     * Get the mean mark of the snow of a run, in its middle, over the hours the lifts run.
     * 
     * @param leg A part of the run.
     * @param terrain The ground.
     * @param day The snow, hour by hour.
     * @param mark Gives the mark of a snow.
     * @return The mark.
     */
    static double getSnow(Leg leg, Terrain terrain, SnowDay day, ToDoubleFunction<SnowQuality> mark)
    {
        final GroundPoint point = leg.path().getPoint((leg.first() + leg.last()) / 2);
        final double altitude = terrain.getAltitude(point.x() / Terrain.SIZE, point.y() / Terrain.SIZE);
        final Exposure exposure = terrain.getExposure(point.x(), point.y());
        double sum = 0;
        for (int hour = SnowDay.FIRST; hour < day.getClosing(); hour++)
        {
            sum += mark.applyAsDouble(day.getRunQuality(altitude, exposure, hour));
        }
        return sum / (day.getClosing() - SnowDay.FIRST);
    }

    /**
     * Get how good a concern is.
     * 
     * @param party The party.
     * @param concern The concern.
     * @return From nearly 0 to 1.
     */
    private double getMark(Party party, Concern concern)
    {
        final double[] marks = joined[party.getLevel().ordinal()];
        final double mark = switch (concern)
        {
            case SERVICES -> town.getMark(party);
            case ROAD -> party.getDay() == 1 ? arrival.way() : arrival.stay();
            // Those who stay long want more runs.
            case VARIETY -> 1 - Maths.exp(-marks[concern.ordinal()] / (RUNS + party.getDay()));
            default -> marks[concern.ordinal()];
        };
        return Maths.clamp(mark, Verdict.WORST, 1);
    }

    /**
     * Give a party its opinion of the day.
     * 
     * @param party The party, changed.
     */
    void judge(Party party)
    {
        if (closed)
        {
            party.setToday(rules.closed() + gliding, Reason.CLOSED);
            return;
        }
        final Verdict verdict = new Verdict();
        final SkiLevel level = party.getLevel();
        for (final Concern concern : CONCERNS)
        {
            verdict.add(getMark(party, concern),
                        rules.weights().get(concern).doubleValue(),
                        getReason(concern, level));
        }
        final double boards = (double) party.getBoarders() / party.getSize();
        verdict.add(Maths.mix(1, boarding.getLifts(level), boards), 1, Reason.DRAG);
        verdict.add(Maths.mix(1, boarding.getSnows(level), boards), 1, Reason.SNOW);
        if (!party.isEquipped())
        {
            verdict.add(rules.gear().missing(), 1, Reason.RENTAL, 1);
        }
        final double learning = party.getLearning();
        final boolean taught = party.getLessons().isTaught();
        verdict.add(taught ? 1 : Maths.mix(1, rules.school().missing(), learning), 1, Reason.SCHOOL, 1);
        verdict.add(mood, 1, Reason.EVENT, 1);
        final double pleasure = taught ? rules.school().pleasure() * learning : 0;
        final double riders = park.getOpen().isEmpty() ? 0 : (double) party.getRiders() / party.getSize();
        double fun = 0;
        if (riders > 0)
        {
            verdict.add(Maths.mix(1, Maths.mix(riding.missing(), 1, park.getRoom()), riders), 1, Reason.PARK, 1);
            fun = riding.pleasure() * riders * park.getAppeal(level::getTaste) * park.getRoom();
        }
        final double day = Maths.mix(Maths.mix(verdict.getOpinion(), 1, pleasure), 1, fun);
        party.setToday(Maths.mix(day, 1, getEvening(party)), verdict.getReason());
    }

    /**
     * Get how much the evening pleases a party.
     * 
     * @param party The party.
     * @return The part of what its day lacked that it gets back, 0 for those who do not sleep in the town.
     */
    private double getEvening(Party party)
    {
        return party.getDays() > 1 ? evening : 0;
    }

    /**
     * Get how dangerous the day is.
     * 
     * @param level The level of the skiers.
     * @return The accidents against those of good runs of their level.
     */
    double getDanger(SkiLevel level)
    {
        return closed ? 0 : dangers[level.ordinal()];
    }

    /**
     * Get the reason to complain that a concern gives.
     * 
     * @param concern The concern.
     * @param level The level.
     * @return The reason.
     */
    private Reason getReason(Concern concern, SkiLevel level)
    {
        return switch (concern)
        {
            case LEVEL -> hard[level.ordinal()] ? Reason.HARD : Reason.EASY;
            case VARIETY -> Reason.VARIETY;
            case QUEUE -> Reason.QUEUE;
            case SNOW -> Reason.SNOW;
            case WEATHER -> Reason.WEATHER;
            case PRICE -> Reason.PRICE;
            case SERVICES -> Reason.SERVICES;
            case ROAD -> Reason.ROAD;
        };
    }
}
