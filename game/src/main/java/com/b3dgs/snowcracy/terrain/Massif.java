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
package com.b3dgs.snowcracy.terrain;

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;

/**
 * The shape of the massif before its erosion: a valley with its village, the main face with its benches, a crest with
 * its summits, spurs that split the face into bowls, and side valleys. A place is given in sides of the ski area.
 */
final class Massif
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the mountain, each read once beside what it shapes)

    /** How far the shape is bent, in sides of the ski area. */
    private static final double BEND = 0.045;
    /** A little under a turn, in radians, for random phases. */
    private static final double PHASE = 6.3;
    /** Places tried for the village. */
    private static final int VILLAGE_TRIES = 24;

    /** The noise of the area. */
    private final Noise noise;
    /** The fold with another panel of the map, <code>null</code> for the first one. */
    private final Fold fold;
    /** Height of the highest summit over the valley, in meters. */
    private final double rise;
    /** Roughness, from 0 to 1, from the steepest slope allowed. */
    private final double roughness;
    /** Phase of the large bends of the valley. */
    private final double valleyPhase;
    /** Phase of the small bends of the valley. */
    private final double valleyDetail;
    /** Whether the river runs to the left. */
    private final boolean flowLeft;
    /** Width of the flat valley floor. */
    private final double valleyFloor;
    /** Height of the hills in front of the valley, in meters. */
    private final double foreground;
    /** Strength of the benches of the face. */
    private final double bench;
    /** Number of benches of the face. */
    private final int benchCount;
    /** Phase of the benches. */
    private final double benchPhase;
    /** Height of the wall above the valley, in shares of the face. */
    private final double access;
    /** Part of the face that climbs evenly, the other one being steeper to the top. */
    private final double even;
    /** The summits, one hidden on each side of the area. */
    private final Summit[] summits;
    /** The spurs. */
    private final Spur[] spurs;
    /** The side valleys. */
    private final SideValley[] sideValleys;
    /** The place of the village from left to right. */
    private final double villageU;

    /**
     * Create the massif.
     * 
     * @param settings The settings of the area.
     * @param noise The noise of the area.
     * @param random The generator of the area.
     * @param rise The height of the highest summit over the valley, in meters.
     * @param fold The fold with another panel of the map, <code>null</code> for the first one.
     * @param ridge The ridge with the opposite valley, <code>null</code> without one.
     */
    Massif(MapSettings settings, Noise noise, RandomSource random, double rise, Fold fold, Ridge ridge)
    {
        super();
        this.noise = noise;
        this.fold = fold;
        this.rise = rise;
        roughness = Maths.smooth(35, 130, settings.maxSlope());
        valleyPhase = random.nextDouble() * PHASE;
        valleyDetail = random.nextDouble() * PHASE;
        flowLeft = random.nextDouble() < 0.5;
        valleyFloor = 0.025 + 0.045 * settings.flatness();
        foreground = 170 + 230 * random.nextDouble();
        bench = 0.15 + 0.62 * settings.flatness();
        benchCount = 2 + random.nextInt(2);
        benchPhase = random.nextDouble();
        access = 0.34 * settings.liftAccess();
        even = Maths.mix(0.8, 0.52, roughness);
        summits = ridge == null ? createSummits(random, rise) : ridge.getSummits();
        spurs = createSpurs(random, rise, summits);
        sideValleys = addGap(createSideValleys(random, summits), fold);
        villageU = findVillage(random);
    }

    /**
     * Create the summits: a few with one clear leader, and one hidden on each side.
     * 
     * @param random The generator of the area.
     * @param rise The height of the highest summit over the valley, in meters.
     * @return The summits, from left to right.
     */
    private static Summit[] createSummits(RandomSource random, double rise)
    {
        final int count = 3 + random.nextInt(3);
        final int leader = 1 + random.nextInt(count - 2);
        final double[] u = new double[count + 2];
        final double[] v = new double[count + 2];
        final double[] heights = new double[count + 2];
        for (int i = 1; i <= count; i++)
        {
            u[i] = 0.04 + 0.92 * (i - 1 + 0.25 + 0.5 * random.nextDouble()) / count;
            v[i] = 0.66 + 0.16 * random.nextDouble();
            heights[i] = rise * (0.62 + 0.28 * random.nextDouble());
        }
        heights[leader] = rise;
        v[leader] = 0.68 + 0.1 * random.nextDouble();
        for (final int side : new int[]
        {
            0, count + 1
        })
        {
            u[side] = side == 0 ? -0.25 : 1.25;
            v[side] = 0.72;
            heights[side] = rise * 0.7;
        }
        final Summit[] summits = new Summit[count + 2];
        for (int i = 0; i < summits.length; i++)
        {
            final double pass = i <= count ? rise * (0.09 + 0.2 * random.nextDouble()) : 0;
            summits[i] = new Summit(u[i], v[i], heights[i], pass);
        }
        return summits;
    }

    /**
     * Create the spurs: one under each summit, then one or two anywhere.
     * 
     * @param random The generator of the area.
     * @param rise The height of the highest summit over the valley, in meters.
     * @param summits The summits, the hidden ones included.
     * @return The spurs.
     */
    private static Spur[] createSpurs(RandomSource random, double rise, Summit[] summits)
    {
        final int count = summits.length - 2;
        final Spur[] spurs = new Spur[count + 1 + random.nextInt(2)];
        for (int i = 0; i < spurs.length; i++)
        {
            final double u = i < count ? summits[i + 1].u() : 0.1 + 0.8 * random.nextDouble();
            spurs[i] = new Spur(u,
                                (random.nextDouble() - 0.5) * 0.24,
                                0.26 + 0.22 * random.nextDouble(),
                                new SpurRidge(rise * (0.08 + 0.09 * random.nextDouble()),
                                              0.042 + 0.032 * random.nextDouble(),
                                              random.nextDouble() * PHASE,
                                              5 + 5 * random.nextDouble(),
                                              random.nextDouble() * PHASE));
        }
        return spurs;
    }

    /**
     * Create the side valleys, none to two, each through a pass.
     * 
     * @param random The generator of the area.
     * @param summits The summits, the hidden ones included.
     * @return The side valleys.
     */
    private static SideValley[] createSideValleys(RandomSource random, Summit[] summits)
    {
        final SideValley[] valleys = new SideValley[random.nextInt(3)];
        for (int i = 0; i < valleys.length; i++)
        {
            final int pass = random.nextInt(summits.length - 1);
            valleys[i] = new SideValley(Maths.clamp((summits[pass].u() + summits[pass + 1].u()) / 2, 0.06, 0.94),
                                        (random.nextDouble() - 0.5) * 0.22,
                                        0.42 + 0.3 * random.nextDouble(),
                                        0.04 + 0.035 * random.nextDouble());
        }
        return valleys;
    }

    /**
     * Add the deep valley that lies between two panels of the map.
     * 
     * @param valleys The side valleys.
     * @param fold The fold with the other panel, <code>null</code> for the first one.
     * @return The side valleys, with this one.
     */
    private static SideValley[] addGap(SideValley[] valleys, Fold fold)
    {
        if (fold == null || !fold.hasGap())
        {
            return valleys;
        }
        final SideValley[] all = Arrays.copyOf(valleys, valleys.length + 1);
        all[valleys.length] = new SideValley(fold.getGap(0.17), fold.getGap(1) - fold.getGap(0), 0.86, 0.075);
        return all;
    }

    /**
     * Get the place of the valley line, where the river runs.
     * 
     * @param u The place from left to right.
     * @return The place from front to back.
     */
    double getValley(double u)
    {
        final double line = 0.172 + 0.02 * Maths.sin(u * 4.2 + valleyPhase) + 0.008 * Maths.sin(u * 11 + valleyDetail);
        return fold == null ? line : fold.joinValley(u, line);
    }

    /**
     * Get the height of the valley line, which comes down with the river.
     * 
     * @param u The place from left to right.
     * @return The height over the lowest ground, in meters.
     */
    double getFloor(double u)
    {
        if (fold != null)
        {
            // The same river runs through all the panels.
            return fold.getFirst().getFloor(fold.getFirstU(u, 0.172));
        }
        return 70 * (flowLeft ? u : 1 - u);
    }

    /**
     * Get the summits.
     * 
     * @return The summits, from left to right.
     */
    Summit[] getSummits()
    {
        return summits.clone();
    }

    /**
     * Get the place of the ridge.
     * 
     * @param u The place from left to right.
     * @return The place from front to back.
     */
    double getCrestV(double u)
    {
        return getCrest(u).v();
    }

    /**
     * Get the roughness.
     * 
     * @return The roughness, from 0 for an even face to 1 for a steep and broken one.
     */
    double getRoughness()
    {
        return roughness;
    }

    /**
     * Get the place of the village from left to right.
     * 
     * @return The place.
     */
    double getVillageU()
    {
        return villageU;
    }

    /**
     * Get the place of the village from front to back: at the foot of the face.
     * 
     * @return The place.
     */
    double getVillageV()
    {
        return getValley(villageU) + valleyFloor * 0.5 + 0.018;
    }

    /**
     * Get the height of the ground.
     * 
     * @param u0 The place from left to right.
     * @param v0 The place from front to back.
     * @return The height over the lowest ground, in meters.
     */
    double getHeight(double u0, double v0)
    {
        final double line = getValley(u0);
        final double bend = BEND * Maths.smooth(line + 0.02, line + 0.24, v0);
        final double u = u0 + bend * noise.getFractal(u0 * 2.3 + 7.3, v0 * 2.3 + 1.7, 3) * 2;
        final double v = v0 + 0.8 * bend * noise.getFractal(u0 * 2.3 + 31.4, v0 * 2.3 + 11.9, 3) * 2;
        final double floor = getFloor(u0);
        final double valley = getValley(u);
        if (v < valley)
        {
            return floor + getForeground(u, v, (valley - v) / valley);
        }
        final Crest crest = getCrest(u);
        final double foot = valley + valleyFloor;
        final double climb = v <= crest.v() ? Math.max(0, (v - foot) / (crest.v() - foot)) : 1;
        final double cut = getCut(u, v - valley);
        double height = crest.height() * cut * (v <= crest.v() ? getProfile(climb, u) : getBack(v - crest.v()));
        if (v < crest.v() + 0.03)
        {
            height += getSpurs(u, v, cut);
        }
        // The summits are drawn up, more so when steep slopes are allowed.
        height *= 1 + 0.3 * roughness * Maths.smooth(0.5, 1.0, height / rise);
        final double share = height / (rise * (1 + 0.3 * roughness));
        height += getBand(u0, v0, height, share);
        height += rise * 0.03 * noise.getFractal(u0 * 6, v0 * 6, 4) * Maths.smooth(0, 0.12, climb);
        height += getRibs(u, v, climb) * (0.25 + Maths.smooth(-0.15, 0.3, noise.get(u0 * 2.6 + 8, v0 * 2.6)))
                  * (v <= crest.v() ? 1 : 0.5);
        height += rise * 0.17 * roughness
                  * (noise.getRidged(u0 * 6.5, v0 * 6.5, 4) - 0.42)
                  * Maths.smooth(0.5, 0.9, share);
        return floor + Math.max(0, height);
    }

    /**
     * Find the place of the village, away from the mouth of a side valley.
     * 
     * @param random The generator of the area.
     * @return The place from left to right.
     */
    private double findVillage(RandomSource random)
    {
        double best = -1;
        double place = 0;
        for (int i = 0; i < VILLAGE_TRIES; i++)
        {
            final double u = 0.34 + 0.32 * random.nextDouble();
            double score = random.nextDouble() * 0.3;
            for (final SideValley valley : sideValleys)
            {
                score += Math.min(0.12, Math.abs(u - valley.u()));
            }
            if (score > best)
            {
                best = score;
                place = u;
            }
        }
        return place;
    }

    /**
     * Get the height of the hills in front of the valley.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param distance The distance from the river, from 0 to 1 at the front of the area.
     * @return The height over the river, in meters.
     */
    private double getForeground(double u, double v, double distance)
    {
        final double hill = 0.35
                            + 0.65 * (0.5 + 0.5 * noise.get(u * 3.1 + 3, 9.5))
                            + 0.3 * noise.getFractal(u * 7, v * 7, 3);
        return foreground * Maths.pow(distance, 1.4) * Math.max(0.1, hill) + 4 * noise.getFractal(u * 20, v * 20, 2);
    }

    /**
     * Get the crest over a place.
     * 
     * @param u The place from left to right.
     * @return The crest.
     */
    private Crest getCrest(double u)
    {
        int i = 0;
        while (i < summits.length - 2 && u > summits[i + 1].u())
        {
            i++;
        }
        final Summit left = summits[i];
        final Summit right = summits[i + 1];
        final double share = Maths.clamp((u - left.u()) / (right.u() - left.u()), 0, 1);
        final double eased = Maths.ease(share);
        return new Crest(Maths.mix(left.v(), right.v(), eased),
                         Maths.mix(left.height(), right.height(), eased)
                                                                - left.pass()
                                                                  * Maths.pow(Maths.sin(Math.PI * share), 1.3));
    }

    /**
     * Get the profile of the face: gentle below, steep to the top, with benches.
     * 
     * @param climb The place on the face, from 0 in the valley to 1 on the crest.
     * @param u The place from left to right.
     * @return The height, from 0 to 1.
     */
    private double getProfile(double climb, double u)
    {
        final double phase = benchPhase + 0.7 * noise.get(u * 2.3, 5.5) + 0.3 * noise.get(u * 6.1, 9.2);
        final double wave = Maths.sin(2 * Math.PI * (benchCount * climb + phase)) / (2 * Math.PI * benchCount);
        final double stepped = Maths.clamp(climb + bench * wave * 4 * climb * (1 - climb), 0, 1);
        final double face = even * stepped + (1 - even) * Maths.pow(stepped, 2.4);
        return (1 - access) * face + access * Maths.smooth(0.04, 0.2, climb);
    }

    /**
     * Get the profile behind the crest.
     * 
     * @param distance The distance behind the crest.
     * @return The height, 1 on the crest.
     */
    private static double getBack(double distance)
    {
        final double down = 1 - Math.min(1, distance / 0.2);
        return 1 - 0.42 * (1 - down * down);
    }

    /**
     * Get what the side valleys leave of the height.
     * 
     * @param u The place from left to right.
     * @param distance The distance behind the valley line.
     * @return The share left, from 0 to 1.
     */
    private double getCut(double u, double distance)
    {
        double cut = 1;
        for (final SideValley valley : sideValleys)
        {
            final double side = (u - valley.u() - valley.lean() * distance) / valley.width();
            cut *= 1 - valley.depth() * Maths.exp(-side * side);
        }
        return cut;
    }

    /**
     * Get the height of the spurs.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param cut What the side valleys leave of the height.
     * @return The height, in meters.
     */
    private double getSpurs(double u, double v, double cut)
    {
        double height = 0;
        for (final Spur spur : spurs)
        {
            final double along = (getCrestLine(spur.u()) - v) / spur.length();
            if (along >= -0.15 && along <= 1.1)
            {
                height += spur.getHeight(u, along) * (0.4 + 0.6 * cut);
            }
        }
        return height;
    }

    /**
     * Get the place of the crest from front to back.
     * 
     * @param u The place from left to right.
     * @return The place from front to back.
     */
    private double getCrestLine(double u)
    {
        return getCrest(u).v();
    }

    /**
     * Get how a rock band moves the ground: the slope gathers in steep steps that follow the contours, here and there.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param height The height, in meters.
     * @param share The height, from 0 in the valley to 1 on the highest summit.
     * @return The height to add, in meters.
     */
    private double getBand(double u, double v, double height, double share)
    {
        final double step = rise * 0.21;
        final double level = (height + 1.1 * step * noise.getFractal(u * 3.4 + 3, v * 3.4 + 9, 3)) / step;
        final double band = Math.floor(level);
        final double inside = level - band;
        final double here = Maths.smooth(0.12, 0.45, noise.get(u * 5.3 + 7.1 * band, v * 5.3 + 3.7 * band));
        return step * 0.8 * roughness * roughness * here
               * Maths.smooth(-0.05, 0.22, noise.getFractal(u * 2.7 + 40, v * 2.7 + 13, 2))
               * Maths.smooth(0.12, 0.3, share)
               * (Maths.smooth(0.44, 0.56, inside) - inside);
    }

    /**
     * Get the height of the small ribs between the spurs, stronger to the top.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param climb The place on the face, from 0 in the valley to 1 on the crest.
     * @return The height, in meters.
     */
    private double getRibs(double u, double v, double climb)
    {
        return rise * (0.012 + 0.024 * roughness) * (noise.getRidged(u * 6.3 + 11, v * 6.3 + 4, 3) - 0.4)
               * Maths.smooth(0.2, 0.75, climb);
    }

    /**
     * A summit of the crest.
     * 
     * @param u Its place from left to right.
     * @param v Its place from front to back.
     * @param height Its height over the valley, in meters.
     * @param pass The depth of the pass at its right, in meters.
     */
    record Summit(double u, double v, double height, double pass)
    {
        // Values only.
    }

    /**
     * The crest over a place.
     * 
     * @param v Its place from front to back.
     * @param height Its height over the valley, in meters.
     */
    private record Crest(double v, double height)
    {
        // Values only.
    }

    /**
     * A valley that cuts the massif through a pass.
     * 
     * @param u Its place from left to right at its mouth.
     * @param lean How far it leans to the right on its way.
     * @param depth The share of the height it removes.
     * @param width Its width.
     */
    private record SideValley(double u, double lean, double depth, double width)
    {
        // Values only.
    }

    /**
     * The shape of the ridge of a spur.
     * 
     * @param height Its height, in meters.
     * @param width Its width.
     * @param bend The phase of its bends.
     * @param knolls The number of its knolls, as an angle.
     * @param phase The phase of its knolls.
     */
    private record SpurRidge(double height, double width, double bend, double knolls, double phase)
    {
        // Values only.
    }

    /**
     * A ridge that comes down from the crest to the viewer.
     * 
     * @param u Its place from left to right on the crest.
     * @param lean How far it leans to the right on its way.
     * @param length Its length.
     * @param ridge The shape of its ridge.
     */
    private record Spur(double u, double lean, double length, SpurRidge ridge)
    {
        /**
         * Get the height of the spur at a place.
         * 
         * @param place The place from left to right.
         * @param along The place on the way down, from 0 on the crest to 1 at the end.
         * @return The height, in meters.
         */
        double getHeight(double place, double along)
        {
            final double center = u + lean * along + 0.025 * Maths.sin(along * 5 + ridge.bend());
            final double side = Math.abs(place - center) / (ridge.width() * (0.7 + 0.9 * along));
            if (side > 3)
            {
                return 0;
            }
            return ridge.height()
                   * Maths.smooth(-0.15, 0.08, along)
                   * Maths.pow(Math.max(0, 1 - along), 0.8)
                   * (1 + 0.38 * Maths.sin(along * ridge.knolls() + ridge.phase()))
                   * Maths.exp(-Maths.pow(side, 1.2));
        }
    }
}
