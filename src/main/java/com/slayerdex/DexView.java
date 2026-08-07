package com.slayerdex;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** What the panel shows, once the search box, the filter chips and the sort are applied. */
final class DexView
{
    enum Sort
    {
        RECENT("Recently caught"),
        NAME("Name"),
        TOTAL("IV total"),
        KILLS("Kills");

        private final String label;

        Sort(String label)
        {
            this.label = label;
        }

        @Override
        public String toString()
        {
            return label;
        }
    }

    enum Filter
    {
        ALL("All"),
        PERFECT("Perfect"),
        SHINY("Shiny");

        private final String label;

        Filter(String label)
        {
            this.label = label;
        }

        String getLabel()
        {
            return label;
        }

        boolean accepts(DexEntry entry)
        {
            switch (this)
            {
                case PERFECT:
                    return entry.isPerfect();
                case SHINY:
                    return entry.isShiny();
                default:
                    return true;
            }
        }
    }

    private DexView()
    {
    }

    static List<DexEntry> apply(Collection<DexEntry> entries, String search, Filter filter, Sort sort)
    {
        String needle = search == null ? "" : search.trim().toLowerCase(Locale.ENGLISH);

        List<DexEntry> shown = new ArrayList<>();
        for (DexEntry entry : entries)
        {
            if (!filter.accepts(entry))
            {
                continue;
            }
            if (!needle.isEmpty()
                    && !entry.getSpecies().toLowerCase(Locale.ENGLISH).contains(needle))
            {
                continue;
            }
            shown.add(entry);
        }

        shown.sort(comparator(sort));
        return shown;
    }

    private static Comparator<DexEntry> comparator(Sort sort)
    {
        Comparator<DexEntry> byName = Comparator.comparing(
                DexEntry::getSpecies, String.CASE_INSENSITIVE_ORDER);

        switch (sort)
        {
            case RECENT:
                return Comparator.comparingLong(DexEntry::getLastActive).reversed().thenComparing(byName);
            case TOTAL:
                return Comparator.comparingInt(DexEntry::getIvTotal).reversed().thenComparing(byName);
            case KILLS:
                return Comparator.comparingInt(DexEntry::getTotalKills).reversed().thenComparing(byName);
            default:
                return byName;
        }
    }
}
