package com.slayerdex;

enum Stat
{
    ATTACK("Attack", "ATK"),
    STRENGTH("Strength", "STR"),
    DEFENCE("Defence", "DEF"),
    RANGED("Ranged", "RNG"),
    MAGIC("Magic", "MAG"),
    HITPOINTS("Hitpoints", "HP");

    private final String displayName;
    private final String shortName;

    Stat(String displayName, String shortName)
    {
        this.displayName = displayName;
        this.shortName = shortName;
    }

    String getDisplayName()
    {
        return displayName;
    }

    String getShortName()
    {
        return shortName;
    }
}
