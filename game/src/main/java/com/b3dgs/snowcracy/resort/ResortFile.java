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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Writes a resort in a saved game and reads it back. The town and the summits are not written: they come with the area.
 */
final class ResortFile // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The name in a saved game of: type. */
    private static final String TYPE_KEY = "type";
    /** The name in a saved game of: mode. */
    private static final String MODE_KEY = "mode";
    /** The name in a saved game of: to. */
    private static final String TO_KEY = "to";
    /** The name in a saved game of: x. */
    private static final String X_KEY = "x";
    /** The name in a saved game of: y. */
    private static final String Y_KEY = "y";
    /** The name in a saved game of: mid. */
    private static final String MID_KEY = "mid";
    /** The name in a saved game of: rise. */
    private static final String RISE_KEY = "rise";
    /** The name in a saved game of: grade. */
    private static final String GRADE_KEY = "grade";
    /** The name in a saved game of: xs. */
    private static final String XS_KEY = "xs";
    /** The name in a saved game of: ys. */
    private static final String YS_KEY = "ys";
    /** The name in a saved game of: drop. */
    private static final String DROP_KEY = "drop";
    /** The name in a saved game of: average slope. */
    private static final String AVERAGE_SLOPE_KEY = "averageSlope";
    /** The name in a saved game of: steepest slope. */
    private static final String STEEPEST_SLOPE_KEY = "steepestSlope";
    /** The name in a saved game of: climb. */
    private static final String CLIMB_KEY = "climb";
    /** The name in a saved game of: name. */
    private static final String NAME_KEY = "name";
    /** The name in a saved game of: part. */
    private static final String PART_KEY = "part";
    /** The name of the list of the stations. */
    private static final String STATIONS_KEY = "stations";
    /** The name of the list of the lifts. */
    private static final String LIFTS_KEY = "lifts";
    /** The name of the list of the runs. */
    private static final String RUNS_KEY = "runs";
    /** The name of the list of the snow cannons. */
    private static final String CANNONS_KEY = "cannons";
    /** The name of the list of the cross-country ski trails. */
    private static final String TRAILS_KEY = "trails";
    /** The name of the list of the blasting lines. */
    private static final String BLASTS_KEY = "blasts";
    /** The name of the places where a cable turns or ends. */
    private static final String POINTS_KEY = "points";
    /** The name of the places where charges are dropped. */
    private static final String DROPS_KEY = "drops";
    /** The name of an altitude. */
    private static final String ALTITUDE_KEY = "altitude";
    /** The name of the turn of a lift. */
    private static final String MIDDLE_KEY = "middle";
    /** The name of the start of a run. */
    private static final String START_KEY = "start";
    /** The name of the end of a run. */
    private static final String END_KEY = "end";
    /** The name of a length. */
    private static final String LENGTH_KEY = "length";
    /** The name of a station. */
    private static final String STATION_KEY = "station";
    /** The name of a run. */
    private static final String RUN_KEY = "run";
    /** The name of a lower end. */
    private static final String FROM_KEY = "from";

    /**
     * Write a resort.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    static void write(Resort resort, StateWriter file)
    {
        file.putList(STATIONS_KEY, resort.stations(), ResortFile::write);
        file.putList(LIFTS_KEY, resort.lifts(), ResortFile::write);
        file.putList(RUNS_KEY, resort.runs(), ResortFile::write);
        file.putList(CANNONS_KEY, resort.cannons(), (line, part) ->
        {
            part.put(RUN_KEY, resort.runs().indexOf(resort.getRun(line)));
            part.put(TYPE_KEY, line.type());
            part.put(MODE_KEY, line.mode());
            part.put(FROM_KEY, line.from());
            part.put(TO_KEY, line.to());
        });
        file.putList(TRAILS_KEY, resort.trails(), ResortFile::write);
        file.putList(BLASTS_KEY, resort.blasts(), (line, part) ->
        {
            part.putList(POINTS_KEY, line.points(), ResortFile::write);
            part.putList(DROPS_KEY, line.drops(), ResortFile::write);
            part.put(LENGTH_KEY, line.length());
        });
    }

    /**
     * Read a resort.
     * 
     * @param origin The generated resort of the area, for its town and its summits.
     * @param file What was written.
     * @return The resort.
     * @throws IllegalArgumentException If its parts do not fit together.
     */
    static Resort read(Resort origin, StateReader file)
    {
        final List<Station> stations = new ArrayList<>();
        file.getList(STATIONS_KEY).forEach(part -> stations.add(readStation(part)));
        final List<Lift> lifts = new ArrayList<>();
        file.getList(LIFTS_KEY).forEach(part -> lifts.add(readLift(part, stations.size())));
        final List<StateReader> parts = file.getList(RUNS_KEY);
        final List<Run> runs = new ArrayList<>();
        parts.forEach(part -> runs.add(readRun(part, stations.size(), parts.size())));
        final List<CannonLine> cannons = new ArrayList<>();
        file.getList(CANNONS_KEY).forEach(part -> cannons.add(readCannons(part, runs)));
        final List<NordicTrail> trails = new ArrayList<>();
        file.getList(TRAILS_KEY).forEach(part -> trails.add(readTrail(part)));
        final List<BlastLine> blasts = new ArrayList<>();
        file.getList(BLASTS_KEY).forEach(part -> blasts.add(readBlast(part)));
        if (stations.isEmpty())
        {
            throw new IllegalArgumentException("No station");
        }
        return new Resort(origin.name(),
                          stations,
                          lifts,
                          runs,
                          Service.create(stations, lifts),
                          origin.town(),
                          origin.peaks(),
                          cannons,
                          trails,
                          blasts);
    }

    /**
     * Write a station.
     * 
     * @param station The station.
     * @param part Where to write.
     */
    private static void write(Station station, StateWriter part)
    {
        part.put(X_KEY, station.x());
        part.put(Y_KEY, station.y());
        part.put(ALTITUDE_KEY, station.altitude());
    }

    /**
     * Read a station.
     * 
     * @param part What was written.
     * @return The station.
     */
    private static Station readStation(StateReader part)
    {
        return new Station(part.getDouble(X_KEY, 0), part.getDouble(Y_KEY, 0), part.getDouble(ALTITUDE_KEY, 0));
    }

    /**
     * Write a lift.
     * 
     * @param lift The lift.
     * @param part Where to write.
     */
    private static void write(Lift lift, StateWriter part)
    {
        write(lift.name(), part);
        part.put(TYPE_KEY, lift.type());
        part.put(FROM_KEY, lift.from());
        part.put(TO_KEY, lift.to());
        if (lift.middle() != null)
        {
            part.putPart(MIDDLE_KEY, middle -> write(lift.middle(), middle));
        }
        part.put(MID_KEY, lift.mid());
        part.put(LENGTH_KEY, lift.length());
        part.put(RISE_KEY, lift.rise());
    }

    /**
     * Read a lift.
     * 
     * @param part What was written.
     * @param stations The count of stations.
     * @return The lift.
     */
    private static Lift readLift(StateReader part, int stations)
    {
        return new Lift(readName(part),
                        part.getEnum(TYPE_KEY, LiftType.PLATTER),
                        check(part.getInt(FROM_KEY, RunEnd.NONE), 0, stations),
                        check(part.getInt(TO_KEY, RunEnd.NONE), 0, stations),
                        part.has(MIDDLE_KEY) ? readStation(part.getPart(MIDDLE_KEY)) : null,
                        check(part.getInt(MID_KEY, RunEnd.NONE), RunEnd.NONE, stations),
                        part.getDouble(LENGTH_KEY, 0),
                        part.getDouble(RISE_KEY, 0));
    }

    /**
     * Write a run.
     * 
     * @param run The run.
     * @param part Where to write.
     */
    private static void write(Run run, StateWriter part)
    {
        write(run.name(), part);
        part.put(GRADE_KEY, run.grade());
        part.putPart(START_KEY, end -> write(run.start(), end));
        part.putPart(END_KEY, end -> write(run.end(), end));
        write(run.path(), part);
        part.put(LENGTH_KEY, run.profile().length());
        part.put(DROP_KEY, run.profile().drop());
        part.put(AVERAGE_SLOPE_KEY, run.profile().averageSlope());
        part.put(STEEPEST_SLOPE_KEY, run.profile().steepestSlope());
        part.put(CLIMB_KEY, run.profile().climb());
    }

    /**
     * Write a line.
     * 
     * @param path The line.
     * @param part Where to write.
     */
    private static void write(Path path, StateWriter part)
    {
        final double[] xs = new double[path.size()];
        final double[] ys = new double[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = path.getX(i);
            ys[i] = path.getY(i);
        }
        part.put(XS_KEY, xs);
        part.put(YS_KEY, ys);
    }

    /**
     * Read a line.
     * 
     * @param part What was written.
     * @return The line.
     * @throws IllegalArgumentException If it is not one.
     */
    private static Path readPath(StateReader part)
    {
        final double[] xs = part.getDoubles(XS_KEY);
        final double[] ys = part.getDoubles(YS_KEY);
        if (xs.length < 2 || xs.length != ys.length)
        {
            throw new IllegalArgumentException("A line of " + xs.length + " by " + ys.length + " points");
        }
        return new Path(xs, ys);
    }

    /**
     * Write a cross-country ski trail.
     * 
     * @param trail The trail.
     * @param part Where to write.
     */
    private static void write(NordicTrail trail, StateWriter part)
    {
        write(trail.name(), part);
        write(trail.path(), part);
        part.put(LENGTH_KEY, trail.length());
        part.put(CLIMB_KEY, trail.climb());
    }

    /**
     * Read a cross-country ski trail.
     * 
     * @param part What was written.
     * @return The trail.
     */
    private static NordicTrail readTrail(StateReader part)
    {
        return new NordicTrail(readName(part),
                               readPath(part),
                               part.getDouble(LENGTH_KEY, 0),
                               part.getDouble(CLIMB_KEY, 0));
    }

    /**
     * Read a blasting line.
     * 
     * @param part What was written.
     * @return The line.
     * @throws IllegalArgumentException If it is not one.
     */
    private static BlastLine readBlast(StateReader part)
    {
        final List<Station> points = new ArrayList<>();
        part.getList(POINTS_KEY).forEach(point -> points.add(readStation(point)));
        final List<Station> drops = new ArrayList<>();
        part.getList(DROPS_KEY).forEach(drop -> drops.add(readStation(drop)));
        if (points.size() < 2)
        {
            throw new IllegalArgumentException("A blasting line with " + points.size() + " places");
        }
        return new BlastLine(points, drops, part.getDouble(LENGTH_KEY, 0));
    }

    /**
     * Read a run.
     * 
     * @param part What was written.
     * @param stations The count of stations.
     * @param runs The count of runs.
     * @return The run.
     */
    private static Run readRun(StateReader part, int stations, int runs)
    {
        final Path path = readPath(part);
        final RunProfile profile = new RunProfile(part.getDouble(LENGTH_KEY, 0),
                                                  part.getDouble(DROP_KEY, 0),
                                                  part.getDouble(AVERAGE_SLOPE_KEY, 0),
                                                  part.getDouble(STEEPEST_SLOPE_KEY, 0),
                                                  part.getDouble(CLIMB_KEY, 0));
        return new Run(readName(part),
                       part.getEnum(GRADE_KEY, profile.getSuggestedGrade()),
                       readEnd(part.getPart(START_KEY), stations, runs),
                       readEnd(part.getPart(END_KEY), stations, runs),
                       path,
                       profile);
    }

    /**
     * Write an end of a run.
     * 
     * @param end The end.
     * @param part Where to write.
     */
    private static void write(RunEnd end, StateWriter part)
    {
        part.put(STATION_KEY, end.station());
        part.put(RUN_KEY, end.run());
    }

    /**
     * Read an end of a run.
     * 
     * @param part What was written.
     * @param stations The count of stations.
     * @param runs The count of runs.
     * @return The end.
     */
    private static RunEnd readEnd(StateReader part, int stations, int runs)
    {
        return new RunEnd(check(part.getInt(STATION_KEY, RunEnd.NONE), RunEnd.NONE, stations),
                          check(part.getInt(RUN_KEY, RunEnd.NONE), RunEnd.NONE, runs));
    }

    /**
     * Read snow cannons.
     * 
     * @param part What was written.
     * @param runs The runs.
     * @return The snow cannons.
     */
    private static CannonLine readCannons(StateReader part, List<Run> runs)
    {
        final Path path = runs.get(check(part.getInt(RUN_KEY, RunEnd.NONE), 0, runs.size())).path();
        return new CannonLine(part.getEnum(TYPE_KEY, CannonType.LANCE),
                              part.getEnum(MODE_KEY, CannonMode.AUTOMATIC),
                              path,
                              check(part.getInt(FROM_KEY, 0), 0, path.size()),
                              check(part.getInt(TO_KEY, 0), 0, path.size()));
    }

    /**
     * Write a name.
     * 
     * @param name The name.
     * @param part Where to write.
     */
    private static void write(Text name, StateWriter part)
    {
        part.put(NAME_KEY, name.key());
        part.put(PART_KEY, name.part());
    }

    /**
     * Read a name.
     * 
     * @param part What was written.
     * @return The name.
     */
    private static Text readName(StateReader part)
    {
        return new Text(part.getText(NAME_KEY, ""), part.getText(PART_KEY, ""));
    }

    /**
     * Check an index.
     * 
     * @param index The index.
     * @param least The least one.
     * @param count The first one too large.
     * @return The index.
     * @throws IllegalArgumentException If it is out of them.
     */
    private static int check(int index, int least, int count)
    {
        if (index < least || index >= count)
        {
            throw new IllegalArgumentException("Index " + index + " out of " + count);
        }
        return index;
    }

    /**
     * Private constructor.
     */
    private ResortFile()
    {
        throw new UnsupportedOperationException();
    }
}
