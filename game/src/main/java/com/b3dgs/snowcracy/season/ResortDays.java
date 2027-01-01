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
package com.b3dgs.snowcracy.season;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.evening.Evening;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.link.LinkPlan;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Shift;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.snowmaking.Snowmaking;
import com.b3dgs.snowcracy.staff.Staff;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.visitors.Offer;
import com.b3dgs.snowcracy.visitors.Party;
import com.b3dgs.snowcracy.visitors.Visitors;
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * What the days change in one resort: what is open, the lifts, the town, the visitors and the money. The days
 * themselves are those of all the resorts of the player.
 */
final class ResortDays // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** The name of the report of the winter in a saved game. */
    private static final String REPORT_KEY = "report";
    /** The name of what is built in a saved game. */
    private static final String WORKS_KEY = "works";
    /** The name of the grooming in a saved game. */
    private static final String GROOMING_KEY = "grooming";
    /** The name of the snow made in a saved game. */
    private static final String SNOWMAKING_KEY = "snowmaking";
    /** The name of the money in a saved game. */
    private static final String BUDGET_KEY = "budget";
    /** The name of the state of the lifts. */
    private static final String MAINTENANCE_KEY = "maintenance";
    /** The name of the people hired. */
    private static final String STAFF_KEY = "staff";
    /** The name of the road. */
    private static final String ROAD_KEY = "road";
    /** The name of the orders. */
    private static final String ORDERS_KEY = "orders";
    /** The name of the town in a saved game. */
    private static final String TOWN_KEY = "town";
    /** The name of the snowpark in a saved game. */
    private static final String PARK_KEY = "snowpark";
    /** The name of the cross-country ski trails in a saved game. */
    private static final String NORDIC_KEY = "nordic";
    /** The name of the visitors in a saved game. */
    private static final String VISITORS_KEY = "visitors";
    /** The name of the snow groomers in a saved game. */
    private static final String FLEET_KEY = "groomers";
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;
    /** Saved cable car to the first resort. */
    private static final String LINK_KEY = "link";

    /** The ground. */
    private final Terrain terrain;
    /** What the player plans. */
    private final ResortEditor editor;
    /** What the resorts of the player share: the days, the weather and the snow. */
    private final Country country;
    /** The calendar. */
    private final Calendar calendar;
    /** The snow of the current day, hour by hour. */
    private SnowDay snowDay;
    /** The snow made by the cannons. */
    private final Snowmaking snowmaking;
    /** What is built. */
    private final Works works;
    /** The state of the lifts. */
    private final Maintenance maintenance;
    /** What is open. */
    private final Operation operation;
    /** The people hired. */
    private final Staff staff;
    /** The wear, the repairs and the works of the lifts. */
    private final LiftCare lifts;
    /** What is being built. */
    private final Sites sites;
    /** The money. */
    private final Budget budget;
    /** The town. */
    private final TownEditor town;
    /** The snow groomers. */
    private final Fleet fleet;
    /** The snowpark. */
    private final SnowparkDays park;
    /** The cross-country ski trails. */
    private final NordicDays nordic;
    /** The evening of the day. */
    private final Evening evening;
    /** The visitors. */
    private final Visitors visitors;
    /** How they reach the resort. */
    private final Approach approach;
    /** The visitors who pay the day that ends. */
    private List<Party> leaving = List.of();
    /** The cable car to the first resort, <code>null</code> in the first one. */
    private ResortLink link;
    /** The report of the current winter or of the last one. */
    private WinterReport report;

    /**
     * Create what the days change in a resort.
     * 
     * @param rules What the days follow.
     * @param terrain The ground.
     * @param editor What the player plans.
     * @param development How much of a whole resort is on it, already built, from 0 to 1.
     * @param country What it shares with the other resorts of the player.
     * @param first The money of the first resort of the player, <code>null</code> when it is this one.
     */
    ResortDays(SeasonRules rules,
               Terrain terrain,
               ResortEditor editor,
               double development,
               Country country,
               Budget first)
    {
        super();
        this.terrain = terrain;
        this.editor = editor;
        this.country = country;
        calendar = rules.calendar();
        snowmaking = rules.snowmaking().create(terrain);
        snowmaking.setRemovable(this::isCannonRemovable);
        maintenance = new Maintenance(rules.maintenance(),
                                      terrain.getSettings().seed(),
                                      calendar.winter().getLength());
        works = new Works(rules.works());
        operation = new Operation(terrain, rules.operation(), works, snowmaking, maintenance);
        staff = new Staff(rules.staff(),
                          terrain.getSettings().seed(),
                          country::getWorkers,
                          () -> operation.getOrders().isAutomatic(Automation.HIRING));
        visitors = rules.visitors().create(terrain);
        budget = first == null ? rules.prices().create(works, development) : first.create(works);
        budget.setPlan(editor::getResort);
        editor.setPurse(budget::isAffordable);
        town = new TownEditor(terrain.getSettings().getGroundSeed(), rules.town(), development);
        town.setPurse(cost -> budget.isPayable(editor.getResort(), cost));
        fleet = new Fleet(rules.fleet(),
                          () -> town.getAmenities().getCapacity(Service.GROOMERS),
                          cost -> budget.isPayable(editor.getResort(), cost),
                          budget::equip);
        park = new SnowparkDays(terrain,
                                rules.park(),
                                editor::getResort,
                                cost -> budget.isPayable(editor.getResort(), cost));
        nordic = new NordicDays(rules.nordic(), terrain, works);
        evening = new Evening(rules.evening());
        lifts = new LiftCare(editor, works, operation, budget, rules.prices());
        budget.setOverhauls(lifts::getOverhaulCost);
        approach = new Approach(rules.road(), terrain, editor, country, town, operation);
        final RoadAccess road = approach.getRoad();
        prepare(road);
        sites = new Sites(editor, works, budget, lifts, town, road);
        editor.setEntrance(approach::findPlannedEntrance);
        report = new WinterReport(visitors.getAttendance());
        develop(development);
    }

    /**
     * Give a road what it asks for, and the town, which the budget counts with it.
     * 
     * @param road The road.
     */
    private void prepare(RoadAccess road)
    {
        visitors.setWay(approach::bring);
        road.setPurse(cost -> budget.isPayable(editor.getResort(), cost));
        road.setWorks(() -> calendar.works().contains(country.getDate()));
        road.setListener(this::changeRoad);
        town.setGroomers(fleet::getCount);
        budget.setTown(new TownBooks(town, road, park.getEditor(), visitors, fleet));
    }

    /**
     * Start with everything built, and not all new, unless nothing is developed.
     * 
     * @param development How much is developed, from 0 to 1.
     */
    private void develop(double development)
    {
        if (development > 0)
        {
            works.build(editor.getResort());
            maintenance.age(editor.getResort());
        }
        equip();
    }

    /**
     * Have the groomers the runs that are built need, and one more for the nights after a snowfall, with their garages.
     */
    private void equip()
    {
        final int groomers = fleet.getRules().getNeeded(getRuns(works::isBuilt)) + 1;
        fleet.start(groomers);
        town.house(groomers);
    }

    /**
     * Measure the runs to groom. Nobody grooms the ski routes, nor what the player does not want groomed.
     * 
     * @param runs Tells which runs to count.
     * @return Their length, in kilometers.
     */
    private double getRuns(Predicate<Run> runs)
    {
        return editor.getResort()
                     .runs()
                     .stream()
                     .filter(run -> !run.grade().isRoute() && operation.getOrders().isGroomed(run) && runs.test(run))
                     .mapToDouble(run -> run.profile().length() / KILOMETER)
                     .sum();
    }

    /**
     * Get the snow groomers.
     * 
     * @return The groomers.
     */
    Fleet getFleet()
    {
        return fleet;
    }

    /**
     * Get what the groomers do in the night after the current day.
     * 
     * @return What each groomer that goes out does, none out of the winter.
     */
    List<Shift> getShifts()
    {
        return isWinter() ? operation.getCare()
                                     .share(snowDay,
                                            Math.min(staff.getTeam().reach(), fleet.getReach()),
                                            fleet.getCount())
                          : List.of();
    }

    /**
     * Link the resort to the first one, when the player asks for it.
     * 
     * @param cable The cable car.
     */
    void setLink(ResortLink cable)
    {
        link = cable;
        budget.setLink(cable);
    }

    /**
     * Get the cable car to the first resort.
     * 
     * @return The cable car, <code>null</code> in the first resort.
     */
    ResortLink getLink()
    {
        return link;
    }

    /**
     * Tell whether a cable car that is built runs today.
     * 
     * @param cable The cable car.
     * @return Its status, whoever can reach it.
     */
    LinkStatus getLinkStatus(LinkPlan cable)
    {
        final LinkStatus status;
        if (!isWinter())
        {
            status = LinkStatus.SEASON;
        }
        else if (!cable.isPath() && country.getEvents().isActive(EventType.POWER_CUT))
        {
            status = LinkStatus.POWER;
        }
        else if (!cable.isPath()
                 && country.getWeather(0).getGusts(cable.getTop()) > operation.getRules().getGusts(cable.type()))
        {
            status = LinkStatus.WIND;
        }
        else
        {
            status = LinkStatus.OPEN;
        }
        return status;
    }

    /**
     * Set the resorts linked to this one today.
     * 
     * @param linked The resorts and the cable cars that lead there, none if it is alone.
     */
    void setBeside(Map<ResortDays, Double> linked)
    {
        final Map<Visitors, Double> others = new LinkedHashMap<>();
        double kilometers = 0;
        for (final Map.Entry<ResortDays, Double> other : linked.entrySet())
        {
            final ResortDays resort = other.getKey();
            others.put(resort.visitors, other.getValue());
            kilometers += resort.budget.getOpen(resort.operation);
        }
        visitors.setBeside(others);
        budget.setBeside(kilometers);
    }

    /**
     * Get the ground.
     * 
     * @return The ground.
     */
    Terrain getTerrain()
    {
        return terrain;
    }

    /**
     * Get the resort as it is planned.
     * 
     * @return The resort.
     */
    Resort getResort()
    {
        return editor.getResort();
    }

    /**
     * Get what is open.
     * 
     * @return What is open.
     */
    Operation getOperation()
    {
        return operation;
    }

    /**
     * Get how the visitors reach the resort.
     * 
     * @return The road, the car parks away from the town and the shuttles.
     */
    RoadAccess getRoad()
    {
        return approach.getRoad();
    }

    /**
     * Take a change of the car parks: the lifts near the one on the heights may be linked now.
     */
    private void changeRoad()
    {
        editor.setEntrance(approach::findPlannedEntrance);
        refresh();
    }

    /**
     * Get the people hired.
     * 
     * @return The people hired.
     */
    Staff getStaff()
    {
        return staff;
    }

    /**
     * Get the snow made by the cannons.
     * 
     * @return The snow made by the cannons.
     */
    Snowmaking getSnowmaking()
    {
        return snowmaking;
    }

    /**
     * Get the money.
     * 
     * @return The money.
     */
    Budget getBudget()
    {
        return budget;
    }

    /**
     * Get the money that is not set aside for what is planned.
     * 
     * @return The money, in Flakes, negative if more is planned.
     */
    long getFree()
    {
        return budget.getCash() - budget.getPlanned(editor.getResort());
    }

    /**
     * Get the town.
     * 
     * @return The town.
     */
    TownEditor getTownEditor()
    {
        return town;
    }

    /**
     * Get the snowpark.
     * 
     * @return Its plan and its day.
     */
    SnowparkDays getPark()
    {
        return park;
    }

    /**
     * Get the cross-country ski trails.
     * 
     * @return Their days.
     */
    NordicDays getNordic()
    {
        return nordic;
    }

    /**
     * Get the evening of the day.
     * 
     * @return What is planned for it.
     */
    Evening getEvening()
    {
        return evening;
    }

    /**
     * Get the visitors.
     * 
     * @return The visitors.
     */
    Visitors getVisitors()
    {
        return visitors;
    }

    /**
     * Get the snow of the current day, hour by hour.
     * 
     * @return The snow of the current day, hour by hour.
     */
    SnowDay getSnowDay()
    {
        return snowDay;
    }

    /**
     * Get the report of the current winter or of the last one.
     * 
     * @return The report of the current winter or of the last one.
     */
    WinterReport getReport()
    {
        return report;
    }

    /**
     * Write the days for a saved game. The resort is written apart, by its editor.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        final Resort resort = editor.getResort();
        if (country.isFirst(this))
        {
            country.write(file);
        }
        file.putPart(REPORT_KEY, report::write);
        file.putPart(WORKS_KEY, part -> works.write(resort, part));
        file.putPart(MAINTENANCE_KEY, part -> maintenance.write(resort, part));
        file.putPart(STAFF_KEY, staff::write);
        file.putPart(ROAD_KEY, getRoad()::write);
        file.putPart(ORDERS_KEY, part -> operation.getOrders().write(resort, part));
        file.putPart(GROOMING_KEY, part -> operation.getCare().write(resort, part));
        file.putPart(SNOWMAKING_KEY, part -> snowmaking.write(resort, part));
        file.putPart(BUDGET_KEY, budget::write);
        file.putPart(TOWN_KEY, town::write);
        file.putPart(FLEET_KEY, fleet::write);
        file.putPart(PARK_KEY, park.getEditor()::write);
        file.putPart(NORDIC_KEY, nordic::write);
        file.putPart(VISITORS_KEY, visitors::write);
        if (link != null)
        {
            file.putPart(LINK_KEY, link::write);
        }
    }

    /**
     * Read the days again from a saved game, with the time stopped. The resort has to be read before, by its editor.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit the area.
     * @throws IndexOutOfBoundsException If it does not fit the resort.
     */
    void read(StateReader file)
    {
        final Resort resort = editor.getResort();
        if (country.isFirst(this))
        {
            country.read(file);
        }
        works.read(resort, file.getPart(WORKS_KEY));
        maintenance.read(resort, file.getPart(MAINTENANCE_KEY));
        staff.read(file.getPart(STAFF_KEY));
        getRoad().read(file.getPart(ROAD_KEY));
        editor.setEntrance(approach::findPlannedEntrance);
        operation.getOrders().read(resort, file.getPart(ORDERS_KEY));
        operation.getCare().read(resort, file.getPart(GROOMING_KEY));
        snowmaking.read(resort, file.getPart(SNOWMAKING_KEY));
        budget.read(file.getPart(BUDGET_KEY));
        if (file.has(TOWN_KEY))
        {
            town.read(file.getPart(TOWN_KEY));
        }
        else
        {
            // A game saved before the town could be changed: its visitors need a town.
            town.found(works.isEmpty() ? 0 : 1);
        }
        if (file.has(FLEET_KEY))
        {
            fleet.read(file.getPart(FLEET_KEY));
        }
        else
        {
            // A game saved before there were any: its runs were groomed.
            equip();
        }
        park.getEditor().read(file.getPart(PARK_KEY));
        nordic.read(file.getPart(NORDIC_KEY));
        visitors.read(file.getPart(VISITORS_KEY));
        report = new WinterReport(visitors.getAttendance());
        report.read(file.getPart(REPORT_KEY));
        if (link != null)
        {
            link.read(file.getPart(LINK_KEY));
        }
        if (country.isFirst(this))
        {
            // What is built and who came have to be known before.
            country.readGoals(file);
        }
        refresh();
    }

    /**
     * Take a change of the plan.
     */
    void refresh()
    {
        country.live(this);
    }

    /**
     * Give something the game does by itself to the player, or back to the game.
     * 
     * @param automation What is done.
     */
    void toggle(Automation automation)
    {
        operation.getOrders().toggle(automation);
        if (automation == Automation.PRICE && !operation.getOrders().isAutomatic(automation))
        {
            budget.startFare(operation, editor.getResort());
        }
        if (automation == Automation.HIRING && !operation.getOrders().isAutomatic(automation))
        {
            staff.startPay();
        }
        if (automation == Automation.SHUTTLES && !operation.getOrders().isAutomatic(automation))
        {
            getRoad().startShuttles();
        }
        refresh();
    }

    /**
     * Tell whether a lift may be removed: one that is built waits for the works.
     * 
     * @param index The index of the lift.
     * @return <code>true</code> if it may.
     */
    boolean isLiftRemovable(int index)
    {
        final Resort resort = editor.getResort();
        return calendar.works().contains(country.getDate()) || !works.isBuilt(resort, resort.lifts().get(index));
    }

    /**
     * Tell whether snow cannons can be removed or replaced: in the works season, or as long as they are only planned.
     * 
     * @param index The index of the cannons.
     * @return <code>true</code> if they can.
     */
    private boolean isCannonRemovable(int index)
    {
        return calendar.works().contains(country.getDate()) || !works.isBuilt(editor.getResort().cannons().get(index));
    }

    /**
     * Tell whether a run may be removed: one that is built waits for the works.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if it may.
     */
    boolean isRunRemovable(int index)
    {
        return calendar.works().contains(country.getDate()) || !works.isBuilt(editor.getResort().runs().get(index));
    }

    /**
     * Get the place where the snow of the town is measured.
     * 
     * @return The place.
     */
    Site getTown()
    {
        return Site.of(editor.getResort().stations().get(0), terrain);
    }

    /**
     * Get the place where the snow of the top is measured: the highest station, or the summit without any lift.
     * 
     * @return The place.
     */
    Site getTop()
    {
        return Site.ofTop(editor.getResort(), terrain);
    }

    /**
     * End the current day: those who go home tonight pay it too.
     */
    void endDay()
    {
        lifts.wear(visitors.getTraffic(), this::refresh);
        leaving = List.copyOf(visitors.getParties());
        if (isWinter())
        {
            visitors.end(country.getDate());
        }
    }

    /**
     * Make snow and count the money of the current day, once the snow of the day fell.
     */
    void settle()
    {
        final double water = snowmaking.getWater();
        final double energy = snowmaking.getEnergy();
        budget.setEnergy(country.getEvents().getEffect().energy());
        snowmaking.pass(editor.getResort().cannons(), works::isBuilt, getDay());
        budget.pass(editor.getResort(),
                    operation,
                    leaving,
                    snowmaking.getWater() - water,
                    snowmaking.getEnergy() - energy);
        park.settle(budget, isWinter());
        report.addGliders(nordic.countSkiers());
        nordic.settle(budget);
        if (isWinter())
        {
            budget.happen(-evening.getCost());
            budget.hire(staff.getWages());
            budget.drive(getRoad().getCost());
            staff.pass(operation.countCrew(), operation.getCare().getGroomed(), country.getDate().number());
        }
        operation.getCare().endDay(snowDay);
        fleet.pass();
        sites.pass(calendar.works().contains(country.getDate()), link);
    }

    /**
     * Start the winter: the lifts are overhauled, and the people come to work.
     */
    void startWinter()
    {
        lifts.overhaul();
        town.settle();
        visitors.setAmenities(town.getAmenities());
        visitors.start();
        staff.start();
        report = new WinterReport(visitors.getAttendance());
    }

    /**
     * End the winter.
     */
    void endWinter()
    {
        report.setSnowmaking(snowmaking.getWater(), snowmaking.getEnergy());
        snowmaking.report();
        visitors.leave();
        staff.end(country.getDate().number());
    }

    /**
     * Give the accounts of the winter to its report.
     */
    void report()
    {
        report.setAccounts(budget.getLast());
    }

    /**
     * Open what can be, and tell what breaks down.
     */
    void startDay()
    {
        open();
        if (lifts.breakDown(country.getDate()))
        {
            open();
        }
        if (isWinter())
        {
            lifts.count(report);
            report.addUnstaffed(operation.countUnstaffed());
        }
    }

    /**
     * Welcome the visitors of the day, once the resorts linked are known.
     */
    void welcome()
    {
        if (isWinter())
        {
            visitors.setCrowds(country.getEvents().getEffect().day(), country.getEvents().getEffect().stay());
            approach.rest();
            final boolean holidays = calendar.getHoliday(country.getDate()) != null;
            final double wishes = visitors.getWishes(country.getDate(), holidays, country.getWeather(0).sky());
            approach.setGliding(nordic.getToday().getWishes(wishes));
            visitors.come(editor.getResort(),
                          operation,
                          country.getDate(),
                          holidays,
                          country.getWeather(0),
                          budget.getDearness(operation, editor.getResort()));
            nordic.welcome(approach.findGliders(visitors.countPeople()));
            report.addAway(getRoad().getDay());
        }
    }

    /**
     * Count the day in the report of the winter.
     */
    void count()
    {
        if (isWinter())
        {
            final Site low = getTown();
            final Site top = getTop();
            report.add(operation.countRuns() > 0,
                       country.getSnowpack().getDepth(low.altitude(), low.exposure()),
                       country.getSnowpack().getDepth(top.altitude(), top.exposure()));
        }
    }

    /**
     * Get the lifts there are.
     * 
     * @return The count of lifts that are built.
     */
    int countLifts()
    {
        final Resort resort = editor.getResort();
        return (int) resort.lifts().stream().filter(lift -> works.isBuilt(resort, lift)).count();
    }

    /**
     * Get the day for the cannons.
     * 
     * @return The day.
     */
    private Snowmaking.Day getDay()
    {
        return Snowmaking.Day.of(country.getDate(), country.getWeather(0), country.getSnowpack());
    }

    /**
     * Open and close the lifts and runs, and let the snow cannons work.
     */
    void open()
    {
        snowDay = new SnowDay(country.getSnowpack(), country.getWeather(0), country.getDate(), calendar.closing());
        final Events events = country.getEvents();
        operation.setTroubles(events.isActive(EventType.POWER_CUT),
                              events.isActive(EventType.AVALANCHE),
                              events.getRules().steep());
        operation.setDanger(country.getDanger());
        final Resort resort = editor.getResort();
        // Before the winter, what is planned is counted too, and in winter what is being built.
        staff.count(resort,
                    lift -> !isWinter() || Sites.isTended(works.getProgress(resort, lift)),
                    fleet.getDrivers());
        fleet.setRuns(getRuns(run -> !isWinter() || Sites.isTended(works.getProgress(run))));
        operation.setGroomers(fleet.getLastReach());
        operation.setTeam(staff.getTeam());
        approach.open(resort);
        operation.update(editor.getResort(), isWinter(), country.getWeather(0), country.getSnowpack());
        snowmaking.plan(editor.getResort().cannons(), works::isBuilt, getDay());
        park.open(country, operation, snowmaking);
        nordic.open(resort, isWinter(), country.getSnowpack());
        visitors.setPark(park.getToday());
        visitors.setAmenities(town.getAmenities());
        visitors.open(editor.getResort(), operation);
    }

    /**
     * Send the visitors on what is open.
     */
    void ski()
    {
        planEvening();
        final boolean closed = operation.countRuns() == 0;
        visitors.setGliding(nordic.receive(closed ? visitors.countPeople() : 0));
        visitors.ski(snowDay,
                     Offer.of(operation,
                              budget.getDearness(operation, editor.getResort()),
                              country.getEvents().getEffect().mood() * staff.getMood(),
                              approach.getArrival(visitors.countSkiers() + nordic.getSkiers())));
    }

    /**
     * Plan the torches and the fireworks, on their day of the week in the school holidays. Nobody comes down with a
     * torch without money for it, nor in a power cut.
     */
    private void planEvening()
    {
        final boolean holidays = isWinter() && calendar.getHoliday(country.getDate()) != null;
        final boolean wanted = holidays && country.getDate().getWeekday() == evening.getRules().weekday()
                               && operation.getOrders().isAutomatic(Automation.EVENING)
                               && budget.getCash() >= evening.getRules().price();
        evening.plan(wanted,
                     visitors.getLegs(),
                     editor.getResort().stations().get(0).getPoint(),
                     top -> country.getWeather(0)
                                   .getGusts(terrain.getAltitude(top.x() / Terrain.SIZE, top.y() / Terrain.SIZE)));
        visitors.setEvening(evening.getPleasure());
    }

    /**
     * Tell whether the lifts may run.
     * 
     * @return <code>true</code> in winter.
     */
    private boolean isWinter()
    {
        return calendar.winter().contains(country.getDate());
    }
}
