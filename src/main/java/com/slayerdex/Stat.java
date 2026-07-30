package com.slayerdex;

import net.runelite.api.Skill;

enum Stat
{
    ATTACK("Attack", "ATK", Skill.ATTACK),
    STRENGTH("Strength", "STR", Skill.STRENGTH),
    DEFENCE("Defence", "DEF", Skill.DEFENCE),
    RANGED("Ranged", "RNG", Skill.RANGED),
    MAGIC("Magic", "MAG", Skill.MAGIC),
    HITPOINTS("Hitpoints", "HP", Skill.HITPOINTS);

    private final String displayName;
    private final String shortName;
    private final Skill skill;

    Stat(String displayName, String shortName, Skill skill)
    {
        this.displayName = displayName;
        this.shortName = shortName;
        this.skill = skill;
    }

    String getDisplayName()
    {
        return displayName;
    }

    String getShortName()
    {
        return shortName;
    }

    Skill getSkill()
    {
        return skill;
    }
}
