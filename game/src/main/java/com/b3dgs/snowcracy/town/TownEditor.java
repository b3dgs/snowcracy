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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.LongPredicate;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The town of a resort, which the player changes. What is planned is built when the winter starts; until then it offers
 * nothing. What is removed is gone at once.
 */
public final class TownEditor // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The name of what tells that the player changed the town in a saved game. */
    private static final String CHANGED_KEY = "changed";
    /** The name of the buildings in a saved game. */
    private static final String STRUCTURES_KEY = "structures";
    /** The name of the type of a building in a saved game. */
    private static final String TYPE_KEY = "type";
    /** The name of the column of a building in a saved game. */
    private static final String X_KEY = "x";
    /** The name of the row of a building in a saved game. */
    private static final String Y_KEY = "y";
    /** The name of what tells that a building is built in a saved game. */
    private static final String BUILT_KEY = "built";
    /** The name of the roads built in a saved game. */
    private static final String ROADS_KEY = "roads";
    /** The name of the roads planned in a saved game. */
    private static final String PLANNED_ROADS_KEY = "planned_roads";

    /** The ground. */
    private final TownGround ground;
    /** What things cost and offer. */
    private final TownRules rules;
    /** The towns before each change, the last one first. */
    private final Deque<TownPlan> past = new ArrayDeque<>();
    /** Tells whether something more can be paid. */
    private LongPredicate purse = cost -> true;
    /** Whether the player changed something before the last works. */
    private boolean changed;
    /** The town as it will be. */
    private TownPlan plan;
    /** The town at the last works: what is also in the plan is built. */
    private TownPlan built;
    /** What the town offers. */
    private Amenities amenities;
    /** The roads that are not built yet. */
    private List<Cell> plannedRoads = List.of();
    /** Counts the changes. */
    private int changes;

    /**
     * Create the town of the start.
     * 
     * @param seed The seed of the area.
     * @param rules What things cost and offer.
     * @param development How much of a whole town it is, from 0 for a village to 1.
     */
    public TownEditor(long seed, TownRules rules, double development)
    {
        super();
        ground = new TownGround(seed);
        this.rules = rules;
        found(development);
    }

    /**
     * Start again with the town of the start.
     * 
     * @param development How much of a whole town it is, from 0 for a village to 1.
     */
    public void found(double development)
    {
        built = new TownFounder(ground).found(development);
        changed = false;
        past.clear();
        show(built);
    }

    /**
     * Set what pays for the changes. Without it, everything can be planned.
     * 
     * @param payer Tells whether more can be paid than what is already planned, in Flakes.
     */
    public void setPurse(LongPredicate payer)
    {
        purse = payer;
    }

    /**
     * Get the ground.
     * 
     * @return The ground.
     */
    public TownGround getGround()
    {
        return ground;
    }

    /**
     * Get what things cost and offer.
     * 
     * @return The rules.
     */
    public TownRules getRules()
    {
        return rules;
    }

    /**
     * Get the town as it will be.
     * 
     * @return The town, after the last change.
     */
    public TownPlan getPlan()
    {
        return plan;
    }

    /**
     * Get what the town offers today.
     * 
     * @return What is built offers.
     */
    public Amenities getAmenities()
    {
        return amenities;
    }

    /**
     * Get the count of the changes, to show the town again only then.
     * 
     * @return The count.
     */
    public int getChanges()
    {
        return changes;
    }

    /**
     * Tell whether a building is built.
     * 
     * @param structure A building of the plan.
     * @return <code>false</code> if it is only planned.
     */
    public boolean isBuilt(Structure structure)
    {
        return structure.equals(built.getStructure(structure.tx(), structure.ty()));
    }

    /**
     * Tell whether a road is built.
     * 
     * @param tx The column of a road of the plan.
     * @param ty Its row.
     * @return <code>false</code> if it is only planned.
     */
    public boolean isRoadBuilt(int tx, int ty)
    {
        return built.isRoad(tx, ty);
    }

    /**
     * Get the roads that are only planned.
     * 
     * @return Their cells.
     */
    public List<Cell> getPlannedRoads()
    {
        return plannedRoads;
    }

    /**
     * Get what the works will cost.
     * 
     * @return The cost of what is not built yet, in Flakes.
     */
    public long getPlanned()
    {
        return getCost(plan, false);
    }

    /**
     * Get what the built part of the town cost.
     * 
     * @return The cost, in Flakes.
     */
    public long getValue()
    {
        return getCost(plan, true);
    }

    /**
     * Tell why a building cannot be planned.
     * 
     * @param structure The building.
     * @return The problem.
     */
    public TownProblem check(Structure structure)
    {
        final TownProblem problem = findProblem(ground, plan, structure);
        if (problem == TownProblem.NONE && !isPayable(plan.with(structure)))
        {
            return TownProblem.MONEY;
        }
        return problem;
    }

    /**
     * Plan a building.
     * 
     * @param structure The building.
     * @return <code>false</code> if the town cannot take it, or if it is a landmark: nothing changes.
     */
    public boolean add(Structure structure)
    {
        final boolean possible = !structure.type().isLandmark() && check(structure) == TownProblem.NONE;
        if (possible)
        {
            change(plan.with(structure));
        }
        return possible;
    }

    /**
     * Draw a road, along a row then a column or the other way.
     * 
     * @param from Its first cell.
     * @param to Its last cell.
     * @return The road, the way that can be planned if there is one.
     */
    public RoadDraft draftRoad(Cell from, Cell to)
    {
        final RoadDraft first = draft(getWay(from, to, true));
        final RoadDraft second = draft(getWay(from, to, false));
        return first.problem() != TownProblem.NONE && second.problem() == TownProblem.NONE ? second : first;
    }

    /**
     * Plan a road.
     * 
     * @param draft The road.
     * @return <code>false</code> if the town cannot take it: nothing changes.
     */
    public boolean add(RoadDraft draft)
    {
        final boolean possible = draft(draft.cells()).problem() == TownProblem.NONE;
        if (possible)
        {
            change(plan.with(draft.cells()));
        }
        return possible;
    }

    /**
     * Tell why what a cell holds cannot be removed.
     * 
     * @param tx The column.
     * @param ty The row.
     * @param works Whether it is the works season, when what is built can be removed.
     * @return The problem.
     */
    public TownProblem checkRemoval(int tx, int ty, boolean works)
    {
        final Structure structure = plan.getStructure(tx, ty);
        final TownProblem problem;
        if (plan.isRoad(tx, ty))
        {
            problem = checkRoadRemoval(tx, ty, works);
        }
        else if (structure == null)
        {
            problem = TownProblem.OUTSIDE;
        }
        else if (structure.type().isLandmark())
        {
            problem = TownProblem.LANDMARK;
        }
        else
        {
            problem = works || !isBuilt(structure) ? TownProblem.NONE : TownProblem.BUILT;
        }
        return problem;
    }

    /**
     * Tell why a road cannot be removed.
     * 
     * @param tx The column of its cell.
     * @param ty The row of its cell.
     * @param works Whether it is the works season.
     * @return The problem.
     */
    private TownProblem checkRoadRemoval(int tx, int ty, boolean works)
    {
        final TownProblem problem;
        if (tx == ground.getRoad())
        {
            problem = TownProblem.LANDMARK;
        }
        else if (!works && isRoadBuilt(tx, ty))
        {
            problem = TownProblem.BUILT;
        }
        else
        {
            problem = plan.without(tx, ty).isLinked(ground.getRoad()) ? TownProblem.NONE : TownProblem.CUTS;
        }
        return problem;
    }

    /**
     * Remove what a cell holds. Nothing is given back.
     * 
     * @param tx The column.
     * @param ty The row.
     * @param works Whether it is the works season.
     * @return <code>false</code> if the town cannot lose it: nothing changes.
     */
    public boolean remove(int tx, int ty, boolean works)
    {
        final boolean possible = checkRemoval(tx, ty, works) == TownProblem.NONE;
        if (possible)
        {
            change(plan.without(tx, ty));
        }
        return possible;
    }

    /**
     * Tell whether there is a change to undo.
     * 
     * @return <code>true</code> if there is one.
     */
    public boolean isUndoable()
    {
        return !past.isEmpty();
    }

    /**
     * Tell whether the town is not the one of the start any more.
     * 
     * @return <code>true</code> if the player would lose something.
     */
    public boolean isChanged()
    {
        return changed || !past.isEmpty();
    }

    /**
     * Undo the last change, if any.
     */
    public void undo()
    {
        if (!past.isEmpty())
        {
            show(past.pop());
        }
    }

    /**
     * Build what is planned, for good.
     */
    public void build()
    {
        changed = isChanged();
        built = plan;
        past.clear();
        show(plan);
    }

    /**
     * Write the town for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(CHANGED_KEY, isChanged());
        file.putList(STRUCTURES_KEY, plan.getStructures(), (structure, part) ->
        {
            part.put(TYPE_KEY, structure.type());
            part.put(X_KEY, structure.tx());
            part.put(Y_KEY, structure.ty());
            part.put(BUILT_KEY, isBuilt(structure));
        });
        file.put(ROADS_KEY, getRoads(true));
        file.put(PLANNED_ROADS_KEY, getRoads(false));
    }

    /**
     * Read the town again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        final List<Structure> all = new ArrayList<>();
        final List<Structure> done = new ArrayList<>();
        for (final StateReader part : file.getList(STRUCTURES_KEY))
        {
            final Structure structure = new Structure(part.getEnum(TYPE_KEY, StructureType.CHALETS),
                                                      part.getInt(X_KEY, 0),
                                                      part.getInt(Y_KEY, 0));
            all.add(structure);
            if (part.getBoolean(BUILT_KEY, true))
            {
                done.add(structure);
            }
        }
        final List<Cell> doneRoads = getCells(file.getInts(ROADS_KEY));
        final List<Cell> roads = new ArrayList<>(doneRoads);
        roads.addAll(getCells(file.getInts(PLANNED_ROADS_KEY)));
        final TownPlan next = new TownPlan(roads, all);
        if (!next.isLinked(ground.getRoad()))
        {
            throw new IllegalArgumentException("The saved town is not on the road of the valley");
        }
        built = new TownPlan(doneRoads, done);
        changed = file.getBoolean(CHANGED_KEY, true);
        past.clear();
        show(next);
    }

    /**
     * Tell why a building cannot stand somewhere.
     * 
     * @param ground The ground.
     * @param plan The town.
     * @param structure The building.
     * @return The problem.
     */
    static TownProblem findProblem(TownGround ground, TownPlan plan, Structure structure)
    {
        boolean inside = true;
        boolean free = true;
        for (final Cell cell : structure.getCells())
        {
            final boolean open = plan.isFree(cell.tx(), cell.ty());
            free &= open || !TownGround.isInside(cell.tx(), cell.ty());
            // A road or a building is there, even on ground nothing else can take.
            inside &= !open && TownGround.isInside(cell.tx(), cell.ty()) || ground.isBuildable(cell.tx(), cell.ty());
        }
        final TownProblem problem;
        if (!inside)
        {
            problem = TownProblem.OUTSIDE;
        }
        else if (!free)
        {
            problem = TownProblem.OCCUPIED;
        }
        else
        {
            problem = plan.isServed(structure) ? TownProblem.NONE : TownProblem.NO_ROAD;
        }
        return problem;
    }

    /**
     * Get the cells of a road with one corner.
     * 
     * @param from Its first cell.
     * @param to Its last cell.
     * @param columns Whether it goes along the columns first.
     * @return The cells.
     */
    private static List<Cell> getWay(Cell from, Cell to, boolean columns)
    {
        final List<Cell> cells = new ArrayList<>();
        final Cell corner = columns ? new Cell(from.tx(), to.ty()) : new Cell(to.tx(), from.ty());
        Cell cell = from;
        cells.add(cell);
        while (!cell.equals(to))
        {
            final Cell goal = cells.contains(corner) ? to : corner;
            cell = new Cell(cell.tx() + Integer.signum(goal.tx() - cell.tx()),
                            cell.ty() + Integer.signum(goal.ty() - cell.ty()));
            cells.add(cell);
        }
        return cells;
    }

    /**
     * Measure a road and check it.
     * 
     * @param cells Its cells.
     * @return The road.
     */
    private RoadDraft draft(List<Cell> cells)
    {
        long cost = 0;
        TownProblem problem = TownProblem.NONE;
        for (final Cell cell : cells)
        {
            if (!plan.isRoad(cell.tx(), cell.ty()))
            {
                cost += built.isRoad(cell.tx(), cell.ty()) ? 0 : rules.road();
                if (!ground.isBuildable(cell.tx(), cell.ty()))
                {
                    problem = TownProblem.OUTSIDE;
                }
                else if (!plan.isFree(cell.tx(), cell.ty()) && problem == TownProblem.NONE)
                {
                    problem = TownProblem.OCCUPIED;
                }
            }
        }
        if (problem == TownProblem.NONE)
        {
            final TownPlan next = plan.with(cells);
            if (!next.isLinked(ground.getRoad()))
            {
                problem = TownProblem.NO_ROAD;
            }
            else if (!isPayable(next))
            {
                problem = TownProblem.MONEY;
            }
        }
        return new RoadDraft(cells, cost, problem);
    }

    /**
     * Tell whether a change can be paid. One that costs nothing more always can.
     * 
     * @param next The town after it.
     * @return <code>true</code> if it can.
     */
    private boolean isPayable(TownPlan next)
    {
        final long more = getCost(next, false) - getPlanned();
        return more <= 0 || purse.test(more);
    }

    /**
     * Get what a part of a town costs.
     * 
     * @param town The town.
     * @param done Whether to count what is built, or what is not.
     * @return The cost, in Flakes.
     */
    private long getCost(TownPlan town, boolean done)
    {
        long cost = 0;
        for (final Structure structure : town.getStructures())
        {
            cost += isBuilt(structure) == done ? rules.getPrice(structure.type()) : 0;
        }
        for (final Cell cell : town.getRoads())
        {
            // The road of the valley is not the one of the resort.
            cost += cell.tx() != ground.getRoad() && isRoadBuilt(cell.tx(), cell.ty()) == done ? rules.road() : 0;
        }
        return cost;
    }

    /**
     * Get the roads of the plan.
     * 
     * @param done Whether to get those that are built, or the others.
     * @return The index of their cells.
     */
    private int[] getRoads(boolean done)
    {
        return plan.getRoads()
                   .stream()
                   .filter(cell -> isRoadBuilt(cell.tx(), cell.ty()) == done)
                   .mapToInt(cell -> cell.ty() * TownGround.SIZE + cell.tx())
                   .toArray();
    }

    /**
     * Get cells from their index.
     * 
     * @param indexes The indexes.
     * @return The cells.
     */
    private static List<Cell> getCells(int... indexes)
    {
        final List<Cell> cells = new ArrayList<>();
        for (final int index : indexes)
        {
            cells.add(new Cell(index % TownGround.SIZE, index / TownGround.SIZE));
        }
        return cells;
    }

    /**
     * Take a change.
     * 
     * @param next The town after it.
     */
    private void change(TownPlan next)
    {
        past.push(plan);
        show(next);
    }

    /**
     * Take a town.
     * 
     * @param next The town.
     */
    private void show(TownPlan next)
    {
        plan = next;
        final List<Structure> open = new ArrayList<>();
        for (final Structure structure : next.getStructures())
        {
            if (isBuilt(structure))
            {
                open.add(structure);
            }
        }
        amenities = new Amenities(open, rules);
        final List<Cell> roads = new ArrayList<>();
        for (final Cell cell : next.getRoads())
        {
            if (!isRoadBuilt(cell.tx(), cell.ty()))
            {
                roads.add(cell);
            }
        }
        plannedRoads = roads;
        changes++;
    }
}
