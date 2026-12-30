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
package com.b3dgs.snowcracy.hud;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Holiday;
import com.b3dgs.snowcracy.calendar.Period;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.Site;
import com.b3dgs.snowcracy.season.WinterReport;
import com.b3dgs.snowcracy.snowmaking.CannonStatus;
import com.b3dgs.snowcracy.snowmaking.CannonWork;
import com.b3dgs.snowcracy.visitors.Attendance;
import com.b3dgs.snowcracy.visitors.Reason;
import com.b3dgs.snowcracy.visitors.Summary;
import com.b3dgs.snowcracy.visitors.Traffic;
import com.b3dgs.snowcracy.weather.SnowQuality;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Tells in words the day, the snow, what is open and why the time stopped.
 */
final class SeasonText
{
    /** The key of what waits for next summer. */
    private static final String LATE = "status.planned_late";
    /** The kilowatt hours of a megawatt hour. */
    private static final double MEGA = 1000;
    /** The percents of a whole. */
    private static final double PERCENT = 100;
    /** The seconds of a minute. */
    private static final double MINUTE = 60;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    SeasonText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Get the lines of the day.
     * 
     * @param season The days.
     * @param resort The resort.
     * @return The lines, always as many.
     */
    List<String> getLines(Season season, Resort resort)
    {
        final GameDate date = season.getClockDate();
        final List<String> lines = new ArrayList<>();
        lines.add(format("time.date",
                         strings.get("weekday." + date.getWeekday()),
                         getDay(date.getDayOfYear()),
                         Integer.toString(date.getYear())));
        lines.add(getPeriod(season));
        lines.add(getSite("season.town", season, season.getTown()));
        lines.add(getSite("season.top", season, season.getTop()));
        if (season.isQuiet())
        {
            lines.add(strings.get("time.quiet"));
        }
        else if (season.isNight() && season.getOperation().countLifts() > 0)
        {
            lines.add(getNight());
        }
        else
        {
            final Operation operation = season.getOperation();
            lines.add(format("season.open",
                             Integer.toString(operation.countRuns()),
                             Integer.toString(resort.runs().size()),
                             Integer.toString(operation.countLifts()),
                             Integer.toString(resort.lifts().size())));
        }
        final Summary visitors = season.getVisitors().getSummary();
        lines.add(visitors.getPeople() == 0 ? strings.get("season.no_visitors")
                                            : format("season.visitors",
                                                     CardText.group(visitors.getPeople()),
                                                     round(visitors.getSatisfaction() * PERCENT)));
        return lines;
    }

    /**
     * Tell about the money.
     * 
     * @param season The days.
     * @param plan What is planned.
     * @return The money, with the cost of what is planned if there is one.
     */
    String getMoney(Season season, Resort plan)
    {
        final String cash = CardText.group(season.getBudget().getCash());
        final long planned = season.getBudget().getPlanned(plan);
        return planned == 0 ? format("unit.flakes", cash) : format("season.works", cash, CardText.group(planned));
    }

    /**
     * Get the lines under the sign of a day of the forecast.
     * 
     * @param season The days.
     * @param ahead The days after the current one.
     * @return The day, then the temperature between the town and the top.
     */
    List<String> getForecast(Season season, int ahead)
    {
        final Weather weather = season.getWeather(ahead);
        final int weekday = season.getDate().plus(ahead).getWeekday();
        return List.of(strings.get("weekday.short." + weekday),
                       format("season.degrees", round(weather.getTemperature(getMiddle(season)))));
    }

    /**
     * Get the altitude the weather is shown for.
     * 
     * @param season The days.
     * @return The altitude half way from the town to the top, in meters.
     */
    static double getMiddle(Season season)
    {
        return (season.getTown().altitude() + season.getTop().altitude()) / 2;
    }

    /**
     * Get the lines that tell why the time stopped.
     * 
     * @param season The days.
     * @param resort The resort.
     * @return The lines, none while the time was not stopped by itself.
     */
    List<String> getNotice(Season season, Resort resort)
    {
        final List<String> lines = new ArrayList<>();
        if (season.getNotice() != null)
        {
            switch (season.getNotice())
            {
                case START -> lines.add(format("notice.start", getDay(season.getCalendar().works().last())));
                case WINTER_STARTS -> addStart(lines, resort);
                default -> addReport(lines, season.getReport());
            }
        }
        return lines;
    }

    /**
     * Get the lines that tell whether something is open, or works.
     * 
     * @param season The days.
     * @param selection The lift, the run or the snow cannons.
     * @return The lines, one at least.
     */
    List<String> getStatus(Season season, Selection selection)
    {
        final List<String> lines = new ArrayList<>();
        if (selection.kind() == Selection.Kind.CANNONS)
        {
            addWork(lines, season, selection.index());
        }
        else
        {
            addOpening(lines, season, selection);
        }
        if (!isRemovable(season, selection))
        {
            lines.add(strings.get("status.kept"));
        }
        return lines;
    }

    /**
     * Tell what snow cannons do today.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param index The index of the cannons.
     */
    private void addWork(List<String> lines, Season season, int index)
    {
        final CannonWork work = season.getSnowmaking().getWork(index);
        if (work.status() == CannonStatus.WORKING)
        {
            lines.add(format(work.status().getKey(), round(Math.max(1, work.hours())), round(work.water())));
        }
        else if (work.status() == CannonStatus.RESTING)
        {
            final Period period = season.getSnowmaking().getRules().season();
            lines.add(format(work.status().getKey(), getDay(period.first()), getDay(period.last())));
        }
        else if (work.status() == CannonStatus.PLANNED && season.isWinter())
        {
            lines.add(strings.get(LATE));
        }
        else
        {
            lines.add(strings.get(work.status().getKey()));
        }
        if (work.status() != CannonStatus.PLANNED)
        {
            lines.add(format("info.cannon_snow", round(Math.floor(season.getCannonDepth(index)))));
        }
    }

    /**
     * Tell whether a lift or a run is open.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param selection The lift or the run.
     */
    private void addOpening(List<String> lines, Season season, Selection selection)
    {
        final Operation operation = season.getOperation();
        final int index = selection.index();
        final Status status = selection.lift() ? operation.getLift(index) : operation.getRun(index);
        if (status == Status.SNOW && !selection.lift())
        {
            lines.add(format("status.snow_run",
                             round(Math.floor(operation.getDepth(index))),
                             round(operation.getNeeded(index))));
        }
        else if (status == Status.PLANNED && season.isWinter())
        {
            lines.add(strings.get(LATE));
        }
        else if (status == Status.SEASON)
        {
            lines.add(format(status.getKey(), getDay(season.getCalendar().winter().first())));
        }
        else if (status == Status.BROKEN)
        {
            lines.add(new MaintenanceText(strings).getRepair(operation.getRepair(index)));
        }
        else if (status == Status.OPEN)
        {
            addOpen(lines, season, selection);
        }
        else
        {
            lines.add(strings.get(status.getKey()));
        }
    }

    /**
     * Tell about a lift or a run that is open today.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param selection What is selected.
     */
    private void addOpen(List<String> lines, Season season, Selection selection)
    {
        if (season.isNight())
        {
            lines.add(getNight());
        }
        else
        {
            lines.add(strings.get(Status.OPEN.getKey()));
            addSkiers(lines, season, selection);
        }
    }

    /**
     * Tell whether a lift or a run is built.
     * 
     * @param season The days.
     * @param selection The lift or the run, <code>null</code> for nothing.
     * @return <code>true</code> if it is, <code>false</code> for anything else.
     */
    static boolean isBuilt(Season season, Selection selection)
    {
        return selection != null && switch (selection.kind())
        {
            case LIFT -> season.getOperation().getLift(selection.index()) != Status.PLANNED;
            case RUN -> season.getOperation().getRun(selection.index()) != Status.PLANNED;
            case CANNONS -> false;
        };
    }

    /**
     * Tell whether something may be removed now.
     * 
     * @param season The days.
     * @param selection The lift, the run or the snow cannons, <code>null</code> for nothing.
     * @return <code>true</code> if it may.
     */
    static boolean isRemovable(Season season, Selection selection)
    {
        return selection != null && switch (selection.kind())
        {
            case LIFT -> season.isLiftRemovable(selection.index());
            case RUN -> season.isRunRemovable(selection.index());
            case CANNONS -> season.isCannonRemovable(selection.index());
        };
    }

    /**
     * Tell that a winter starts.
     * 
     * @param lines The lines.
     * @param resort The resort.
     */
    private void addStart(List<String> lines, Resort resort)
    {
        lines.add(strings.get("notice.winter_starts"));
        if (resort.lifts().isEmpty())
        {
            lines.add(strings.get("notice.nothing"));
        }
    }

    /**
     * Tell what happened in a winter.
     * 
     * @param lines The lines.
     * @param report The report.
     */
    private void addReport(List<String> lines, WinterReport report)
    {
        lines.add(strings.get("notice.winter_ends"));
        lines.add(format("notice.days", Integer.toString(report.getOpenDays()), Integer.toString(report.getDays())));
        lines.add(format("notice.depth", round(report.getTownDepth()), round(report.getTopDepth())));
        if (report.getWater() > 0)
        {
            lines.add(format("notice.snowmaking",
                             CardText.group(Math.round(report.getWater())),
                             CardText.group(Math.round(report.getEnergy() / MEGA))));
        }
        if (report.getRepairDays() > 0)
        {
            lines.add(format("notice.repairs",
                             Integer.toString(report.getBreakdowns()),
                             Integer.toString(report.getRepairDays())));
        }
        addVisitors(lines, report.getAttendance());
        lines.add(format("notice.money",
                         CardText.group(report.getAccounts().getIncome()),
                         CardText.group(report.getAccounts().getCosts()),
                         CardText.group(report.getAccounts().getResult())));
        lines.add(strings.get("notice.next"));
    }

    /**
     * Tell about the visitors of a winter.
     * 
     * @param lines The lines, completed.
     * @param attendance The visitors.
     */
    private void addVisitors(List<String> lines, Attendance attendance)
    {
        lines.add(format("notice.visitors",
                         CardText.group(attendance.getPeople()),
                         round(attendance.getSatisfaction() * PERCENT),
                         Integer.toString(attendance.getAccidents())));
        if (attendance.getReason() != Reason.NONE)
        {
            lines.add(format("notice.complaint", strings.get(attendance.getReason().getKey())));
        }
    }

    /**
     * Tell about the skiers of a lift or of a run that is open.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param selection What is selected.
     */
    private void addSkiers(List<String> lines, Season season, Selection selection)
    {
        final Traffic traffic = season.getVisitors().getTraffic();
        final int index = selection.index();
        if (selection.lift())
        {
            lines.add(format("status.queue",
                             round(traffic.getWait(index) / MINUTE),
                             CardText.group(Math.round(traffic.getLoad(index)))));
        }
        else
        {
            lines.add(format("status.skiers", CardText.group(Math.round(traffic.getFlow(index)))));
        }
    }

    /**
     * Tell that the lifts are closed until the morning.
     * 
     * @return The text.
     */
    private String getNight()
    {
        return format("time.night", Integer.toString(DayHours.OPENING));
    }

    /**
     * Tell about the time of the year.
     * 
     * @param season The days.
     * @return The text, with the school holidays.
     */
    private String getPeriod(Season season)
    {
        final Calendar calendar = season.getCalendar();
        final String period = season.isWinter() ? format("time.winter", getDay(calendar.winter().last()))
                                                : format("time.works", getDay(calendar.works().last()));
        final Holiday holiday = calendar.getHoliday(season.getDate());
        return holiday == null ? period : format("time.holiday", period, strings.get(holiday.key()));
    }

    /**
     * Tell about the snow of a place.
     * 
     * @param key The key of the text.
     * @param season The days.
     * @param site The place.
     * @return The text.
     */
    private String getSite(String key, Season season, Site site)
    {
        final double depth = season.getSnowpack().getDepth(site.altitude(), site.exposure());
        final SnowQuality quality = season.getSnowpack().getQuality(site.altitude(), site.exposure());
        final String snow = quality == SnowQuality.NONE || depth < 1 ? strings.get(SnowQuality.NONE.getKey())
                                                                     : format("season.snow",
                                                                              round(depth),
                                                                              strings.get(quality.getKey()));
        return format(key,
                      round(site.altitude()),
                      round(season.getWeather(0).getTemperature(site.altitude())),
                      snow);
    }

    /**
     * Write a day of the year.
     * 
     * @param dayOfYear The day, from 0.
     * @return The day and the month.
     */
    private String getDay(int dayOfYear)
    {
        final GameDate date = new GameDate(dayOfYear);
        return format("time.day", Integer.toString(date.getDay()), strings.get("month." + date.getMonth()));
    }

    /**
     * Get a text with its values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }

    /**
     * Write a number without decimals.
     * 
     * @param value The number.
     * @return The text.
     */
    private static String round(double value)
    {
        return Long.toString(Math.round(value));
    }
}
