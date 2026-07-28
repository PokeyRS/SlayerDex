package com.slayerdex;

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
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.callback.ClientThread;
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
    private static final String HIGHLIGHT = "<col=ffff00>";
    private static final String SHINY = "<col=00ffff>";
    private static final String PERFECT = "<col=ff9040>";

    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private DexStore store;

    private final CatchEngine engine = new CatchEngine();

    private final Map<Integer, Integer> myDamage = new HashMap<>();
    private final Map<Integer, Integer> totalDamage = new HashMap<>();
    private final Set<Integer> credited = new HashSet<>();

    private Map<String, DexEntry> collection = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    private SlayerDexPanel panel;
    private NavigationButton navButton;
    private boolean saving;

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
            clientThread.invokeLater(this::loadCollection);
        }
    }

    @Override
    protected void shutDown()
    {
        clientToolbar.removeNavigation(navButton);
        navButton = null;
        panel = null;
        collection = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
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
            updatePanel();
            engine.reset();
            reset();
        }
        else if (state == GameState.HOPPING)
        {
            reset();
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
        updatePanel();
        log.debug("SlayerDex: loaded {} species", collection.size());
    }

    private void tryCredit(NPC npc)
    {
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
            log.debug("SlayerDex: skipped {} ({} of {} damage)", npc.getName(), mine, total);
            return;
        }

        String name = npc.getName();
        if (name == null)
        {
            return;
        }

        credited.add(index);
        registerKill(name);
    }

    private void registerKill(String species)
    {
        CatchResult result = engine.onKill(species, collection.get(species), System.currentTimeMillis());
        DexEntry entry = result.getEntry();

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
    }

    private void announce(CatchResult result)
    {
        DexEntry entry = result.getEntry();
        String species = entry.getSpecies();

        if (result.isFirstCatch())
        {
            say("Caught a new " + HIGHLIGHT + species + "</col>: " + entry.getIvString()
                    + " (" + entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL + ")");
        }
        else if (result.getImprovedStat() != null)
        {
            Stat stat = result.getImprovedStat();
            say("Your " + HIGHLIGHT + species + "</col> improved: " + stat.getDisplayName() + " "
                    + result.getImprovedFrom() + " to " + entry.getIv(stat)
                    + " (" + entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL + ")");
        }

        if (result.isNewShiny())
        {
            say(SHINY + "Shiny " + species + "!</col> Caught on kill " + entry.getTotalKills() + ".");
        }

        if (result.isNewPerfect())
        {
            String suffix = entry.isFirstAttemptPerfect()
                    ? " on the first catch. Keep that one."
                    : " after " + entry.getTotalKills() + " kills.";
            say(PERFECT + "Perfect " + species + "!</col> All 31s" + suffix);
        }
    }

    private void say(String message)
    {
        client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "SlayerDex: " + message, null);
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
