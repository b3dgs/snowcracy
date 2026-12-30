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

import com.b3dgs.lionengine.RandomSource;

/**
 * Chooses who walks together and what they wear, from the errand and the weather.
 */
final class Wardrobe
{
    // CHECKSTYLE OFF: MagicNumber (how often each group is seen)
    /** The most different looks of somebody. */
    private static final int LOOKS = 1000;
    /** The temperature of the summer clothes, in degrees Celsius. */
    private static final double WARM = 14;
    /** The snow for the sledges, in centimeters. */
    private static final double SLEDGES = 5;
    /** The groups by size: the chance of each one more. */
    private static final double[] MORE =
    {
        0.6, 0.45, 0.4
    };
    /** The chance of a snowboarder. */
    private static final double BOARDS = 0.2;
    /** The chance of a child behind the two first ones. */
    private static final double CHILDREN = 0.75;
    /** The chance of a dog. */
    private static final double DOGS = 0.09;
    /** The chance of a sledge. */
    private static final double SLEDGE = 0.2;
    /** The chance of an umbrella under the rain. */
    private static final double UMBRELLAS = 0.8;
    /** The chance of a hiker in summer. */
    private static final double HIKERS = 0.4;
    // CHECKSTYLE ON: MagicNumber

    /** The random numbers. */
    private final RandomSource random;

    /**
     * Create the wardrobe.
     * 
     * @param random The random numbers.
     */
    Wardrobe(RandomSource random)
    {
        super();
        this.random = random;
    }

    /**
     * Dress people.
     * 
     * @param people The people, nobody yet.
     * @param errand Why they walk.
     * @param moment The moment.
     */
    void dress(Mover people, Errand errand, Moment moment)
    {
        if (errand.isLesson())
        {
            people.add(get(Look.INSTRUCTOR));
            for (int i = 1; i < Mover.MOST; i++)
            {
                people.add(get(Look.CHILD));
            }
        }
        else
        {
            people.add(get(getAdult(errand, moment)));
            if (!errand.isSki() && random.nextDouble() < DOGS)
            {
                people.add(get(Look.DOG));
            }
            else if (!errand.isSki() && moment.getSnow() > SLEDGES && random.nextDouble() < SLEDGE)
            {
                people.add(get(Look.SLEDGE));
            }
            else
            {
                addFriends(people, errand, moment);
            }
        }
    }

    /**
     * Add those who walk with somebody.
     * 
     * @param people The people.
     * @param errand Why they walk.
     * @param moment The moment.
     */
    private void addFriends(Mover people, Errand errand, Moment moment)
    {
        for (int i = 0; i < MORE.length && random.nextDouble() < MORE[i]; i++)
        {
            final boolean child = i > 0 && random.nextDouble() < CHILDREN;
            people.add(get(child ? Look.CHILD : getAdult(errand, moment)));
        }
    }

    /**
     * Get the look of an adult.
     * 
     * @param errand Why they walk.
     * @param moment The moment.
     * @return The look.
     */
    private Look getAdult(Errand errand, Moment moment)
    {
        final Look look;
        if (errand.isSki())
        {
            look = random.nextDouble() < BOARDS ? Look.BOARDER : Look.SKIER;
        }
        else if (moment.isRain() && random.nextDouble() < UMBRELLAS)
        {
            look = Look.UMBRELLA;
        }
        else if (moment.getTemperature() > WARM)
        {
            look = random.nextDouble() < HIKERS ? Look.HIKER : Look.SUMMER;
        }
        else
        {
            look = Look.WINTER;
        }
        return look;
    }

    /**
     * Get the row of a look.
     * 
     * @param look The look.
     * @return One of its rows.
     */
    private int get(Look look)
    {
        return look.getRow(random.nextInt(LOOKS));
    }
}
