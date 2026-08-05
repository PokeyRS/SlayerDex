package com.slayerdex;

import com.google.gson.Gson;
import java.awt.Color;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.ColorScheme;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Slf4j
@Singleton
class DexWebhook
{
    private static final MediaType JSON = MediaType.parse("application/json");

    private final OkHttpClient okHttpClient;
    private final SlayerDexConfig config;
    private final Gson gson;

    @Inject
    DexWebhook(OkHttpClient okHttpClient, SlayerDexConfig config, Gson gson)
    {
        this.okHttpClient = okHttpClient;
        this.config = config;
        this.gson = gson;
    }

    // Highest first. One kill can be a first catch, a shiny and a perfect all at once, and
    // that should read as one event rather than three messages.
    enum Milestone
    {
        PERFECT_SHINY,
        SHINY,
        PERFECT,
        FIRST_CATCH
    }

    void send(String player, CatchResult result)
    {
        if (!config.webhookEnabled())
        {
            return;
        }

        Milestone milestone = highest(result, this::enabled);
        if (milestone == null)
        {
            return;
        }

        HttpUrl url = HttpUrl.parse(config.webhookUrl().trim());
        if (url == null)
        {
            return;
        }

        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(JSON, gson.toJson(new Payload(
                        Collections.singletonList(embed(player, milestone, result.getEntry()))))))
                .build();

        okHttpClient.newCall(request).enqueue(new Callback()
        {
            @Override
            public void onFailure(Call call, IOException e)
            {
                log.debug("SlayerDex: webhook failed", e);
            }

            @Override
            public void onResponse(Call call, Response response)
            {
                if (!response.isSuccessful())
                {
                    log.debug("SlayerDex: webhook returned {}", response.code());
                }
                response.close();
            }
        });
    }

    private boolean enabled(Milestone milestone)
    {
        switch (milestone)
        {
            case PERFECT_SHINY:
                return config.webhookPerfectShiny();
            case SHINY:
                return config.webhookShiny();
            case PERFECT:
                return config.webhookPerfect();
            case FIRST_CATCH:
                return config.webhookFirstCatch();
            default:
                return false;
        }
    }

    static Milestone highest(CatchResult result, java.util.function.Predicate<Milestone> enabled)
    {
        DexEntry entry = result.getEntry();
        for (Milestone milestone : Milestone.values())
        {
            if (occurred(milestone, result, entry) && enabled.test(milestone))
            {
                return milestone;
            }
        }
        return null;
    }

    private static boolean occurred(Milestone milestone, CatchResult result, DexEntry entry)
    {
        switch (milestone)
        {
            case PERFECT_SHINY:
                // Stamped on the kill that completed the pair, whichever half came second.
                return entry.getKillsToPerfectShiny() != null
                        && entry.getKillsToPerfectShiny() == entry.getTotalKills();
            case SHINY:
                return result.isNewShiny();
            case PERFECT:
                return result.isNewPerfect();
            case FIRST_CATCH:
                return result.isFirstCatch();
            default:
                return false;
        }
    }

    static Embed embed(String player, Milestone milestone, DexEntry entry)
    {
        String species = entry.getSpecies();
        String stats = entry.getIvString() + " (" + entry.getIvTotal() + "/"
                + DexEntry.PERFECT_TOTAL + ")";
        String how = entry.isFirstAttemptPerfect()
                ? " on the first catch."
                : " after " + entry.getTotalKills() + " kills.";

        switch (milestone)
        {
            case PERFECT_SHINY:
                // Not firstAttemptPerfect here. That says when the stats maxed, and the pair
                // completes on whichever of perfect or shiny landed second.
                return new Embed("Perfect shiny " + species + "!",
                        player + " maxed a shiny " + species
                                + (entry.getTotalKills() == 1
                                        ? " on the first catch."
                                        : " after " + entry.getTotalKills() + " kills.")
                                + "\n" + stats,
                        rgb(DexPalette.PERFECT));
            case SHINY:
                return new Embed("Shiny " + species + "!",
                        player + " got a shiny on kill " + entry.getTotalKills() + ".\n" + stats,
                        rgb(DexPalette.SHINY));
            case PERFECT:
                return new Embed("Perfect " + species + "!",
                        player + " maxed a " + species + how + "\n" + stats,
                        rgb(DexPalette.PERFECT));
            default:
                return new Embed("Caught " + species,
                        player + " caught a " + species + ".\n" + stats,
                        rgb(ColorScheme.BRAND_ORANGE));
        }
    }

    private static int rgb(Color color)
    {
        return color.getRGB() & 0xFFFFFF;
    }

    @Value
    static class Embed
    {
        String title;
        String description;
        int color;
    }

    @Value
    private static class Payload
    {
        List<Embed> embeds;
    }
}
