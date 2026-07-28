package com.slayerdex;

enum Stat
{
    ATTACK("Attack"),
    STRENGTH("Strength"),
    DEFENCE("Defence"),
    RANGED("Ranged"),
    MAGIC("Magic"),
    HITPOINTS("Hitpoints");

    private final String displayName;

    Stat(String displayName)
    {
        this.displayName = displayName;
    }

    String getDisplayName()
    {
        return displayName;
    }
}
