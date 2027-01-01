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
package com.b3dgs.snowcracy.town;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;

/**
 * Makes the town of the start: its streets, and its buildings along them. The same area always has the same.
 */
final class TownFounder
{
    /** The buildings, in the order they are placed: those of a village, and those of a whole town. */
    private static final List<Lot> LOTS = List.of(new Lot(StructureType.RESIDENCE, 1, 6),
                                                  new Lot(StructureType.HOTEL, 0, 2),
                                                  new Lot(StructureType.GARAGE, 0, 1),
                                                  new Lot(StructureType.CAR_PARK, 2, 3),
                                                  new Lot(StructureType.ICE_RINK, 0, 1),
                                                  new Lot(StructureType.BUS_STATION, 0, 1),
                                                  new Lot(StructureType.FOOD_SHOP, 1, 4),
                                                  new Lot(StructureType.CHURCH, 1, 1),
                                                  new Lot(StructureType.RESTAURANT, 2, 8),
                                                  new Lot(StructureType.BAR, 1, 4),
                                                  new Lot(StructureType.SKI_RENTAL, 1, 5),
                                                  new Lot(StructureType.SKI_SCHOOL, 1, 2),
                                                  new Lot(StructureType.CHALETS, 16, 16));
    /** The row of the high street. */
    private static final int HIGH = 34;
    /** The cells of the high street before the road of the valley. */
    private static final int HIGH_BEFORE = 11;
    /** The cells of the high street after it. */
    private static final int HIGH_AFTER = 7;
    /** The row of the low street. */
    private static final int LOW = 25;
    /** The cells of the low street before the road of the valley. */
    private static final int LOW_BEFORE = 9;
    /** The cells of the low street after it. */
    private static final int LOW_AFTER = 7;
    /** The columns between the street of the lifts and the road of the valley. */
    private static final int LIFTS = 7;
    /** The last row of the street of the lifts. */
    private static final int LIFTS_TOP = 37;
    /** The columns between the middle of the town and the road of the valley. */
    private static final int CENTRE = 3;
    /** The row of the middle of the town. */
    private static final int MIDDLE = 31;
    /** How far from the middle chance can put a building, in cells. */
    private static final double SPREAD = 9;

    /** The ground. */
    private final TownGround ground;
    /** The random numbers. */
    private final RandomSource random;

    /**
     * Create the founder.
     * 
     * @param ground The ground.
     */
    TownFounder(TownGround ground)
    {
        super();
        this.ground = ground;
        random = new RandomSource(ground.getSeed());
    }

    /**
     * Make the town.
     * 
     * @param development How much of a whole town it is, from 0 for a village to 1.
     * @return The town.
     */
    TownPlan found(double development)
    {
        final int road = ground.getRoad();
        final Structure lifts = new Structure(StructureType.LIFT_STATION, road - LIFTS - 1, LIFTS_TOP + 1);
        TownPlan plan = new TownPlan(createStreets(development > 0), List.of(lifts));
        for (final Lot lot : LOTS)
        {
            for (int i = 0; i < lot.getCount(development); i++)
            {
                plan = place(plan, lot.type);
            }
        }
        return plan;
    }

    /**
     * Make the streets.
     * 
     * @param developed Whether there are more of them.
     * @return Their cells.
     */
    private List<Cell> createStreets(boolean developed)
    {
        final int road = ground.getRoad();
        final List<Cell> streets = new ArrayList<>();
        for (int ty = 0; ty < TownGround.SIZE; ty++)
        {
            streets.add(new Cell(road, ty));
        }
        for (int tx = road - HIGH_BEFORE; tx <= road + HIGH_AFTER; tx++)
        {
            add(streets, tx, HIGH);
        }
        for (int ty = developed ? LOW : HIGH; ty <= LIFTS_TOP; ty++)
        {
            add(streets, road - LIFTS, ty);
        }
        for (int tx = road - LOW_BEFORE; developed && tx <= road + LOW_AFTER; tx++)
        {
            add(streets, tx, LOW);
        }
        return streets;
    }

    /**
     * Add a cell to the streets, unless it is in the forest.
     * 
     * @param streets The streets.
     * @param tx The column.
     * @param ty The row.
     */
    private void add(List<Cell> streets, int tx, int ty)
    {
        if (ground.isBuildable(tx, ty))
        {
            streets.add(new Cell(tx, ty));
        }
    }

    /**
     * Place a building where there is room for it along a street, more often near the middle of the town.
     * 
     * @param plan The town.
     * @param type The type of the building.
     * @return The town with it, or the same one without any room.
     */
    private TownPlan place(TownPlan plan, StructureType type)
    {
        Structure best = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < TownGround.SIZE * TownGround.SIZE; i++)
        {
            final Structure lot = new Structure(type, i % TownGround.SIZE, i / TownGround.SIZE);
            if (ground.isBuildable(lot.tx(), lot.ty()) && plan.isFree(lot.tx(), lot.ty()))
            {
                final double far = Math.abs(lot.tx() - ground.getRoad() + CENTRE) + Math.abs(lot.ty() - MIDDLE)
                                   + SPREAD * random.nextDouble();
                if (far < least && TownEditor.findProblem(ground, plan, lot) == TownProblem.NONE)
                {
                    least = far;
                    best = lot;
                }
            }
        }
        return best == null ? plan : plan.with(best);
    }

    /**
     * Find the place of a garage for groomers: along a street, as near as possible to the lifts.
     * 
     * @param plan The town as it will be.
     * @param built The town as it is.
     * @return The garage, <code>null</code> without any room.
     */
    Structure findGarage(TownPlan plan, TownPlan built)
    {
        final int lifts = ground.getRoad() - LIFTS;
        Structure best = null;
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < TownGround.SIZE * TownGround.SIZE; i++)
        {
            final Structure lot = new Structure(StructureType.GROOMER_GARAGE,
                                                i % TownGround.SIZE,
                                                i / TownGround.SIZE);
            final int far = Math.abs(lot.tx() - lifts) + Math.abs(lot.ty() - LIFTS_TOP);
            if (far < least
                && TownEditor.findProblem(ground, plan, lot) == TownProblem.NONE
                && TownEditor.findProblem(ground, built, lot) == TownProblem.NONE)
            {
                least = far;
                best = lot;
            }
        }
        return best;
    }

    /**
     * Some buildings of a type.
     * 
     * @param type The type.
     * @param village Their number in a village.
     * @param town Their number in a whole town.
     */
    private record Lot(StructureType type, int village, int town)
    {
        /**
         * Get their number.
         * 
         * @param development How much of a whole town it is, from 0 to 1.
         * @return The number of buildings.
         */
        private int getCount(double development)
        {
            return village + (int) Math.round((town - village) * development);
        }
    }
}
