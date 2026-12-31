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
package com.b3dgs.snowcracy.resort;

/**
 * The kinds of lifts, from the oldest and smallest to the largest of each family. The figures are those of real
 * lifts of each kind.
 */
public enum LiftType
{
    // CHECKSTYLE OFF: MagicNumber (the figures of each kind, named by the record they fill)

    /** A belt in a clear tunnel, where beginners only stand: slow, and as long as the longest real ones. */
    CARPET("lift.carpet", LiftFamily.CARPET, new Figures(1, 0.7, 1200, 400, 0.25)),
    /** A rope that skiers hold, for beginners: the shortest, as it is uncomfortable. */
    ROPE_TOW("lift.rope_tow", LiftFamily.SURFACE, new Figures(1, 1.5, 600, 300, 0.3)),
    /** Poles with a disc, each let go by the cable at the stations. */
    PLATTER("lift.platter", LiftFamily.SURFACE, new Figures(1, 3.5, 900, 2000, 0.55)),
    /** Bars that pull two skiers side by side. */
    T_BAR("lift.t_bar", LiftFamily.SURFACE, new Figures(2, 3, 1200, 2000, 0.5)),
    /** Wooden chairs for two, the oldest chairlift. */
    CHAIR_2("lift.chair_2", LiftFamily.CHAIR, new Figures(2, 2.2, 1000, 1400, 1)),
    /** Fixed chairs for three. */
    CHAIR_3("lift.chair_3", LiftFamily.CHAIR, new Figures(3, 2.2, 1800, 1500, 1)),
    /** Fixed chairs for four. */
    CHAIR_4("lift.chair_4", LiftFamily.CHAIR, new Figures(4, 2.3, 2400, 1500, 1)),
    /** Chairs for four, let go by the cable at the stations. */
    EXPRESS_4("lift.express_4", LiftFamily.CHAIR, new Figures(4, 5, 2400, 2500, 1)),
    /** Chairs for six, let go by the cable at the stations. */
    EXPRESS_6("lift.express_6", LiftFamily.CHAIR, new Figures(6, 5, 3000, 3000, 1)),
    /** Small round cabins for six. */
    EGG("lift.egg", LiftFamily.CABIN, new Figures(6, 3.4, 1600, 2000, 1)),
    /** Large cabins for twelve. */
    GONDOLA("lift.gondola", LiftFamily.CABIN, new Figures(12, 6, 3000, 5000, 1)),
    /** Two large cabins that go back and forth, one up while the other is down. */
    CABLE_CAR("lift.cable_car", LiftFamily.CABIN, new Figures(80, 10, 900, 5700, 1.5));

    /** The rise of a gondola from the town, in meters. */
    private static final double HIGH = 330;
    /** The rise of a fast chairlift, in meters. */
    private static final double VERY_HIGH = 450;
    /** The length of a fast chairlift, in meters. */
    private static final double LONG = 1500;
    /** The length of a fast chairlift for six, in meters. */
    private static final double VERY_LONG = 2200;
    /** The length from which skiers sit better in a gondola, in meters. */
    private static final double FAR = 3000;
    /** The length of a chairlift, in meters. */
    private static final double SHORT = 750;
    /** The mean slope of the lifts for beginners. */
    private static final double GENTLE = 0.15;

    /** The key of its name. */
    private final String key;
    /** How it carries the skiers. */
    private final LiftFamily family;
    /** Its figures. */
    private final Figures figures;

    /**
     * Create the kind.
     * 
     * @param key The key of its text.
     * @param family How it carries the skiers.
     * @param figures Its figures.
     */
    LiftType(String key, LiftFamily family, Figures figures)
    {
        this.key = key;
        this.family = family;
        this.figures = figures;
    }

    /**
     * Get the type that suits a lift in a straight line.
     * 
     * @param length The length of the cable, in meters.
     * @param rise The rise, in meters.
     * @param fromTown Whether it starts in the town.
     * @return The type.
     */
    static LiftType of(double length, double rise, boolean fromTown)
    {
        final LiftType type;
        if (length > GONDOLA.figures.maxLength())
        {
            type = CABLE_CAR;
        }
        else if (fromTown && rise > HIGH || length > FAR)
        {
            type = GONDOLA;
        }
        else
        {
            type = length > SHORT || rise > VERY_HIGH ? ofChair(length, rise)
                                                        : ofShort(length, rise, fromTown);
        }
        return type;
    }

    /**
     * Get the type that suits a lift with a mid station.
     * 
     * @param length The length of the cable, in meters.
     * @param rise The rise, in meters.
     * @return The type.
     */
    static LiftType ofStations(double length, double rise)
    {
        return length > FAR ? GONDOLA : ofChair(length, rise);
    }

    /**
     * Get the chairlift that suits a lift.
     * 
     * @param length The length of the cable, in meters.
     * @param rise The rise, in meters.
     * @return The type.
     */
    private static LiftType ofChair(double length, double rise)
    {
        final LiftType type;
        if (length > LONG || rise > VERY_HIGH)
        {
            type = length > VERY_LONG ? EXPRESS_6 : EXPRESS_4;
        }
        else
        {
            type = length > SHORT ? CHAIR_4 : CHAIR_3;
        }
        return type;
    }

    /**
     * Get the type that suits a short lift.
     * 
     * @param length The length of the cable, in meters.
     * @param rise The rise, in meters.
     * @param fromTown Whether it starts in the town, where the beginners are.
     * @return The type.
     */
    private static LiftType ofShort(double length, double rise, boolean fromTown)
    {
        final double slope = rise / Math.max(1, Math.sqrt(length * length - rise * rise));
        final LiftType type;
        if (fromTown && length <= CARPET.figures.maxLength() && slope <= GENTLE)
        {
            type = CARPET;
        }
        else if (length <= ROPE_TOW.figures.maxLength() && slope <= GENTLE)
        {
            type = ROPE_TOW;
        }
        else
        {
            type = slope <= PLATTER.figures.maxSlope() ? PLATTER : CHAIR_3;
        }
        return type;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get how it carries the skiers.
     * 
     * @return The family.
     */
    public LiftFamily getFamily()
    {
        return family;
    }

    /**
     * Get its figures.
     * 
     * @return The figures.
     */
    public Figures getFigures()
    {
        return figures;
    }

    /**
     * The figures of a kind of lift.
     * 
     * @param seats The skiers in each chair, cabin or bar.
     * @param speed The speed of the cable, in meters per second.
     * @param capacity The skiers carried up in an hour.
     * @param maxLength The greatest length between two stations, in meters.
     * @param maxSlope The steepest slope, its rise for a distance of 1.
     */
    public record Figures(int seats, double speed, int capacity, double maxLength, double maxSlope)
    {
        /**
         * Get how long the way up takes.
         * 
         * @param length The length of the cable, in meters.
         * @return The time, in seconds.
         */
        public double getTime(double length)
        {
            return length / speed;
        }
    }
}
