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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * What is around the player, and how loud each thing is from there.
 * 
 * @param town Whether the player looks at the town, rather than at the map.
 * @param near How close the player looks, from 0 for the whole map to 1.
 * @param gusts The strongest gusts of the day, in kilometers per hour.
 * @param temperature The temperature in the town, in degrees Celsius.
 * @param snow The snow on the ground of the town, in centimeters.
 * @param wet Whether snow or rain falls on the town.
 * @param rain Whether it is rain.
 * @param dark Whether it is night.
 * @param lifts The lifts that move.
 * @param skiers The people who ski.
 * @param people The people in the streets.
 * @param cannons The lines of snow cannons at work.
 */
record Around(boolean town,
              double near,
              double gusts,
              double temperature,
              double snow,
              boolean wet,
              boolean rain,
              boolean dark,
              int lifts,
              int skiers,
              int people,
              int cannons)
{
    /** The gusts of a windy day, in kilometers per hour. */
    private static final double WINDY = 60;
    /** The gusts from which the wind howls, in kilometers per hour. */
    private static final double HOWLING = 45;
    /** What is heard of the wind on a day without any. */
    private static final double BREEZE = 0.25;
    /** What is left of the wind close to the ground. */
    private static final double SHELTER = 0.6;
    /** What is left of the wind in the streets. */
    private static final double STREETS = 0.4;
    /** What is heard from the whole map of what is on the ground. */
    private static final double FAR = 0.15;
    /** What is heard from the whole map of what is everywhere. */
    private static final double FIELDS = 0.5;
    /** What is heard from the town of what is on the mountain. */
    private static final double BEHIND = 0.12;
    /** The temperature from which birds sing, in degrees Celsius. */
    private static final double MILD = 5;
    /** The temperature from which crickets sing, in degrees Celsius. */
    private static final double WARM = 11;
    /** The temperature from which streams run, in degrees Celsius. */
    private static final double THAW = 2;
    /** The most snow on the ground where birds and crickets are heard, in centimeters. */
    private static final double BARE = 5;
    /** The lifts that are heard half as loud as many of them. */
    private static final double SOME_LIFTS = 3;
    /** The skiers of a full mountain. */
    private static final double MANY_SKIERS = 1500;
    /** The people of full streets. */
    private static final double MANY_PEOPLE = 800;
    /** The lines of snow cannons that are heard half as loud as many of them. */
    private static final double SOME_CANNONS = 1;

    /**
     * Get how loud the wind is.
     * 
     * @return The level, from 0 to 1.
     */
    double getWind()
    {
        return getOpen() * Math.max(BREEZE, Maths.clamp(gusts / WINDY, 0, 1));
    }

    /**
     * Get how loud the gusts of a storm are.
     * 
     * @return The level, from 0 to 1.
     */
    double getGale()
    {
        return getOpen() * Maths.clamp((gusts - HOWLING) / HOWLING, 0, 1);
    }

    /**
     * Get how loud the rain is.
     * 
     * @return The level, from 0 to 1.
     */
    double getRainfall()
    {
        return rain ? getClose() : 0;
    }

    /**
     * Get how loud the birds are.
     * 
     * @return The level, from 0 to 1.
     */
    double getBirds()
    {
        return isMild() && !dark && temperature > MILD ? getClose() : 0;
    }

    /**
     * Get how loud the crickets are.
     * 
     * @return The level, from 0 to 1.
     */
    double getCrickets()
    {
        return isMild() && dark && temperature > WARM ? getClose() : 0;
    }

    /**
     * Get how loud the streams are.
     * 
     * @return The level, from 0 to 1.
     */
    double getBrook()
    {
        return temperature > THAW ? getMountain() : 0;
    }

    /**
     * Get how loud the lifts are.
     * 
     * @return The level, from 0 to 1.
     */
    double getCables()
    {
        return getMountain() * lifts / (lifts + SOME_LIFTS);
    }

    /**
     * Get how loud the skiers are.
     * 
     * @return The level, from 0 to 1.
     */
    double getSkis()
    {
        return getMountain() * getShare(skiers, MANY_SKIERS);
    }

    /**
     * Get how loud the people in the streets are.
     * 
     * @return The level, from 0 to 1.
     */
    double getVoices()
    {
        return (town ? 1 : FAR * near) * getShare(people, MANY_PEOPLE);
    }

    /**
     * Get how loud the snow cannons are.
     * 
     * @return The level, from 0 to 1.
     */
    double getFans()
    {
        return getMountain() * cannons / (cannons + SOME_CANNONS);
    }

    /**
     * Tell whether the animals of the fields are out.
     * 
     * @return <code>true</code> on a bare and dry ground.
     */
    private boolean isMild()
    {
        return snow < BARE && !wet;
    }

    /**
     * Get what is heard of the wind.
     * 
     * @return The share.
     */
    private double getOpen()
    {
        return town ? STREETS : 1 - (1 - SHELTER) * near;
    }

    /**
     * Get what is heard of what is everywhere on the ground.
     * 
     * @return The share.
     */
    private double getClose()
    {
        return town ? 1 : Math.max(FIELDS, near);
    }

    /**
     * Get what is heard of what is on the mountain.
     * 
     * @return The share.
     */
    private double getMountain()
    {
        return town ? BEHIND : FAR + (1 - FAR) * near;
    }

    /**
     * Get how loud people are: twice as many are not heard twice as loud.
     * 
     * @param count The people.
     * @param many The people that are as loud as it gets.
     * @return The share, from 0 to 1.
     */
    private static double getShare(int count, double many)
    {
        return Math.sqrt(Math.min(1, count / many));
    }
}
