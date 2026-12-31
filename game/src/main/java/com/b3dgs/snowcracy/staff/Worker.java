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
package com.b3dgs.snowcracy.staff;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Somebody hired for the winter.
 */
public final class Worker
{
    /** The mood of somebody with the usual pay and enough colleagues. */
    static final double USUAL_MOOD = 0.7;
    /** The form of somebody who works as planned. */
    static final double USUAL_FORM = 0.85;
    /** The most winters that raise the pay. */
    private static final int OLDEST = 5;
    /** The work of somebody without skill nor form. */
    private static final double LEAST = 0.7;
    /** The work the skill adds. */
    private static final double BY_SKILL = 0.25;
    /** The work the form adds. */
    private static final double BY_FORM = 0.1;
    /** The least skill of a newcomer. */
    private static final double BEGINNER = 0.35;
    /** The most skill of a newcomer. */
    private static final double EXPERT = 0.85;
    /** The skill those who live there have more. */
    private static final double LOCAL = 0.1;
    /** How much the pay changes the mood. */
    private static final double BY_PAY = 1;
    /** How much the form changes the mood. */
    private static final double BY_TIREDNESS = 0.8;
    /** The part of the way the mood goes in a day. */
    private static final double MOODY = 0.05;
    /** How much two people differ. */
    private static final double CHARACTER = 0.2;
    /** The letters a family name can start with. */
    private static final int LETTERS = 26;
    /** The name of the number in a saved game. */
    private static final String ID_KEY = "id";
    /** The name of the trade. */
    private static final String TRADE_KEY = "trade";
    /** The name of whether they live there. */
    private static final String LOCAL_KEY = "local";
    /** The name of the winters done. */
    private static final String WINTERS_KEY = "winters";
    /** The name of the skill. */
    private static final String SKILL_KEY = "skill";
    /** The name of the form. */
    private static final String FORM_KEY = "form";
    /** The name of the mood. */
    private static final String MOOD_KEY = "mood";
    /** The name of the days off left. */
    private static final String DAYS_KEY = "days";
    /** The name of the reason of the days off. */
    private static final String ABSENCE_KEY = "absence";

    /** The rules. */
    private final LifeRules rules;
    /** The number, never given twice. */
    private final int id;
    /** The trade. */
    private final Trade trade;
    /** Whether they live there. */
    private final boolean resident;
    /** The name. */
    private final String name;
    /** What a day takes from them, compared to others. */
    private final double weakness;
    /** What they feel more than others. */
    private final double cheer;
    /** The winters already done. */
    private int winters;
    /** The skill for the trade, from 0 to 1. */
    private double skill;
    /** The form, from 0 to 1. */
    private double form = 1;
    /** The mood, from 0 to 1. */
    private double mood;
    /** The days off left. */
    private int days;
    /** Why they are off. */
    private Absence absence = Absence.SICK;

    /**
     * Create somebody new.
     * 
     * @param rules The rules.
     * @param seed What makes the people of this resort different from others.
     * @param id The number, never given twice.
     * @param trade The trade.
     * @param resident Whether they live there.
     */
    Worker(LifeRules rules, long seed, int id, Trade trade, boolean resident)
    {
        super();
        this.rules = rules;
        this.id = id;
        this.trade = trade;
        this.resident = resident;
        // The same person has the same character in a game that goes on.
        final RandomSource random = new RandomSource(RandomSource.mix64(seed + id));
        final int first = (int) (random.nextDouble() * rules.names().size());
        name = rules.names().get(first) + " " + (char) ('A' + (int) (random.nextDouble() * LETTERS)) + ".";
        weakness = Maths.mix(1 - CHARACTER, 1 + CHARACTER, random.nextDouble());
        cheer = Maths.mix(-CHARACTER / 2, CHARACTER / 2, random.nextDouble());
        skill = Maths.mix(BEGINNER, EXPERT, random.nextDouble()) + (resident ? LOCAL : 0);
        mood = USUAL_MOOD + cheer;
    }

    /**
     * Read somebody from a saved game.
     * 
     * @param rules The rules.
     * @param seed What makes the people of this resort different from others.
     * @param file What was written.
     * @return The person.
     */
    static Worker read(LifeRules rules, long seed, StateReader file)
    {
        final Worker worker = new Worker(rules,
                                         seed,
                                         file.getInt(ID_KEY, 0),
                                         file.getEnum(TRADE_KEY, Trade.CREW),
                                         file.getBoolean(LOCAL_KEY, false));
        worker.winters = Math.max(0, file.getInt(WINTERS_KEY, 0));
        worker.skill = Maths.clamp(file.getDouble(SKILL_KEY, worker.skill), 0, 1);
        worker.form = Maths.clamp(file.getDouble(FORM_KEY, worker.form), 0, 1);
        worker.mood = Maths.clamp(file.getDouble(MOOD_KEY, worker.mood), 0, 1);
        worker.days = Math.max(0, file.getInt(DAYS_KEY, 0));
        worker.absence = file.getEnum(ABSENCE_KEY, worker.absence);
        return worker;
    }

    /**
     * Write what changes, and what tells who it is.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(ID_KEY, id);
        file.put(TRADE_KEY, trade);
        file.put(LOCAL_KEY, resident);
        file.put(WINTERS_KEY, winters);
        file.put(SKILL_KEY, skill);
        file.put(FORM_KEY, form);
        file.put(MOOD_KEY, mood);
        file.put(DAYS_KEY, days);
        file.put(ABSENCE_KEY, absence);
    }

    /**
     * Live a day of winter.
     * 
     * @param load The work there was for each one at work, 1 as planned and 0 with nothing to do.
     * @param pay The pay, in percent of the usual one.
     */
    void live(double load, int pay)
    {
        final double work = isAway() ? 0 : load;
        // With the work of others added, a day is much harder: the sixth power of it.
        final double cube = work * work * work;
        form = Maths.clamp(form + rules.rest() * (1 - form) - rules.effort() * weakness * cube * cube, 0, 1);
        skill += work > 0 ? rules.learning() * (1 - skill) : 0;
        final double raise = (pay - StaffRules.USUAL) / (double) StaffRules.USUAL;
        final double aim = USUAL_MOOD + cheer + BY_PAY * raise + BY_TIREDNESS * (form - USUAL_FORM);
        mood = Maths.clamp(Maths.mix(mood, aim, MOODY), 0, 1);
        days = Math.max(0, days - 1);
    }

    /**
     * Take days off, or not.
     * 
     * @param random The numbers of this person for this day.
     */
    void draw(RandomSource random)
    {
        if (!isAway() && random.nextDouble() < rules.leave() + rules.weary() * (1 - form))
        {
            absence = Absence.draw(random.nextDouble());
            final int most = absence == Absence.INJURED ? 2 * rules.longest() : rules.longest();
            days = 1 + (int) (random.nextDouble() * most);
        }
    }

    /**
     * End the winter: the next one starts rested and with another mood.
     */
    void leave()
    {
        winters++;
        form = 1;
        mood = USUAL_MOOD + cheer;
        days = 0;
    }

    /**
     * Tell whether the person comes back the next winter.
     * 
     * @param random The numbers of this person for this winter.
     * @return <code>true</code> if so.
     */
    boolean isLoyal(RandomSource random)
    {
        return resident || random.nextDouble() < rules.loyal() * mood;
    }

    /**
     * Get the number.
     * 
     * @return The number, never given twice.
     */
    int getId()
    {
        return id;
    }

    /**
     * Get what the person can do in a day.
     * 
     * @return The work, about 1, and 0 for a day off.
     */
    double getWork()
    {
        return isAway() ? 0 : LEAST + BY_SKILL * skill + BY_FORM * form;
    }

    /**
     * Get what the winters already done change in the pay.
     * 
     * @return What the pay of the trade is multiplied by.
     */
    double getSeniority()
    {
        return 1 + rules.seniority() * Math.min(OLDEST, winters);
    }

    /**
     * Get the name.
     * 
     * @return The name.
     */
    public String getName()
    {
        return name;
    }

    /**
     * Get the trade.
     * 
     * @return The trade.
     */
    public Trade getTrade()
    {
        return trade;
    }

    /**
     * Get the winters already done here.
     * 
     * @return The count, 0 for a newcomer.
     */
    public int getWinters()
    {
        return winters;
    }

    /**
     * Get the skill for the trade.
     * 
     * @return The skill, from 0 to 1.
     */
    public double getSkill()
    {
        return skill;
    }

    /**
     * Get the form.
     * 
     * @return The form, from 0 for somebody worn out to 1 for somebody rested.
     */
    public double getForm()
    {
        return form;
    }

    /**
     * Get the mood.
     * 
     * @return The mood, from 0 to 1.
     */
    public double getMood()
    {
        return mood;
    }

    /**
     * Tell whether it is a day off.
     * 
     * @return <code>true</code> if so.
     */
    public boolean isAway()
    {
        return days > 0;
    }

    /**
     * Get why it is a day off.
     * 
     * @return The reason, <code>null</code> at work.
     */
    public Absence getAbsence()
    {
        return isAway() ? absence : null;
    }
}
