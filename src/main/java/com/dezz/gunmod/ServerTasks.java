package com.dezz.gunmod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tiny scheduler so kill effects can play out over several ticks. */
@Mod.EventBusSubscriber(modid = DezzGunmod.MODID)
public final class ServerTasks {
    private static final List<Object[]> TASKS = new ArrayList<>();

    public static void after(int ticks, Runnable r) { TASKS.add(new Object[]{Math.max(1, ticks), r}); }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TASKS.isEmpty()) return;
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Object[]> it = TASKS.iterator(); it.hasNext(); ) {
            Object[] o = it.next();
            int t = (Integer) o[0] - 1;
            if (t <= 0) { due.add((Runnable) o[1]); it.remove(); } else o[0] = t;
        }
        due.forEach(Runnable::run);
    }
}
