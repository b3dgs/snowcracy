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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.school.BadgeBook;
import com.b3dgs.snowcracy.school.Course;
import com.b3dgs.snowcracy.school.Ground;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.school.SchoolDay;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.Amenities;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * The visitors of the resort, day after day: who comes according to the snow, the weather, the holidays and what is
 * told of the resort, and what they think when they go home. The same area always has the same visitors.
 */
public final class Visitors // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** The name of the reputation in a saved game. */
    private static final String REPUTATION_KEY = "reputation";
    /** The name of the number of the last party in a saved game. */
    private static final String NEXT_KEY = "next";
    /** The name of the figures of the season in a saved game. */
    private static final String ATTENDANCE_KEY = "attendance";
    /** The name of the parties in a saved game. */
    private static final String PARTIES_KEY = "parties";
    /** The name of the badges in a saved game. */
    private static final String BADGES_KEY = "badges";
    /** Makes the numbers of the lessons other than those of the snowboards. */
    private static final long LEARNING = 7_368_787;
    /** Makes the numbers of the riders other than those of the lessons. */
    private static final long PARK_SEED = 6_700_417;
    /** The names a party can have, for families and for the others. */
    public static final int NAMES = 24;
    /** The best reputation. */
    public static final double BEST = 100;
    /** The levels. */
    private static final SkiLevel[] LEVELS = SkiLevel.values();
    /** Makes the seed of the visitors other than the ones of the area and of its weather. */
    private static final long SPREAD = 15_485_863;
    /** Added to this seed. */
    private static final long SHIFT = 97;
    /** The share of the missing people who come to stay on a Saturday. */
    private static final double CHANGE = 0.9;
    /** The share of them on another day. */
    private static final double SMALL_CHANGE = 0.06;
    /** The parties that stay a week when they come on a Saturday. */
    private static final double WEEKS = 0.75;
    /** The shortest stay. */
    private static final int SHORT = 2;
    /** What draws people to the worst resort. */
    private static final double UNKNOWN = 0.4;
    /** What a perfect reputation adds. */
    private static final double FAME = 1.2;
    /** The most the people of a day change the reputation. */
    private static final double QUICKEST = 0.2;
    /** The skiers of the rate of accidents. */
    private static final double THOUSAND = 1000;
    /** What the people who come for a day spend against the others. */
    private static final double DAY_WEALTH = 0.7;
    /** What budgets are rounded to, in Flakes. */
    private static final int ROUND = 5;
    /** The share of the day skiers spend away from their resort when the others are far larger. */
    private static final double CURIOUS = 0.6;
    /** The hours in which skiers cross to another resort. */
    private static final double CROSSING = 3;

    /** What they follow. */
    private final VisitorRules rules;
    /** The ground. */
    private final Terrain terrain;
    /** The random numbers. */
    private final RandomSource random;
    /** The random numbers of the snowboards. */
    private final RandomSource boards;
    /** What the random numbers of each day are drawn from. */
    private final long seed;
    /** The parties in the resort. */
    private final List<Party> parties = new ArrayList<>();
    /** What the skiers follow, <code>null</code> before the first day. */
    private Trails trails;
    /** Where they go. */
    private Traffic traffic;
    /** What they think of the day. */
    private DayJudge judge;
    /** How crowded the resort is. */
    private DayCrowding crowding;
    /** The resorts linked to this one today. */
    private List<Beside> beside = List.of();
    /** What the town can offer. */
    private Amenities amenities = Amenities.ENDLESS;
    /** What it offers today, <code>null</code> before the first day. */
    private TownDay town;
    /** The visitors in a few numbers. */
    private Summary summary = new Summary(parties);
    /** The visitors of the winter. */
    private Attendance attendance = new Attendance();
    /** What is told of the resort, from 0 to 100. */
    private double reputation;
    /** What those who come for the day are multiplied by. */
    private double dayFactor = 1;
    /** What those who come to stay are multiplied by. */
    private double stayFactor = 1;
    /** Brings the visitors, <code>null</code> to let all those come who find a place in the town. */
    private Way way;
    /** The random numbers of the lessons. */
    private final RandomSource choices;
    /** The badges of the ski school. */
    private final BadgeBook badges = new BadgeBook();
    /** The ski school today. */
    private SchoolDay school;
    /** The snowpark today. */
    private ParkDay park = ParkDay.NONE;
    /** How much the evening pleases those who stay. */
    private double evening;
    /** What the cross-country ski trails add to a day without any lift. */
    private double gliding;
    /** The number of the next party. */
    private int next;

    /**
     * Create the visitors: nobody is there.
     * 
     * @param rules What they follow.
     * @param terrain The ground.
     */
    public Visitors(VisitorRules rules, Terrain terrain)
    {
        super();
        this.rules = rules;
        this.terrain = terrain;
        seed = terrain.getSettings().seed() * SPREAD + SHIFT;
        random = new RandomSource(seed);
        boards = new RandomSource(seed);
        choices = new RandomSource(seed);
        school = new SchoolDay(rules.school(), new Ground(Set.of(), false));
        reputation = rules.opinion().start();
    }

    /**
     * Set what the town offers. Without it, nobody ever misses anything.
     * 
     * @param offered What it offers.
     */
    public void setAmenities(Amenities offered)
    {
        amenities = offered;
    }

    /**
     * Set what brings the visitors. Without it, all those come who find a place in the town.
     * 
     * @param road Brings them.
     */
    public void setWay(Way road)
    {
        way = road;
    }

    /**
     * Set the snowpark of the day.
     * 
     * @param today The snowpark, {@link ParkDay#NONE} without any.
     */
    public void setPark(ParkDay today)
    {
        park = today;
    }

    /**
     * Get what is open.
     * 
     * @return The lifts and the parts of runs.
     */
    public List<Leg> getLegs()
    {
        return trails.getLegs();
    }

    /**
     * Set how much the evening pleases those who stay.
     * 
     * @param pleasure The part of what their day lacked that they get back, from 0 to 1.
     */
    public void setEvening(double pleasure)
    {
        evening = pleasure;
    }

    /**
     * Set what the cross-country ski trails add to a day without any lift.
     * 
     * @param pleasure What they add to the opinion of the day, from 0 to 1.
     */
    public void setGliding(double pleasure)
    {
        gliding = pleasure;
    }

    /**
     * Get the people who would come for the day to a resort that has everything, by what is told of this one.
     * 
     * @param date The day.
     * @param holidays Whether it is in the holidays.
     * @param sky The sky.
     * @return The people.
     */
    public double getWishes(GameDate date, boolean holidays, Sky sky)
    {
        return rules.market().getDayVisitors(date, holidays, sky) * dayFactor * getRenown();
    }

    /**
     * Get what the reputation multiplies the visitors by.
     * 
     * @return The factor.
     */
    private double getRenown()
    {
        return UNKNOWN + FAME * reputation / BEST;
    }

    /**
     * Set the resorts linked to this one today.
     * 
     * @param linked The visitors of the resorts with what leads there, none if it is alone.
     */
    public void setBeside(Map<Visitors, Double> linked)
    {
        final List<Beside> others = new ArrayList<>();
        linked.forEach((visitors, capacity) -> others.add(new Beside(visitors, capacity.doubleValue())));
        beside = List.copyOf(others);
    }

    /**
     * Tell whether skiers can go from the town to a station and back today.
     * 
     * @param place The place of the station.
     * @return <code>true</code> if they can.
     */
    public boolean isReturn(GroundPoint place)
    {
        return trails.isReturn(place);
    }

    /**
     * Show the visitors what is open.
     * 
     * @param resort The resort.
     * @param operation What is open.
     */
    public void open(Resort resort, Operation operation)
    {
        final Trails today = new Trails(resort, operation);
        if (trails == null || !trails.isSame(today))
        {
            trails = today;
        }
    }

    /**
     * Send the visitors on what is open, once those of all the resorts linked know what is.
     * 
     * @param snow The snow and the weather, hour by hour.
     * @param offer What the resort offers.
     */
    public void ski(SnowDay snow, Offer offer)
    {
        final double[] people = count();
        for (final Beside other : beside)
        {
            final double[] away = getAway(other);
            final double[] coming = other.visitors().getComing(this);
            for (int i = 0; i < people.length; i++)
            {
                people[i] += coming[i] - away[i];
            }
        }
        traffic = new Traffic(trails,
                              Arrays.stream(people).mapToInt(count -> (int) Math.round(count)).toArray(),
                              offer.arrival().heights());
        equip();
        teach();
        town = new TownDay(amenities, new Summary(parties), snow.getWeather().sky().isWet());
        park.setRiders(parties.stream().mapToInt(Party::getRiders).sum());
        crowding = new DayCrowding(rules, traffic, park);
        judge = new DayJudge(rules.opinion(), traffic, terrain, snow, offer, town);
        judge.ride(rules.riding(), park);
        judge.setEvening(evening);
        judge.setGliding(gliding);
    }

    /**
     * Let the visitors judge their day, once those of all the resorts linked ski.
     */
    public void judge()
    {
        final double[] people = count();
        final Map<DayJudge, double[]> others = new LinkedHashMap<>();
        for (final Beside other : beside)
        {
            final double[] shares = getAway(other);
            for (int i = 0; i < shares.length; i++)
            {
                shares[i] /= Math.max(1, people[i]);
            }
            others.put(other.visitors().judge, shares);
        }
        judge.join(others);
        parties.forEach(judge::judge);
        summary = new Summary(parties);
    }

    /**
     * Count the visitors who stay in the resort.
     * 
     * @return Those of each level.
     */
    private double[] count()
    {
        final double[] people = new double[LEVELS.length];
        for (final Party party : parties)
        {
            people[party.getLevel().ordinal()] += party.getSize();
        }
        return people;
    }

    /**
     * Count the skiers of the resort who are in another one, in the middle of the day.
     * 
     * @param other The other one.
     * @return Those of each level.
     */
    private double[] getAway(Beside other)
    {
        final double[] away = count();
        double total = 0;
        for (final SkiLevel level : LEVELS)
        {
            final double there = other.visitors().trails.getKilometers(level);
            final double all = Math.max(Double.MIN_NORMAL, getKilometers(trails, level));
            away[level.ordinal()] *= CURIOUS * there / all;
            total += away[level.ordinal()];
        }
        final double most = other.capacity() * CROSSING;
        final double carried = total > most ? most / total : 1;
        for (int i = 0; i < away.length; i++)
        {
            away[i] *= carried;
        }
        return away;
    }

    /**
     * Count the skiers of the resort who are in another one.
     * 
     * @param visited The other one.
     * @return Those of each level.
     */
    private double[] getComing(Visitors visited)
    {
        for (final Beside other : beside)
        {
            if (other.visitors() == visited)
            {
                return getAway(other);
            }
        }
        return new double[LEVELS.length];
    }

    /**
     * Get the length of the runs a level skis, with those of the resorts linked.
     * 
     * @param open What is open here.
     * @param level The level.
     * @return The length, in kilometers.
     */
    private double getKilometers(Trails open, SkiLevel level)
    {
        double kilometers = open.getKilometers(level);
        for (final Beside other : beside)
        {
            kilometers += other.visitors().trails.getKilometers(level);
        }
        return kilometers;
    }

    /**
     * Start the count of a new winter.
     */
    public void start()
    {
        badges.start();
        attendance = new Attendance();
    }

    /**
     * End a day: accidents are counted, and those whose stay is over go home.
     * 
     * @param date The date that ends.
     */
    public void end(GameDate date)
    {
        // Each day has its own numbers: a saved game goes on as if it had not stopped.
        random.reseed(RandomSource.mix64(seed + 2L * date.number()));
        for (final SkiLevel level : LEVELS)
        {
            drawAccidents(level);
        }
        attendance.addDay(summary.getPeople());
        double opinions = 0;
        int leaving = 0;
        final List<Party> staying = new ArrayList<>();
        for (final Party party : parties)
        {
            party.learn(rules.school(), school.getGround(), rules.opinion().school().pride(), badges);
            if (party.end())
            {
                attendance.add(party);
                opinions += party.getSatisfaction() * party.getSize();
                leaving += party.getSize();
            }
            else
            {
                staying.add(party);
            }
        }
        parties.clear();
        parties.addAll(staying);
        tell(opinions, leaving);
    }

    /**
     * Send everybody home, at the end of the winter.
     */
    public void leave()
    {
        double opinions = 0;
        int leaving = 0;
        for (final Party party : parties)
        {
            party.leave();
            attendance.add(party);
            opinions += party.getSatisfaction() * party.getSize();
            leaving += party.getSize();
        }
        parties.clear();
        tell(opinions, leaving);
    }

    /**
     * Let people come for a day where they see something open.
     * 
     * @param resort The resort.
     * @param operation What is open.
     * @param date The day.
     * @param holidays Whether it is in the school holidays.
     * @param weather The weather.
     * @param price The price of the lifts against the one that suits what is open, 1 for the same.
     */
    public void come(Resort resort,
                     Operation operation,
                     GameDate date,
                     boolean holidays,
                     Weather weather,
                     double price)
    {
        random.reseed(RandomSource.mix64(seed + 2L * date.number() + 1));
        if (operation.countRuns() > 0)
        {
            final double[] shares = new double[LEVELS.length];
            final Market market = rules.market();
            final double draw = getDraw(new Trails(resort, operation), shares) * market.getAppeal(price)
                                * (1 + rules.riding().draw() * getParkAppeal());
            int staying = 0;
            for (final Party party : parties)
            {
                staying += party.getSize();
            }
            final boolean change = date.getWeekday() == GameDate.SATURDAY;
            final int beds = amenities.getCapacity(Service.BEDS);
            final double wanted = Math.min(beds, market.getStayVisitors(holidays) * draw * stayFactor);
            final double missing = (wanted - staying) * (change ? CHANGE : SMALL_CHANGE);
            add(missing, shares, () -> drawDays(change));
            final double days = market.getDayVisitors(date, holidays, weather.sky()) * draw * dayFactor;
            add(way == null
                            ? Math.min(amenities.getCapacity(Service.PLACES), days)
                            : way.open(days, Math.max(0, missing), staying),
                shares,
                () -> 1);
        }
    }

    /**
     * Write the visitors for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(REPUTATION_KEY, reputation);
        file.put(NEXT_KEY, next);
        file.putPart(ATTENDANCE_KEY, attendance::write);
        file.putPart(BADGES_KEY, badges::write);
        file.putList(PARTIES_KEY, parties, Party::write);
    }

    /**
     * Read the visitors again from a saved game. They have to {@link #ski ski} before the figures of the day are right.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        reputation = file.getDouble(REPUTATION_KEY, reputation);
        next = file.getInt(NEXT_KEY, 0);
        attendance = Attendance.read(file.getPart(ATTENDANCE_KEY));
        badges.read(file.getPart(BADGES_KEY));
        parties.clear();
        file.getList(PARTIES_KEY).forEach(part -> parties.add(Party.read(part)));
    }

    /**
     * Get the parties in the resort, those who came first at the start.
     * 
     * @return The parties.
     */
    public List<Party> getParties()
    {
        return Collections.unmodifiableList(parties);
    }

    /**
     * Get where the skiers go today.
     * 
     * @return The traffic, <code>null</code> before the first day.
     */
    public Traffic getTraffic()
    {
        return traffic;
    }

    /**
     * Get how crowded the resort is today.
     * 
     * @return The crowd of each run, of each lift and of the snowpark, <code>null</code> before the first day.
     */
    public DayCrowding getCrowding()
    {
        return crowding;
    }

    /**
     * Get what the visitors find in the town today.
     * 
     * @return What they find, <code>null</code> before the first day.
     */
    public TownDay getTown()
    {
        return town;
    }

    /**
     * Get the ski school of the day.
     * 
     * @return Its pupils and its classes.
     */
    public SchoolDay getSchool()
    {
        return school;
    }

    /**
     * Get the badges the ski school gave.
     * 
     * @return The badges.
     */
    public BadgeBook getBadges()
    {
        return badges;
    }

    /**
     * Count the people of all the parties in the resort now, before the day is told in numbers.
     * 
     * @return The people.
     */
    public int countPeople()
    {
        return parties.stream().mapToInt(Party::getSize).sum();
    }

    /**
     * Get the visitors in a few numbers.
     * 
     * @return The numbers.
     */
    public Summary getSummary()
    {
        return summary;
    }

    /**
     * Count those who ski today: all the visitors, each with a ski pass, as long as a run can be reached.
     * 
     * @return The skiers.
     */
    public int countSkiers()
    {
        return traffic == null || traffic.getTrails().getLegs().isEmpty() ? 0 : summary.getPeople();
    }

    /**
     * Get the visitors of the current winter, or of the last one.
     * 
     * @return Those who went home.
     */
    public Attendance getAttendance()
    {
        return attendance;
    }

    /**
     * Change how many people think of coming, because of what happens.
     * 
     * @param day What those who come for the day are multiplied by, 1 usually.
     * @param stay What those who come to stay are multiplied by, 1 usually.
     */
    public void setCrowds(double day, double stay)
    {
        dayFactor = day;
        stayFactor = stay;
    }

    /**
     * Change the reputation because of what happens.
     * 
     * @param change What is added, out of {@link #BEST}.
     */
    public void change(double change)
    {
        reputation = Maths.clamp(reputation + change, 0, BEST);
    }

    /**
     * Get what is told of the resort.
     * 
     * @return The reputation, from 0 to {@link #BEST}.
     */
    public double getReputation()
    {
        return reputation;
    }

    /**
     * Get the reputation of the resort as it is told.
     * 
     * @return The reputation, from 0 to 100.
     */
    public long getFame()
    {
        return Math.round(getReputation());
    }

    /**
     * Change the reputation.
     * 
     * @param opinions The opinions of the people who left, added.
     * @param leaving The people who left.
     */
    private void tell(double opinions, int leaving)
    {
        if (leaving > 0)
        {
            final double share = Math.min(QUICKEST, leaving / rules.opinion().memory());
            reputation = Maths.mix(reputation, BEST * opinions / leaving, share);
        }
    }

    /**
     * Get what draws people to the resort.
     * 
     * @param open What is open.
     * @param shares The part of each level in it, filled.
     * @return The share of the people who think of coming who do.
     */
    private double getDraw(Trails open, double[] shares)
    {
        double total = 0;
        double all = 0;
        for (final SkiLevel level : LEVELS)
        {
            final double kilometers = getKilometers(open, level);
            final double share = rules.people().shares().get(level).doubleValue();
            shares[level.ordinal()] = share * kilometers / (kilometers + rules.market().kilometers());
            total += shares[level.ordinal()];
            all += share;
        }
        for (int i = 0; i < shares.length; i++)
        {
            shares[i] /= Math.max(Double.MIN_NORMAL, total);
        }
        return total / all * getRenown();
    }

    /**
     * Get what the snowpark is worth to those who think of coming.
     * 
     * @return From 0 to 1, the mean of all the levels.
     */
    private double getParkAppeal()
    {
        double appeal = 0;
        for (final SkiLevel level : LEVELS)
        {
            appeal += park.getAppeal(level::getTaste) / LEVELS.length;
        }
        return appeal;
    }

    /**
     * Give the equipment of the town to those who rent, those who are there for the longest first.
     */
    private void equip()
    {
        double left = amenities.getCapacity(Service.RENTAL);
        for (final Party party : parties)
        {
            if (party.isRenting())
            {
                final double need = amenities.getNeed(Service.RENTAL, party.getSize());
                party.setEquipped(need <= left);
                left -= party.isEquipped() ? need : 0;
            }
        }
    }

    /**
     * Give the places of the ski school to those who look for a lesson, those who are there for the longest first.
     * Without any open run there is none.
     */
    private void teach()
    {
        school = new SchoolDay(rules.school(), trails.getGround());
        final boolean open = !trails.getLegs().isEmpty();
        double left = amenities.getCapacity(Service.SCHOOL);
        for (final Party party : parties)
        {
            final Lessons lessons = party.getLessons();
            final double need = amenities.getNeed(Service.SCHOOL, lessons.getPupils());
            final boolean waiting = open && party.isLearning();
            lessons.setTaught(waiting && need <= left);
            if (waiting)
            {
                left -= lessons.isTaught() ? need : 0;
                school.add(lessons);
            }
        }
    }

    /**
     * Add the parties that come.
     * 
     * @param people The people, nobody under 1.
     * @param shares The part of each level.
     * @param stay Draws the days of a party.
     */
    private void add(double people, double[] shares, Stay stay)
    {
        double left = people;
        while (left >= 1)
        {
            final Party party = create(shares, stay.draw());
            parties.add(party);
            left -= party.getSize();
        }
    }

    /**
     * Create a party.
     * 
     * @param shares The part of each level.
     * @param days The days it stays.
     * @return The party.
     */
    private Party create(double[] shares, int days)
    {
        final SkiLevel level = drawLevel(shares);
        final PartyKind kind = PartyKind.draw(random);
        final int size = kind.drawSize(random);
        final boolean renting = random.nextDouble() < rules.people().rentals().get(level).doubleValue();
        // Small budgets are more frequent than large ones.
        final double wealth = random.nextDouble() * random.nextDouble();
        final double budget = Maths.mix(rules.people().leastBudget(), rules.people().mostBudget(), wealth)
                              * kind.getWealth() * (days == 1 ? DAY_WEALTH : 1);
        final int name = random.nextInt(0, NAMES - 1);
        next++;
        final Gear gear = new Gear(renting, drawBoarders(kind, level, size));
        final int spent = (int) Math.round(budget / ROUND) * ROUND;
        final Party party = new Party(next, kind, name, level, size, gear, spent, days);
        party.setLessons(drawLessons(party));
        party.setRiders(drawRiders(party));
        return party;
    }

    /**
     * Draw what a party learns: the children of a family, sometimes with their parents, or all the others.
     * 
     * @param party The party.
     * @return Its lessons.
     */
    private Lessons drawLessons(Party party)
    {
        choices.reseed(RandomSource.mix64(seed * LEARNING - next));
        final SkiLevel level = party.getLevel();
        final boolean learning = choices.nextDouble() < rules.people().lessons().get(level).doubleValue();
        if (!learning || party.getDays() == 1)
        {
            return Lessons.none();
        }
        // The first course of the level, or the one after it.
        final boolean started = choices.nextBoolean();
        final Course course = switch (level)
        {
            case BEGINNER -> started ? Course.FIRST_TURNS : Course.FIRST_SLIDES;
            case INTERMEDIATE -> started ? Course.FAST_TURNS : Course.LONG_TURNS;
            default -> Course.STEEP_RUNS;
        };
        final boolean parents = choices.nextDouble() < rules.people().parents();
        final boolean family = party.getKind() == PartyKind.FAMILY;
        final int children = family ? party.getSize() - Party.PARENTS : 0;
        final int adults = family && !parents ? 0 : party.getSize() - children;
        return new Lessons(children, adults, course);
    }

    /**
     * Draw how many of a party like the snowparks.
     * 
     * @param party The party.
     * @return The people who ride there when there is one.
     */
    private int drawRiders(Party party)
    {
        choices.reseed(RandomSource.mix64(seed * PARK_SEED - next));
        int riders = 0;
        for (int i = 0; i < party.getSize(); i++)
        {
            riders += choices.nextDouble() < rules.riding().getChance(party.getLevel(), party.isBoarder(i)) ? 1 : 0;
        }
        return riders;
    }

    /**
     * Draw how many of a party are on a snowboard.
     * 
     * @param kind Who they are.
     * @param level How well they ski.
     * @param size How many they are.
     * @return The people on a snowboard.
     */
    private int drawBoarders(PartyKind kind, SkiLevel level, int size)
    {
        final double chance = rules.people().boards().get(level).doubleValue() * kind.getBoards();
        boards.reseed(RandomSource.mix64(seed - next));
        int boarders = 0;
        for (int i = 0; i < size; i++)
        {
            boarders += boards.nextDouble() < chance ? 1 : 0;
        }
        return boarders;
    }

    /**
     * Draw a level.
     * 
     * @param shares The part of each level.
     * @return The level.
     */
    private SkiLevel drawLevel(double[] shares)
    {
        double left = random.nextDouble();
        for (final SkiLevel level : LEVELS)
        {
            left -= shares[level.ordinal()];
            if (left < 0)
            {
                return level;
            }
        }
        return SkiLevel.INTERMEDIATE;
    }

    /**
     * Draw how long a party stays.
     * 
     * @param change Whether it is the day when most of them come.
     * @return The days.
     */
    private int drawDays(boolean change)
    {
        return change && random.nextDouble() < WEEKS ? GameDate.WEEK : random.nextInt(SHORT, GameDate.WEEK - 1);
    }

    /**
     * Draw the accidents of a level in the day that ends.
     * 
     * @param level The level.
     */
    private void drawAccidents(SkiLevel level)
    {
        final double rate = rules.opinion().accidents() / THOUSAND;
        int riders = 0;
        final List<Party> skiers = new ArrayList<>();
        for (final Party party : parties)
        {
            if (party.getLevel() == level)
            {
                skiers.add(party);
                riders += park.getOpen().isEmpty() ? 0 : party.getRiders();
            }
        }
        final double expected = rate * (summary.getPeople(level) * judge.getDanger(level) * crowding.getDanger(level)
                                        + riders * park.getRoom() * rules.riding().risk() * crowding.getParkDanger());
        final int count = (int) (expected + random.nextDouble());
        for (int i = 0; i < count && !skiers.isEmpty(); i++)
        {
            skiers.get(random.nextInt(0, skiers.size() - 1)).hurt();
            attendance.addAccident();
        }
    }

    /**
     * Draws how long a party stays.
     */
    private interface Stay
    {
        /**
         * Draw the days.
         * 
         * @return The days, 1 at least.
         */
        int draw();
    }
}
