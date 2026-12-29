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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Network.LiftPlan;

/**
 * Tells where a lift can be built, and how much it is worth.
 */
final class LiftRules
{
    // CHECKSTYLE OFF: MagicNumber (limits of a lift, each read once beside what it limits)

    /** The most lifts from the town, the one of the beginners not counted. */
    private static final int MAX_FROM_TOWN = 3;
    /** What a lift from the town may be. */
    private static final Limits FROM_TOWN = new Limits(1000, 3200, 0.07, 0.46);
    /** What another lift may be. */
    private static final Limits FROM_MOUNTAIN = new Limits(720, 2300, 0.12, 0.38);

    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;

    /**
     * Create the rules.
     * 
     * @param survey The ground.
     * @param network The plan.
     */
    LiftRules(Survey survey, Network network)
    {
        super();
        this.survey = survey;
        this.network = network;
    }

    /**
     * Tell whether the two ends are at a fair distance and height for a lift.
     * 
     * @param lift The lift.
     * @return <code>true</code> if they are.
     */
    boolean isFair(LiftPlan lift)
    {
        final boolean fromTown = lift.bottom() == network.getTown();
        if (fromTown && network.getLifts()
                               .stream()
                               .filter(other -> other.bottom() == lift.bottom())
                               .count() >= MAX_FROM_TOWN)
        {
            return false;
        }
        final Limits limits = fromTown ? FROM_TOWN : FROM_MOUNTAIN;
        final double distance = Survey.getDistance(lift.bottom(), lift.top());
        return limits.accepts(survey.getAltitude(lift.top()) - survey.getAltitude(lift.bottom()), distance);
    }

    /**
     * Tell whether a lift clears the ground and the other lifts.
     * 
     * @param lift The lift.
     * @return <code>true</code> if it does.
     */
    boolean isFree(LiftPlan lift)
    {
        return survey.getMapY(lift.top()) <= survey.getMapY(lift.bottom()) - survey.getPanorama().getHeight() * 0.035
               && network.getLifts().stream().allMatch(other -> isApart(lift, other) && isAcross(lift, other))
               && isOverGround(lift);
    }

    /**
     * Get how much a lift is worth.
     * 
     * @param lift The lift.
     * @return The score.
     */
    double getScore(LiftPlan lift)
    {
        final int width = survey.getPanorama().getWidth();
        final int bottom = lift.bottom();
        final int top = lift.top();
        // Lifts spread over the mountain rather than crowd one corner.
        double near = 0;
        for (final LiftPlan other : network.getLifts())
        {
            final double distance = (Survey.getDistance(other.top(), top)
                                     + 0.5 * Survey.getDistance(other.bottom(), bottom))
                                    / 1100;
            near += Maths.exp(-distance * distance);
        }
        final double lean = Maths.angle(Math.abs(survey.getMapX(top) - survey.getMapX(bottom)),
                                        Math.abs(survey.getMapY(top) - survey.getMapY(bottom)))
                            / (Math.PI / 2);
        return (survey.getAltitude(top) - survey.getAltitude(bottom)) / 450
               + Survey.getDistance(bottom, top) / 2600
               - Math.abs(survey.getMapX(top) - width / 2.0) / (width * 0.8)
               - 2.2 * lean * lean
               - 0.6 * near
               - (network.isStation(top) ? 0.3 : 0);
    }

    /**
     * Tell whether the stations of two lifts are the same or far enough.
     * 
     * @param lift The lift.
     * @param other The other lift.
     * @return <code>true</code> if they are.
     */
    private static boolean isApart(LiftPlan lift, LiftPlan other)
    {
        return isApart(other.top(), lift.top(), 380)
               && isApart(other.bottom(), lift.bottom(), 300)
               && isApart(other.bottom(), lift.top(), 200)
               && isApart(other.top(), lift.bottom(), 200);
    }

    /**
     * Tell whether two stations are the same or far enough.
     * 
     * @param first The cell of the first station.
     * @param second The cell of the second station.
     * @param distance The least distance, in meters.
     * @return <code>true</code> if they are.
     */
    private static boolean isApart(int first, int second, double distance)
    {
        return first == second || Survey.getDistance(first, second) >= distance;
    }

    /**
     * Tell whether two lifts are apart on the map: they do not cross, nor leave a station almost the same way.
     * 
     * @param lift The lift.
     * @param other The other lift.
     * @return <code>true</code> if they are.
     */
    private boolean isAcross(LiftPlan lift, LiftPlan other)
    {
        if (lift.equals(other) || isCrossed(lift, other))
        {
            return false;
        }
        double turn = Math.PI;
        if (other.bottom() == lift.bottom())
        {
            turn = getTurn(lift.bottom(), lift.top(), other.top());
        }
        else if (other.top() == lift.top())
        {
            turn = getTurn(lift.top(), lift.bottom(), other.bottom());
        }
        return turn >= 0.3;
    }

    /**
     * Get the angle between two lines from a cell on the map.
     * 
     * @param from The cell.
     * @param first The other end of the first line.
     * @param second The other end of the second line.
     * @return The angle, in radians.
     */
    private double getTurn(int from, int first, int second)
    {
        return Maths.turn(getAngle(from, first), getAngle(from, second));
    }

    /**
     * Get the direction of a cell from another one on the map.
     * 
     * @param from The cell.
     * @param to The other cell.
     * @return The angle, in radians.
     */
    private double getAngle(int from, int to)
    {
        return Maths.angle(survey.getMapY(to) - survey.getMapY(from), survey.getMapX(to) - survey.getMapX(from));
    }

    /**
     * Tell whether two lifts cross on the map.
     * 
     * @param lift The lift.
     * @param other The other lift.
     * @return <code>true</code> if they do.
     */
    private boolean isCrossed(LiftPlan lift, LiftPlan other)
    {
        return getSide(lift, other.bottom()) * getSide(lift, other.top()) < 0
               && getSide(other, lift.bottom()) * getSide(other, lift.top()) < 0;
    }

    /**
     * Get the side of a lift a cell is at on the map.
     * 
     * @param lift The lift.
     * @param cell The cell.
     * @return -1 on one side, 1 on the other one, 0 on the line.
     */
    private double getSide(LiftPlan lift, int cell)
    {
        final double x = survey.getMapX(lift.bottom());
        final double y = survey.getMapY(lift.bottom());
        return Math.signum((survey.getMapX(lift.top()) - x) * (survey.getMapY(cell) - y)
                           - (survey.getMapY(lift.top()) - y) * (survey.getMapX(cell) - x));
    }

    /**
     * Tell whether the cable is over the ground all the way.
     * 
     * @param lift The lift.
     * @return <code>true</code> if it is.
     */
    private boolean isOverGround(LiftPlan lift)
    {
        final int bottom = lift.bottom();
        final int top = lift.top();
        for (int i = 1; i <= 12; i++)
        {
            final double share = i * 0.08;
            final int column = (int) Maths.mix(Survey.getColumn(bottom), Survey.getColumn(top), share);
            final int row = (int) Maths.mix(Survey.getRow(bottom), Survey.getRow(top), share);
            final double cable = Maths.mix(survey.getAltitude(bottom), survey.getAltitude(top), share);
            if (survey.getAltitude(row * Survey.SIDE + column) > cable + 12)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * What a lift may be.
     * 
     * @param rise The most height it goes up, in meters.
     * @param distance The most distance, in meters.
     * @param gentlest The gentlest slope, in meters per meter.
     * @param steepest The steepest slope, in meters per meter.
     */
    private record Limits(double rise, double distance, double gentlest, double steepest)
    {
        /** The least height it goes up, in meters. */
        private static final double MIN_RISE = 110;
        /** The least distance, in meters. */
        private static final double MIN_DISTANCE = 420;

        /**
         * Tell whether a lift is between the limits.
         * 
         * @param up The height it goes up, in meters.
         * @param along The distance between its ends, in meters.
         * @return <code>true</code> if it is.
         */
        boolean accepts(double up, double along)
        {
            final double slope = up / Math.max(1, along);
            return isIn(up, MIN_RISE, rise) && isIn(along, MIN_DISTANCE, distance) && isIn(slope, gentlest, steepest);
        }

        /**
         * Tell whether a value is between two others.
         * 
         * @param value The value.
         * @param min The least value.
         * @param max The most value.
         * @return <code>true</code> if it is.
         */
        private static boolean isIn(double value, double min, double max)
        {
            return value >= min && value <= max;
        }
    }
}
