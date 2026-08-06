package com.slayerdex;

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
        name = "SlayerDex",
        description = "Collect every monster you slay and chase perfect stats and shinies",
        tags = {"collection", "slayer", "combat", "tracker", "monster"}
)
public class SlayerDexPlugin extends Plugin
{
    @Inject
    private Client client;

    @Inject
    private ChatMessageManager chatMessageManager;

    @Inject
    private SlayerDexConfig config;

    @Inject
    private ClientThread clientThread;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private DexStore store;

    @Inject
    private DexWebhook webhook;

    private final CatchEngine engine = new CatchEngine();

    private final Map<Integer, Integer> myDamage = new HashMap<>();
    private final Map<Integer, Integer> totalDamage = new HashMap<>();
    private final Set<Integer> credited = new HashSet<>();

    private Map<String, DexEntry> collection = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    private SlayerDexPanel panel;
    private NavigationButton navButton;
    private boolean saving;

    // LOGGED_IN also fires on every region change and world hop, so without this the whole
    // collection is read back from config each time the player crosses a boundary.
    private boolean loaded;

    @Provides
    SlayerDexConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(SlayerDexConfig.class);
    }

    @Override
    protected void startUp()
    {
        panel = new SlayerDexPanel();

        BufferedImage icon = ImageUtil.loadImageResource(getClass(), "/icon.png");
        navButton = NavigationButton.builder()
                .tooltip("SlayerDex")
                .icon(icon)
                .priority(6)
                .panel(panel)
                .build();
        clientToolbar.addNavigation(navButton);

        panel.update(Collections.emptyList());

        // The plugin can be switched on mid-session, which is the one path where no profile
        // event will arrive to trigger the initial load.
        if (client.getGameState() == GameState.LOGGED_IN)
        {
            clientThread.invokeLater(this::loadWhenProfileReady);
        }
    }

    @Override
    protected void shutDown()
    {
        clientToolbar.removeNavigation(navButton);
        navButton = null;
        panel = null;
        collection = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        loaded = false;
        engine.reset();
        reset();
    }

    @Subscribe
    public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
    {
        loadCollection();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        GameState state = event.getGameState();
        if (state == GameState.LOGIN_SCREEN)
        {
            collection = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            loaded = false;
            updatePanel();
            engine.reset();
            reset();
        }
        else if (state == GameState.HOPPING)
        {
            reset();
        }
        else if (state == GameState.LOGGED_IN)
        {
            // ConfigManager only announces a profile change when the key actually changes, so
            // reconnecting to the same account is silent. Without this the collection stays
            // empty from the login screen wipe and the next kill is taken for a first catch.
            clientThread.invokeLater(this::loadWhenProfileReady);
        }
    }

    private boolean loadWhenProfileReady()
    {
        if (client.getGameState() != GameState.LOGGED_IN || loaded)
        {
            return true;
        }
        if (!store.hasProfile())
        {
            // Asking too early gets an empty collection back, which is the bug this exists to
            // avoid, so wait for the account to resolve.
            return false;
        }
        loadCollection();
        return true;
    }

    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if (event.getType() != ChatMessageType.GAMEMESSAGE)
        {
            return;
        }

        String boss = SubdueMessage.bossFrom(event.getMessage());
        if (boss != null)
        {
            registerKill(boss);
        }
    }

    @Subscribe
    public void onHitsplatApplied(HitsplatApplied event)
    {
        if (!(event.getActor() instanceof NPC))
        {
            return;
        }

        Hitsplat hitsplat = event.getHitsplat();
        boolean mine = hitsplat.isMine();

        // Poison, venom, burn and heal splats are attributed to nobody, so counting them in the
        // total would dilute the share of whoever actually did the damage. Your own venom is not
        // reported as yours, and on a long fight it is enough to lose you the kill credit.
        if (!mine && !hitsplat.isOthers())
        {
            return;
        }

        int index = ((NPC) event.getActor()).getIndex();
        int amount = hitsplat.getAmount();

        totalDamage.merge(index, amount, Integer::sum);
        if (mine)
        {
            myDamage.merge(index, amount, Integer::sum);
        }
    }

    // ActorDeath is the primary kill signal. It can occasionally be missed, so
    // onNpcDespawned re-checks any damaged NPC that left while flagged dead.
    @Subscribe
    public void onActorDeath(ActorDeath event)
    {
        if (event.getActor() instanceof NPC)
        {
            tryCredit((NPC) event.getActor());
        }
    }

    @Subscribe
    public void onNpcDespawned(NpcDespawned event)
    {
        NPC npc = event.getNpc();
        if (npc.isDead())
        {
            tryCredit(npc);
        }
        forget(npc.getIndex());
    }

    private void loadCollection()
    {
        // The first save on an account creates its profile, and ConfigManager announces that as a
        // profile change before it writes the value. Reloading there would drop the entry that
        // is mid-save and the next kill would catch the species fresh all over again.
        if (saving)
        {
            return;
        }

        collection = store.load();
        loaded = true;
        updatePanel();
        log.debug("SlayerDex: loaded {} species", collection.size());
    }

    private void tryCredit(NPC npc)
    {
        // Before the damage rule, or an unnamed npc that beats the rule still gets this far,
        // and one that loses it is never identified in the log.
        if (!DexEntry.isUsableSpecies(npc.getName()))
        {
            log.debug("SlayerDex: ignoring unnamed npc id {}", npc.getId());
            return;
        }

        int index = npc.getIndex();
        if (credited.contains(index))
        {
            return;
        }

        int mine = myDamage.getOrDefault(index, 0);
        if (mine <= 0)
        {
            return;
        }

        // require the majority of the damage so other players cannot steal the catch
        int total = totalDamage.getOrDefault(index, 0);
        if (mine * 2 < total)
        {
            log.debug("SlayerDex: skipped {} id {} ({} of {} damage)", npc.getName(), npc.getId(), mine, total);
            return;
        }

        credited.add(index);
        registerKill(npc.getName());
    }

    private void registerKill(String species)
    {
        CatchResult result = engine.onKill(species, collection.get(species), System.currentTimeMillis());
        DexEntry entry = result.getEntry();

        // A species we think is new but which is already on the profile means the collection
        // in memory is stale, not that the player found something. Saving would put a fresh
        // roll over a real record, so reload and let the next kill count instead.
        if (result.isFirstCatch() && store.exists(species))
        {
            log.warn("SlayerDex: {} is stored but missing from memory, reloading rather than"
                    + " overwriting it", species);
            loadCollection();
            return;
        }

        if (result.isFirstCatch())
        {
            collection.put(species, entry);
        }

        // Saved on every credited kill, not just on an improvement, so the kill count and the
        // milestone fields derived from it survive a restart.
        saving = true;
        try
        {
            store.save(entry);
        }
        finally
        {
            saving = false;
        }

        updatePanel();

        if (result.isNotable())
        {
            announce(result);
        }

        // Read here rather than inside the webhook, the local player is only safe to touch
        // on the client thread and the request itself goes out on okhttp's pool.
        Player local = client.getLocalPlayer();
        if (local != null && local.getName() != null)
        {
            webhook.send(local.getName(), result);
        }
    }

    private void announce(CatchResult result)
    {
        DexEntry entry = result.getEntry();
        String species = entry.getSpecies();

        if (result.isFirstCatch())
        {
            say(prefix()
                    .append(ChatColorType.NORMAL)
                    .append("Caught a new ")
                    .append(config.speciesColor(), species)
                    .append(ChatColorType.NORMAL)
                    .append(". " + entry.getIvString() + ". " + totalIvs(entry)));
        }
        else if (result.getImprovedStat() != null)
        {
            Stat stat = result.getImprovedStat();
            int from = result.getImprovedFrom();
            int to = entry.getIv(stat);
            say(prefix()
                    .append(config.speciesColor(), species)
                    .append(ChatColorType.NORMAL)
                    .append(" improved! ")
                    .append(config.improvementColor(),
                            stat.getDisplayName() + " " + from + " -> " + to + " (+" + (to - from) + ")")
                    .append(ChatColorType.NORMAL)
                    .append(". " + totalIvs(entry)));
        }

        if (result.isNewShiny())
        {
            say(prefix()
                    .append(config.shinyColor(), "Shiny " + species + "!")
                    .append(ChatColorType.NORMAL)
                    .append(" Caught on kill " + entry.getTotalKills() + "."));
        }

        if (result.isNewPerfect())
        {
            String suffix = entry.isFirstAttemptPerfect()
                    ? " on the first catch. Keep that one."
                    : " after " + entry.getTotalKills() + " kills.";
            say(prefix()
                    .append(config.perfectColor(), "Perfect " + species + "!")
                    .append(ChatColorType.NORMAL)
                    .append(" All 31s" + suffix));
        }
    }

    private ChatMessageBuilder prefix()
    {
        return new ChatMessageBuilder()
                .append(config.pluginNameColor(), "SlayerDex: ");
    }

    private static String totalIvs(DexEntry entry)
    {
        return "Total IVs " + entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL;
    }

    private void say(ChatMessageBuilder message)
    {
        chatMessageManager.queue(QueuedMessage.builder()
                .type(ChatMessageType.GAMEMESSAGE)
                .runeLiteFormattedMessage(message.build())
                .build());
    }

    private void updatePanel()
    {
        if (panel != null)
        {
            // Snapshot, because the panel rebuilds on the Swing thread while the client thread
            // keeps mutating the collection.
            panel.update(new ArrayList<>(collection.values()));
        }
    }

    private void forget(int index)
    {
        myDamage.remove(index);
        totalDamage.remove(index);
        credited.remove(index);
    }

    private void reset()
    {
        myDamage.clear();
        totalDamage.clear();
        credited.clear();
    }
}
