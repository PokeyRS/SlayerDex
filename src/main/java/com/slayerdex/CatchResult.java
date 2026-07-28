package com.slayerdex;

class CatchResult
{
    private final DexEntry entry;
    private final boolean firstCatch;
    private final Stat improvedStat;
    private final int improvedFrom;
    private final boolean newShiny;
    private final boolean newPerfect;

    CatchResult(DexEntry entry, boolean firstCatch, Stat improvedStat, int improvedFrom,
                boolean newShiny, boolean newPerfect)
    {
        this.entry = entry;
        this.firstCatch = firstCatch;
        this.improvedStat = improvedStat;
        this.improvedFrom = improvedFrom;
        this.newShiny = newShiny;
        this.newPerfect = newPerfect;
    }

    DexEntry getEntry()
    {
        return entry;
    }

    boolean isFirstCatch()
    {
        return firstCatch;
    }

    Stat getImprovedStat()
    {
        return improvedStat;
    }

    int getImprovedFrom()
    {
        return improvedFrom;
    }

    boolean isNewShiny()
    {
        return newShiny;
    }

    boolean isNewPerfect()
    {
        return newPerfect;
    }

    boolean isNotable()
    {
        return firstCatch || improvedStat != null || newShiny;
    }
}
