package com.slayerdex;

import com.google.inject.Provides;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
        name = "SlayerDex"
)
public class SlayerDexPlugin extends Plugin
{
    @Inject
    private Client client;

    @Inject
    private SlayerDexConfig config;

    private final Map<Integer, Integer> myDamage = new HashMap<>();
    private final Map<Integer, Integer> totalDamage = new HashMap<>();
    private final Set<Integer> credited = new HashSet<>();

    @Override
    protected void startUp()
    {
        reset();
    }

    @Override
    protected void shutDown()
    {
        reset();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        GameState state = event.getGameState();
        if (state == GameState.LOGGED_IN)
        {
            client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", config.greeting(), null);
        }
        else if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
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

        int index = ((NPC) event.getActor()).getIndex();
        int amount = event.getHitsplat().getAmount();

        totalDamage.merge(index, amount, Integer::sum);
        if (event.getHitsplat().isMine())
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
        client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "You caught a " + name + "!", null);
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

    @Provides
    SlayerDexConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(SlayerDexConfig.class);
    }
}