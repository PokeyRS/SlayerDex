package com.slayerdex;

import java.util.Arrays;
import java.util.Random;

/**
 * Standalone reference that measures how long the grind to a perfect entry actually takes.
 * Not part of the plugin. Run with: ./gradlew -q runGrindSim
 */
public class GrindSim
{
    private static final int TRIALS = 100_000;
    private static final String SPECIES = "Goblin";

    public static void main(String[] args)
    {
        int trials = args.length > 0 ? Integer.parseInt(args[0]) : TRIALS;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 20240604L;

        Random seeds = new Random(seed);
        int[] killsToPerfect = new int[trials];
        int firstAttemptPerfect = 0;

        for (int i = 0; i < trials; i++)
        {
            CatchEngine engine = new CatchEngine(new Random(seeds.nextLong()));
            DexEntry entry = engine.onKill(SPECIES, null, 0L).getEntry();
            if (entry.isPerfect())
            {
                firstAttemptPerfect++;
            }

            int kills = 1;
            while (!entry.isPerfect())
            {
                engine.onKill(SPECIES, entry, 0L);
                kills++;
            }
            killsToPerfect[i] = kills;
        }

        Arrays.sort(killsToPerfect);
        System.out.printf("trials            %d%n", trials);
        System.out.printf("mean              %.0f%n", Arrays.stream(killsToPerfect).average().orElse(0));
        System.out.printf("p10               %d%n", percentile(killsToPerfect, 10));
        System.out.printf("median            %d%n", percentile(killsToPerfect, 50));
        System.out.printf("p90               %d%n", percentile(killsToPerfect, 90));
        System.out.printf("p99               %d%n", percentile(killsToPerfect, 99));
        System.out.printf("max               %d%n", killsToPerfect[trials - 1]);
        System.out.printf("first-attempt 186 %d of %d%n", firstAttemptPerfect, trials);
    }

    private static int percentile(int[] sorted, int p)
    {
        int index = (int) Math.ceil(p / 100.0 * sorted.length) - 1;
        return sorted[Math.max(0, index)];
    }
}
