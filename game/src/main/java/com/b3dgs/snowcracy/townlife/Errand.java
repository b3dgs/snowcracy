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
package com.b3dgs.snowcracy.townlife;

/**
 * Why people walk through the town: from where, to where, and when.
 */
enum Errand
{
    // CHECKSTYLE OFF: MagicNumber (the hours and how often each errand is seen)
    /** Go skiing. */
    SKI(Places.HOMES, Places.LIFTS, 7.5, 11.5, 6),
    /** Go skiing for the day. */
    SKI_DAY(Places.ARRIVALS, Places.LIFTS, 7.5, 11.5, 4),
    /** Go skiing with what was just rented. */
    SKI_RENT(Places.RENTALS, Places.LIFTS, 8, 11.5, 3),
    /** Go skiing for the afternoon. */
    SKI_AGAIN(Places.MEALS, Places.LIFTS, 12, 15, 2),
    /** Eat in the town between two runs. */
    SKI_LUNCH(Places.LIFTS, Places.MEALS, 11.5, 14, 3),
    /** Come back from the runs. */
    SKI_BACK(Places.LIFTS, Places.HOMES, 14.5, 18.5, 5),
    /** Go home after a day on the runs. */
    SKI_LEAVE(Places.LIFTS, Places.ARRIVALS, 14.5, 18.5, 3),
    /** Drink something after the runs. */
    SKI_DRINK(Places.LIFTS, Places.MEALS, 15, 18.5, 2),
    /** Follow an instructor to the runs. */
    LESSON(Places.SCHOOL, Places.LIFTS, 8.5, 14.5, 1.6),
    /** Come back from the lesson. */
    LESSON_BACK(Places.LIFTS, Places.SCHOOL, 11, 17.5, 1),
    /** Buy or rent something. */
    SHOP(Places.HOMES, Places.SHOPS, 8, 19, 2.5),
    /** Bring it home. */
    SHOP_BACK(Places.SHOPS, Places.HOMES, 8.5, 19.5, 2.5),
    /** Skate, swim, or see the church. */
    PLAY(Places.HOMES, Places.LEISURE, 9, 21, 2),
    /** Come back from there. */
    PLAY_BACK(Places.LEISURE, Places.HOMES, 10.5, 22.5, 2),
    /** Visit the town. */
    VISIT(Places.ARRIVALS, Places.LEISURE, 9, 17, 1.5),
    /** Walk around. */
    STROLL(Places.HOMES, Places.ANY, 7, 24, 1.5),
    /** Go to dinner. */
    DINNER(Places.HOMES, Places.MEALS, 11.5, 22, 3),
    /** Come back from it, more or less late. */
    LATE(Places.MEALS, Places.HOMES, 12.5, 24, 3),
    /** Go to work, or come back from the party. */
    NIGHT(Places.ANY, Places.HOMES, 0, 7.5, 1);
    // CHECKSTYLE ON: MagicNumber

    /** Where it starts. */
    private final Places from;
    /** Where it ends. */
    private final Places to;
    /** The first hour. */
    private final double first;
    /** The last hour. */
    private final double last;
    /** How often it is seen. */
    private final double weight;

    /**
     * Create the errand.
     * 
     * @param from Where it starts.
     * @param to Where it ends.
     * @param first The first hour.
     * @param last The last hour.
     * @param weight How often it is seen, against the others.
     */
    Errand(Places from, Places to, double first, double last, double weight)
    {
        this.from = from;
        this.to = to;
        this.first = first;
        this.last = last;
        this.weight = weight;
    }

    /**
     * Get where it starts.
     * 
     * @return The buildings.
     */
    Places getFrom()
    {
        return from;
    }

    /**
     * Get where it ends.
     * 
     * @return The buildings.
     */
    Places getTo()
    {
        return to;
    }

    /**
     * Tell whether it is for people who ski.
     * 
     * @return <code>true</code> if they carry their skis.
     */
    boolean isSki()
    {
        return ordinal() <= SKI_DRINK.ordinal();
    }

    /**
     * Tell whether it is for a class of the ski school.
     * 
     * @return <code>true</code> if an instructor leads it.
     */
    boolean isLesson()
    {
        return this == LESSON || this == LESSON_BACK;
    }

    /**
     * Get how often it is seen.
     * 
     * @param moment The moment.
     * @return Its weight, 0 for never.
     */
    double getWeight(Moment moment)
    {
        final boolean closed = !moment.isSkiing() && (isSki() || isLesson());
        // When the days fly by, all what is seen in the day is mixed.
        final boolean on = moment.isDay() ? moment.getHour() >= first && moment.getHour() < last : first > 0;
        return on && !closed ? weight : 0;
    }
}
