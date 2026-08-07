package com.slayerdex;

import com.google.gson.Gson;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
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
                .post(RequestBody.create(JSON, gson.toJson(
                        new Payload(message(player, milestone, result.getEntry())))))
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

    // Plain unicode, so they render for anyone. Custom emoji would tie the webhook to
    // whichever server hosted them.
    private static final String NEW_CATCH = "🔍";
    private static final String SHINY_MARK = "🌟";
    private static final String PERFECT_MARK = "🥇";
    private static final String PERFECT_SHINY_MARK = SHINY_MARK + PERFECT_MARK;

    static String message(String player, Milestone milestone, DexEntry entry)
    {
        String species = entry.getSpecies();
        String headline;

        switch (milestone)
        {
            case PERFECT_SHINY:
                // Not firstAttemptPerfect here. That says when the stats maxed, and the pair
                // completes on whichever of perfect or shiny landed second.
                headline = PERFECT_SHINY_MARK + " **" + player + "** maxed a shiny **" + species
                        + "**" + (entry.getTotalKills() == 1
                                ? " on the first catch!"
                                : " after " + entry.getTotalKills() + " kills!");
                break;
            case SHINY:
                headline = SHINY_MARK + " **" + player + "** caught a shiny **" + species
                        + "** on kill " + entry.getTotalKills() + "!";
                break;
            case PERFECT:
                headline = PERFECT_MARK + " **" + player + "** maxed **" + species + "**"
                        + (entry.isFirstAttemptPerfect()
                                ? " on the first catch!"
                                : " after " + entry.getTotalKills() + " kills!");
                break;
            default:
                headline = NEW_CATCH + " **" + player + "** caught a new **" + species
                        + "** for the first time!";
                break;
        }

        StringBuilder stats = new StringBuilder();
        for (Stat stat : Stat.values())
        {
            if (stat.ordinal() == 3)
            {
                stats.append('\n');
            }
            else if (stat.ordinal() > 0)
            {
                stats.append(" · ");
            }
            stats.append(stat.getDisplayName()).append(" **").append(entry.getIv(stat)).append("**");
        }

        return headline + "\n" + stats + "\n### Total IVs " + entry.getIvTotal() + "/"
                + DexEntry.PERFECT_TOTAL;
    }

    @Value
    private static class Payload
    {
        String content;
    }
}
