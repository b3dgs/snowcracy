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
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.school.Age;
import com.b3dgs.snowcracy.school.BadgeBook;
import com.b3dgs.snowcracy.school.Course;
import com.b3dgs.snowcracy.school.Ground;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.school.SchoolRules;

/**
 * People who come and ski together, with the same level.
 */
public final class Party
{
    /** The name in a saved game of: number. */
    private static final String NUMBER_KEY = "number";
    /** The name in a saved game of: kind. */
    private static final String KIND_KEY = "kind";
    /** The name in a saved game of: name. */
    private static final String NAME_KEY = "name";
    /** The name in a saved game of: level. */
    private static final String LEVEL_KEY = "level";
    /** The name in a saved game of: size. */
    private static final String SIZE_KEY = "size";
    /** The name in a saved game of: renting. */
    private static final String RENTING_KEY = "renting";
    /** The name in a saved game of: boarders. */
    private static final String BOARDERS_KEY = "boarders";
    /** The name in a saved game of: riders. */
    private static final String RIDERS_KEY = "riders";
    /** The name in a saved game of: budget. */
    private static final String BUDGET_KEY = "budget";
    /** The name in a saved game of: days. */
    private static final String DAYS_KEY = "days";
    /** The name in a saved game of: past. */
    private static final String PAST_KEY = "past";
    /** The name in a saved game of: opinions. */
    private static final String OPINIONS_KEY = "opinions";
    /** The name of the lessons in a saved game. */
    private static final String LESSONS_KEY = "lessons";
    /** The adults of a family. */
    static final int PARENTS = 2;
    /** The part of the opinion that is left when somebody was hurt. */
    private static final double INJURY = 0.3;

    /** Its number, never given twice. */
    private final int number;
    /** Who they are. */
    private final PartyKind kind;
    /** The number of their name. */
    private final int name;
    /** How well they ski. */
    private SkiLevel level;
    /** How many they are. */
    private final int size;
    /** What they go down the runs with. */
    private final Gear gear;
    /** What each one may spend a day, in Flakes. */
    private final int budget;
    /** The days they stay. */
    private final int days;
    /** How many of them like the snowparks. */
    private int riders;
    /** What they learn. */
    private Lessons lessons = Lessons.none();
    /** The days that are over. */
    private int past;
    /** The opinions of these days, added. */
    private double opinions;
    /** The opinion of the current day, from 0 to 1. */
    private double today;
    /** What they complain about the most. */
    private Reason reason = Reason.NONE;
    /** Whether they went home. */
    private boolean gone;
    /** Whether those who rent found their equipment today. */
    private boolean equipped = true;
    /** Whether somebody was hurt today. */
    private boolean hurt;

    /**
     * Create a party.
     * 
     * @param number Its number, never given twice.
     * @param kind Who they are.
     * @param name The number of their name.
     * @param level How well they ski.
     * @param size How many they are.
     * @param gear What they go down the runs with.
     * @param budget What each one may spend a day, in Flakes.
     * @param days The days they stay.
     */
    Party(int number, PartyKind kind, int name, SkiLevel level, int size, Gear gear, int budget, int days)
    {
        super();
        this.number = number;
        this.kind = kind;
        this.name = name;
        this.level = level;
        this.size = size;
        this.gear = gear;
        this.budget = budget;
        this.days = days;
    }

    /**
     * Take the opinion of the current day.
     * 
     * @param opinion The opinion, from 0 to 1.
     * @param complaint What they complain about the most.
     */
    void setToday(double opinion, Reason complaint)
    {
        today = hurt ? opinion * INJURY : opinion;
        reason = hurt ? Reason.ACCIDENT : complaint;
    }

    /**
     * Take an accident.
     */
    void hurt()
    {
        if (!hurt)
        {
            hurt = true;
            setToday(today, Reason.ACCIDENT);
        }
    }

    /**
     * End the current day.
     * 
     * @return <code>true</code> if they go home.
     */
    boolean end()
    {
        opinions += today;
        past++;
        hurt = false;
        gone = past >= days;
        return gone;
    }

    /**
     * Go home before the end of the stay, when the winter is over.
     */
    void leave()
    {
        gone = true;
    }

    /**
     * Read a party from a saved game. Its opinion of the day is not there: it is judged again.
     * 
     * @param file What was written.
     * @return The party.
     * @throws IllegalArgumentException If it is not valid.
     */
    static Party read(StateReader file)
    {
        final Party party = new Party(file.getInt(NUMBER_KEY, 0),
                                      file.getEnum(KIND_KEY, PartyKind.FAMILY),
                                      file.getInt(NAME_KEY, 0),
                                      file.getEnum(LEVEL_KEY, SkiLevel.INTERMEDIATE),
                                      file.getInt(SIZE_KEY, 1),
                                      new Gear(file.getBoolean(RENTING_KEY, false), file.getInt(BOARDERS_KEY, 0)),
                                      file.getInt(BUDGET_KEY, 0),
                                      file.getInt(DAYS_KEY, 1));
        party.past = file.getInt(PAST_KEY, 0);
        party.opinions = file.getDouble(OPINIONS_KEY, 0);
        party.riders = file.getInt(RIDERS_KEY, 0);
        party.lessons = Lessons.read(file.getPart(LESSONS_KEY));
        return party;
    }

    /**
     * Write the party for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(NUMBER_KEY, number);
        file.put(KIND_KEY, kind);
        file.put(NAME_KEY, name);
        file.put(LEVEL_KEY, level);
        file.put(SIZE_KEY, size);
        file.put(RENTING_KEY, gear.renting());
        file.put(BOARDERS_KEY, gear.boarders());
        file.put(RIDERS_KEY, riders);
        file.put(BUDGET_KEY, budget);
        file.put(DAYS_KEY, days);
        file.put(PAST_KEY, past);
        file.put(OPINIONS_KEY, opinions);
        if (lessons.getChildren() + lessons.getAdults() > 0)
        {
            file.putPart(LESSONS_KEY, lessons::write);
        }
    }

    /**
     * Set how many of them like the snowparks.
     * 
     * @param people The people, on skis or on a snowboard.
     */
    void setRiders(int people)
    {
        riders = people;
    }

    /**
     * Get how many of them like the snowparks.
     * 
     * @return The people, on skis or on a snowboard.
     */
    public int getRiders()
    {
        return riders;
    }

    /**
     * Choose what they learn during their stay.
     * 
     * @param chosen The lessons.
     */
    void setLessons(Lessons chosen)
    {
        lessons = chosen;
    }

    /**
     * Get what they learn.
     * 
     * @return The lessons, without any pupil for those who take none.
     */
    public Lessons getLessons()
    {
        return lessons;
    }

    /**
     * Tell whether some of them look for a class today: the lessons start on the day after they come.
     * 
     * @return <code>true</code> if they do.
     */
    public boolean isLearning()
    {
        return lessons.getPupils() > 0 && past > 0;
    }

    /**
     * Get the part of them who look for a class today.
     * 
     * @return From 0 to 1.
     */
    double getLearning()
    {
        return isLearning() ? (double) lessons.getPupils() / size : 0;
    }

    /**
     * End a day at the school, before the day itself: who earns a badge is proud of it, and those who all learnt
     * enough look for harder runs from the next day.
     * 
     * @param rules How long they learn.
     * @param ground Where the classes went.
     * @param pride The part of what was wrong that a badge makes forget.
     * @param book Takes the badges.
     */
    void learn(SchoolRules rules, Ground ground, double pride, BadgeBook book)
    {
        final Course badge = lessons.learn(rules, ground);
        if (badge != null)
        {
            final double share = (double) (lessons.getChildren() + lessons.getAdults()) / size;
            today = Maths.mix(today, 1, pride * share);
            for (int member = 0; member < size; member++)
            {
                if (isPupil(member))
                {
                    book.add(badge, isChild(member) ? Age.CHILD : Age.ADULT, isBoarder(member), 1);
                }
            }
            if (lessons.getChildren() + lessons.getAdults() == size)
            {
                level = SkiLevel.getLevel(badge, level);
            }
        }
    }

    /**
     * Tell whether those who learn are on a snowboard: the last one of them answers for all.
     * 
     * @return <code>true</code> on a snowboard, <code>false</code> on skis.
     */
    public boolean isBoardClass()
    {
        return isBoarder(size - 1);
    }

    /**
     * Tell whether one of them is a child.
     * 
     * @param member The rank of the person, from 0.
     * @return <code>true</code> for a child.
     */
    public boolean isChild(int member)
    {
        return kind == PartyKind.FAMILY && member >= PARENTS;
    }

    /**
     * Tell whether one of them takes lessons.
     * 
     * @param member The rank of the person, from 0.
     * @return <code>true</code> for a pupil.
     */
    boolean isPupil(int member)
    {
        return isChild(member) ? lessons.getChildren() > 0 : lessons.getAdults() > 0;
    }

    /**
     * Tell whether they went home.
     * 
     * @return <code>true</code> if they did.
     */
    public boolean isGone()
    {
        return gone;
    }

    /**
     * Get what they think of their stay until now, the current day included unless they left.
     * 
     * @return The opinion, from 0 to 1.
     */
    public double getSatisfaction()
    {
        return gone && past > 0 ? opinions / past : (opinions + today) / (past + 1);
    }

    /**
     * Get what they complain about the most.
     * 
     * @return The reason.
     */
    public Reason getReason()
    {
        return reason;
    }

    /**
     * Get its number.
     * 
     * @return The number, never given twice.
     */
    public int getNumber()
    {
        return number;
    }

    /**
     * Get who they are.
     * 
     * @return The kind.
     */
    public PartyKind getKind()
    {
        return kind;
    }

    /**
     * Get the number of their name.
     * 
     * @return The number, less than {@link Visitors#NAMES}.
     */
    public int getName()
    {
        return name;
    }

    /**
     * Get how well they ski.
     * 
     * @return The level.
     */
    public SkiLevel getLevel()
    {
        return level;
    }

    /**
     * Get how many they are.
     * 
     * @return The people.
     */
    public int getSize()
    {
        return size;
    }

    /**
     * Tell whether they rent their equipment.
     * 
     * @return <code>true</code> if they do, <code>false</code> if they have their own.
     */
    public boolean isRenting()
    {
        return gear.renting();
    }

    /**
     * Get the people on a snowboard.
     * 
     * @return How many of them, the others being on skis.
     */
    public int getBoarders()
    {
        return gear.boarders();
    }

    /**
     * Tell whether one of them is on a snowboard.
     * 
     * @param member The rank of the person, from 0.
     * @return <code>true</code> on a snowboard, <code>false</code> on skis.
     */
    public boolean isBoarder(int member)
    {
        return (member + number) % size < gear.boarders();
    }

    /**
     * Tell whether they have what they need to go down the runs today.
     * 
     * @return <code>false</code> if they rent and nothing was left for them.
     */
    public boolean isEquipped()
    {
        return equipped;
    }

    /**
     * Look for equipment in the shops of the town.
     * 
     * @param found Whether there was enough for them.
     */
    void setEquipped(boolean found)
    {
        equipped = found;
    }

    /**
     * Get what each one may spend.
     * 
     * @return The budget of a day, in Flakes.
     */
    public int getBudget()
    {
        return budget;
    }

    /**
     * Get how long they stay.
     * 
     * @return The days.
     */
    public int getDays()
    {
        return days;
    }

    /**
     * Get the day of their stay.
     * 
     * @return The day, 1 for the first one.
     */
    public int getDay()
    {
        return Math.min(past + 1, days);
    }
}
