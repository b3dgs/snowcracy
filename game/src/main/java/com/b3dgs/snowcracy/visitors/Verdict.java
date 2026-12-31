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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The opinion of a day while it is made: what each thing takes from it, and the one that takes the most.
 */
final class Verdict
{
    /** The worst a thing can be. */
    static final double WORST = 0.05;
    /** A thing that is worse is a reason to complain. */
    private static final double FINE = 0.7;

    /** What is lost, in halves. */
    private double sum;
    /** The largest loss somebody complains about. */
    private double largest;
    /** The complaint. */
    private Reason reason = Reason.NONE;

    /**
     * Start with a perfect day.
     */
    Verdict()
    {
        super();
    }

    /**
     * Count something, which is a reason to complain when it is bad.
     * 
     * @param mark How good it is, from nearly 0 to 1.
     * @param weight How much it counts.
     * @param complaint What is said about it.
     */
    void add(double mark, double weight, Reason complaint)
    {
        add(mark, weight, complaint, FINE);
    }

    /**
     * Count something.
     * 
     * @param mark How good it is, from nearly 0 to 1.
     * @param weight How much it counts.
     * @param complaint What is said about it.
     * @param fine The mark under which it is a reason to complain.
     */
    void add(double mark, double weight, Reason complaint, double fine)
    {
        final double loss = -weight * Maths.log2(Maths.clamp(mark, WORST, 1));
        sum += loss;
        if (mark < fine && loss > largest)
        {
            largest = loss;
            reason = complaint;
        }
    }

    /**
     * Get the opinion.
     * 
     * @return From 0 to 1.
     */
    double getOpinion()
    {
        return Maths.pow(2, -sum);
    }

    /**
     * Get the complaint.
     * 
     * @return What takes the most.
     */
    Reason getReason()
    {
        return reason;
    }
}
