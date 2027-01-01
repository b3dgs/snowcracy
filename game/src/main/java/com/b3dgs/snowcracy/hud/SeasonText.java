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
import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Holiday;
import com.b3dgs.snowcracy.calendar.Period;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.evening.Act;
import com.b3dgs.snowcracy.evening.Outlook;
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
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Tells in words the day, the snow, what is open and why the time stopped.
 */
final class SeasonText
{
    /** The text of the last day to be out of debt. */
    private static final String DEBT = "board.debt";
    /** The torches come down. */
    private static final String TORCHES = "evening.descent";
    /** The fireworks. */
    private static final String FIREWORKS = "evening.fireworks";
    /** No torches because of the wind. */
    private static final String WINDY = "evening.wind";
    /** The hour of the torches. */
    private static final String TONIGHT = "evening.tonight";
    /** The widest hour of the torches. */
    private static final String LATEST = "20";
    /** The kilowatt hours of a megawatt hour. */
    private static final double MEGA = 1000;
    /** The percents of a whole. */
    private static final double PERCENT = 100;
    /** The seconds of a minute. */
    private static final double MINUTE = 60;
    /** The key of the snow at the top. */
    private static final String TOP = "board.top";
    /** The key of the snow in the town. */
    private static final String TOWN = "board.town";
    /** The key of a date. */
    private static final String DATE = "time.date";
    /** The start of the keys of the days of the week. */
    private static final String WEEKDAY = "weekday.";
    /** The key of the days that run fast. */
    private static final String QUIET = "time.quiet";
    /** The key of a day of a month. */
    private static final String DAY = "time.day";
    /** The start of the keys of the months. */
    private static final String MONTH = "month.";
    /** The key of the winter season. */
    private static final String WINTER = "time.winter";
    /** The key of the works season. */
    private static final String WORKS = "time.works";
    /** The key of the runs. */
    private static final String RUNS = "board.runs";
    /** The key of the lifts. */
    private static final String LIFTS = "board.lifts";
    /** The key of a depth of snow. */
    private static final String DEPTH = "board.depth";
    /** The months of a year. */
    private static final int MONTHS = 12;
    /** The days of a week. */
    private static final int WEEKDAYS = 7;
    /** A day with two digits. */
    private static final String FULL_DAY = "28";
    /** The most runs or lifts there is room for. */
    private static final int MOST = 99;
    /** The most visitors there is room for. */
    private static final int MOST_VISITORS = 99_999;
    /** The most money there is room for, in Flakes. */
    private static final long MOST_MONEY = 999_999_999;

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
     * Get the lines of the day: the date, then what the player must know about the time.
     * 
     * @param season The days.
     * @return The lines, always as many.
     */
    List<String> getLines(Season season)
    {
        final GameDate date = season.getClockDate();
        final List<String> lines = new ArrayList<>();
        lines.add(format(DATE,
                         strings.get(WEEKDAY + date.getWeekday()),
                         getDay(date.getDayOfYear()),
                         Integer.toString(date.getYear())));
        if (season.getEvening().getAct() != null)
        {
            lines.add(strings.get(season.getEvening().getAct() == Act.DESCENT ? TORCHES : FIREWORKS));
        }
        else if (season.isQuiet())
        {
            lines.add(strings.get(QUIET));
        }
        else if (season.getEvening().isAhead(season.getTime()))
        {
            lines.add(format(TONIGHT, Integer.toString(season.getEvening().getRules().descent())));
        }
        else if (season.isNight() && season.getOperation().countLifts() > 0)
        {
            lines.add(getNight());
        }
        else
        {
            lines.add(getPeriod(season));
        }
        return lines;
    }

    /**
     * Get the widest texts {@link #getLines(Season)} can have. The digits do not matter, only how many they are.
     * 
     * @return The texts.
     */
    List<String> getWidestLines()
    {
        final List<String> widest = new ArrayList<>(List.of(strings.get(QUIET),
                                                            getNight(),
                                                            strings.get(TORCHES),
                                                            strings.get(FIREWORKS),
                                                            strings.get(WINDY),
                                                            format(TONIGHT, LATEST)));
        for (int month = 1; month <= MONTHS; month++)
        {
            final String day = format(DAY, FULL_DAY, strings.get(MONTH + month));
            for (int weekday = 0; weekday < WEEKDAYS; weekday++)
            {
                widest.add(format(DATE, strings.get(WEEKDAY + weekday), day, FULL_DAY));
            }
            widest.add(format(WINTER, day));
            widest.add(format(WORKS, day));
        }
        return widest;
    }

    /**
     * Get the figures of the snow report: the snow at the top and in the town, the runs and the lifts open.
     * 
     * @param season The days.
     * @param resort The resort.
     * @return The figures, always as many.
     */
    List<Figure> getFigures(Season season, Resort resort)
    {
        final Operation operation = season.getOperation();
        return List.of(getSite(TOP, season, season.getTop()),
                       getSite(TOWN, season, season.getTown()),
                       getOpen(RUNS, operation.countRuns(), resort.runs().size()),
                       getOpen(LIFTS, operation.countLifts(), resort.lifts().size()));
    }

    /**
     * Get the widest figures {@link #getFigures(Season, Resort)} can have.
     * 
     * @return The figures of each place, in the same order.
     */
    List<List<Figure>> getWidestFigures()
    {
        final List<List<Figure>> widest = new ArrayList<>();
        for (final String key : List.of(TOP, TOWN))
        {
            final List<Figure> figures = new ArrayList<>();
            for (final SnowQuality quality : SnowQuality.values())
            {
                figures.add(new Figure(format(key, "-88"), format(DEPTH, "888"), strings.get(quality.getKey())));
            }
            widest.add(figures);
        }
        widest.add(List.of(getOpen(RUNS, MOST, MOST)));
        widest.add(List.of(getOpen(LIFTS, MOST, MOST)));
        return widest;
    }

    /**
     * Tell about the money.
     * 
     * @param season The days.
     * @param plan What is planned.
     * @return The money, with the cost of what is planned if there is one.
     */
    Figure getMoney(Season season, Resort plan)
    {
        final long planned = season.getBudget().getPlanned(plan);
        final GameDate last = BankText.getLastDay(season);
        final Figure money = getMoney(season.getBudget().getCash(), planned);
        return last == null ? money : new Figure("", money.value(), format(DEBT, getDay(last.getDayOfYear())));
    }

    /**
     * Tell about an amount of money.
     * 
     * @param cash The money.
     * @param planned The cost of what is planned.
     * @return The figure.
     */
    private Figure getMoney(long cash, long planned)
    {
        final String works = planned == 0 ? "" : format("board.works", CardText.group(planned));
        return new Figure("", CardText.group(cash), works);
    }

    /**
     * Get the widest figures of the money.
     * 
     * @return The figures.
     */
    List<Figure> getWidestMoney()
    {
        final List<Figure> widest = new ArrayList<>(List.of(getMoney(-MOST_MONEY, MOST_MONEY)));
        for (int month = 1; month <= MONTHS; month++)
        {
            final String day = format(DAY, FULL_DAY, strings.get(MONTH + month));
            widest.add(new Figure("", "", format(DEBT, day)));
        }
        return widest;
    }

    /**
     * Tell about the visitors of the day.
     * 
     * @param season The days.
     * @return How many they are, and how satisfied.
     */
    Figure getVisitors(Season season)
    {
        final Summary visitors = season.getVisitors().getSummary();
        return getVisitors(visitors.getPeople(), visitors.getSatisfaction());
    }

    /**
     * Tell about visitors.
     * 
     * @param people How many they are.
     * @param satisfaction How satisfied they are, from 0 to 1.
     * @return The figure.
     */
    private Figure getVisitors(long people, double satisfaction)
    {
        return new Figure(strings.get("board.visitors"),
                          CardText.group(people),
                          people == 0 ? "" : format("board.satisfaction", round(satisfaction * PERCENT)));
    }

    /**
     * Get the widest figure of the visitors.
     * 
     * @return The figure.
     */
    Figure getWidestVisitors()
    {
        return getVisitors(MOST_VISITORS, 1);
    }

    /**
     * Tell how many runs or lifts are open.
     * 
     * @param key The key of their name.
     * @param open How many are open.
     * @param all How many there are.
     * @return The figure.
     */
    private Figure getOpen(String key, int open, int all)
    {
        return new Figure(strings.get(key), open + " / " + all, strings.get(key + "_open"));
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
                case START -> lines.add(strings.get("notice.start"));
                case WINTER_STARTS -> addStart(lines, season, resort);
                case EVENT -> lines.add(strings.get("notice.event"));
                case DEBT, BANKRUPT ->
                {
                    // Told by the texts of the bank, as long as it lasts.
                }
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
        else if (selection.kind() == Selection.Kind.TRAIL)
        {
            new NordicText(strings).addStatus(lines, season, selection.index());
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
        else if (work.status() == CannonStatus.PLANNED)
        {
            final Operation operation = season.getOperation();
            addWorks(lines, season, operation.getWorks().getProgress(operation.getResort().cannons().get(index)));
        }
        else
        {
            lines.add(strings.get(work.status().getKey()));
        }
        if (work.status() != CannonStatus.PLANNED)
        {
            final double depth = season.getSnowmaking().getLeastDepth(index, season.getSnowpack());
            lines.add(format("info.cannon_snow", round(Math.floor(depth))));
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
        else if (status == Status.PLANNED)
        {
            final Resort resort = operation.getResort();
            addWorks(lines,
                     season,
                     selection.lift() ? operation.getWorks().getProgress(resort, resort.lifts().get(index))
                                      : operation.getWorks().getProgress(resort.runs().get(index)));
        }
        else if (status == Status.SEASON)
        {
            lines.add(format(status.getKey(), getDay(season.getRules().calendar().winter().first())));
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
     * Tell how far works are.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param progress How far they are, <code>null</code> once they are finished.
     */
    private void addWorks(List<String> lines, Season season, Progress progress)
    {
        new WorkText(strings).add(lines, progress, season.isWinter());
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
            case TRAIL -> season.getNordic().getToday().getTrail(selection.index()).status() != Status.PLANNED;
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
            case CANNONS -> season.getSnowmaking().isRemovable(selection.index());
            case TRAIL -> season.getNordic().isRemovable(selection.index());
        };
    }

    /**
     * Tell that a winter starts.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param resort The resort.
     */
    private void addStart(List<String> lines, Season season, Resort resort)
    {
        lines.add(strings.get("notice.winter_starts"));
        if (resort.lifts().isEmpty())
        {
            lines.add(strings.get("notice.nothing"));
        }
        new StaffText(strings).addStart(lines, season);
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
        if (report.getAccounts() != null)
        {
            // A resort that joins after the winter has nothing to tell of it.
            addWinter(lines, report);
        }
        lines.add(strings.get("notice.next"));
    }

    /**
     * Tell how the winter was.
     * 
     * @param lines The lines.
     * @param report What is told of the winter.
     */
    private void addWinter(List<String> lines, WinterReport report)
    {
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
        if (report.getUnstaffedDays() > 0)
        {
            lines.add(format("notice.unstaffed", Integer.toString(report.getUnstaffedDays())));
        }
        if (report.getTurned() + report.getRefused() > 0)
        {
            lines.add(format("notice.road",
                             CardText.group(report.getTurned()),
                             CardText.group(report.getRefused())));
        }
        addVisitors(lines, report.getAttendance());
        if (report.getGliders() > 0)
        {
            lines.add(format("notice.gliders", CardText.group(report.getGliders())));
        }
        lines.add(format("notice.money",
                         CardText.group(report.getAccounts().getIncome()),
                         CardText.group(report.getAccounts().getCosts()),
                         CardText.group(report.getAccounts().getResult())));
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
            final String side = season.getOperation().getExposure(index).name().toLowerCase(Locale.ENGLISH);
            lines.add(format("status.skiers",
                             CardText.group(Math.round(traffic.getFlow(index))),
                             strings.get("exposure." + side)));
            lines.add(getSnow(season, index));
            if (season.getOperation().isForgotten(index))
            {
                lines.add(strings.get("status.forgotten"));
            }
        }
    }

    /**
     * Tell how the snow of a run changes until the lifts close. The hours that passed are left out only while the
     * player lives the day: when the days fly by, the text stays the same for the whole day.
     * 
     * @param season The days.
     * @param index The index of the run.
     * @return Its snow alone if it does not change, else the hour each snow starts.
     */
    private String getSnow(Season season, int index)
    {
        final SnowDay snow = season.getSnowDay();
        final int first = season.getRhythm() == Rhythm.DAY ? DayHours.getHour(season.getTime()) : SnowDay.FIRST;
        final List<String> changes = new ArrayList<>();
        SnowQuality last = null;
        for (int hour = first; hour < snow.getClosing(); hour++)
        {
            final SnowQuality next = season.getOperation().getQuality(index, snow, hour);
            if (next != last)
            {
                changes.add(format("status.snow_at", Integer.toString(hour), strings.get(next.getShortKey())));
                last = next;
            }
        }
        return format("status.snow_day",
                      changes.size() == 1 ? strings.get(last.getShortKey()) : String.join("  ·  ", changes));
    }

    /**
     * Tell that the lifts are closed until the morning.
     * 
     * @return The text.
     */
    String getNight()
    {
        return format("time.night", Integer.toString(DayHours.OPENING));
    }

    /**
     * Tell about the time of the year.
     * 
     * @param season The days.
     * @return The school holidays, else the season.
     */
    private String getPeriod(Season season)
    {
        final Calendar calendar = season.getRules().calendar();
        final Holiday holiday = calendar.getHoliday(season.getDate());
        if (holiday == null)
        {
            return season.isWinter() ? format(WINTER, getDay(calendar.winter().last()))
                                     : format(WORKS, getDay(calendar.works().last()));
        }
        // The torches are in the holidays only.
        return strings.get(season.getEvening().getOutlook() == Outlook.WIND ? WINDY : holiday.key());
    }

    /**
     * Get how the snow of a place is: now while the player lives the day, else most of the day, since the hours fly by.
     * 
     * @param season The days.
     * @param site The place.
     * @return The quality.
     */
    private static SnowQuality getQuality(Season season, Site site)
    {
        final SnowDay snow = season.getSnowDay();
        return season.getRhythm() == Rhythm.DAY ? snow.getQuality(site.altitude(),
                                                                  site.exposure(),
                                                                  DayHours.getHour(season.getTime()))
                                                : snow.getMain(site.altitude(), site.exposure());
    }

    /**
     * Tell about the snow of a place.
     * 
     * @param key The key of the text.
     * @param season The days.
     * @param site The place.
     * @return The figure.
     */
    private Figure getSite(String key, Season season, Site site)
    {
        final double depth = season.getSnowpack().getDepth(site.altitude(), site.exposure());
        final SnowQuality quality = getQuality(season, site);
        final boolean none = quality == SnowQuality.NONE || depth < 1;
        return new Figure(format(key, round(season.getWeather(0).getTemperature(site.altitude()))),
                          format(DEPTH, none ? "0" : round(depth)),
                          strings.get((none ? SnowQuality.NONE : quality).getKey()));
    }

    /**
     * Write a day of the year.
     * 
     * @param dayOfYear The day, from 0.
     * @return The day and the month.
     */
    String getDay(int dayOfYear)
    {
        final GameDate date = new GameDate(dayOfYear);
        return format(DAY, Integer.toString(date.getDay()), strings.get(MONTH + date.getMonth()));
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

    /**
     * A figure of the snow report.
     * 
     * @param label Its name, empty for none.
     * @param value Its value.
     * @param detail What is told under it, empty for nothing.
     */
    record Figure(String label, String value, String detail)
    {
        // Values only.
    }
}
