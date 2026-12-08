package com.fastasyncworldedit.bukkit.util;

import com.fastasyncworldedit.core.util.FoliaUtil;
import com.fastasyncworldedit.core.util.TaskManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.World;
import com.sk89q.worldedit.bukkit.WorldEditPlugin;
import org.bukkit.plugin.Plugin;

import javax.annotation.Nonnull;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public class BukkitTaskManager extends TaskManager {

    private final Plugin plugin;
    private final AtomicInteger nextTaskId = new AtomicInteger();
    private final ConcurrentHashMap<Integer, ScheduledTask> regionTasks = new ConcurrentHashMap<>();

    public BukkitTaskManager(final Plugin plugin) {
        this.plugin = plugin;
    }

    public static <T> T syncRegion(World world, int chunkX, int chunkZ, Supplier<T> supplier) {
        if (!FoliaUtil.isFoliaServer()) {
            return TaskManager.taskManager().sync(supplier);
        }
        if (Bukkit.isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
            return supplier.get();
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        Bukkit.getRegionScheduler().execute(WorldEditPlugin.getInstance(), world, chunkX, chunkZ, () -> {
            try {
                future.complete(supplier.get());
            } catch (Throwable e) {
                future.completeExceptionally(e);
            }
        });
        return future.join();
    }

    @Override
    public int repeat(@Nonnull final Runnable runnable, final int interval) {
        if (FoliaUtil.isFoliaServer()) {
            int id = nextTaskId.incrementAndGet();
            regionTasks.put(id, this.plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(
                    this.plugin, scheduledTask -> runnable.run(), Math.max(1, interval), Math.max(1, interval)));
            return id;
        }
        return this.plugin.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, runnable, interval, interval);
    }

    @Override
    public int repeatAsync(@Nonnull final Runnable runnable, final int interval) {
        if (FoliaUtil.isFoliaServer()) {
            int id = nextTaskId.incrementAndGet();
            long period = Math.max(1, interval) * 50L;
            regionTasks.put(id, this.plugin.getServer().getAsyncScheduler().runAtFixedRate(
                    this.plugin, scheduledTask -> runnable.run(), period, period, TimeUnit.MILLISECONDS));
            return id;
        }
        return this.plugin.getServer().getScheduler().scheduleAsyncRepeatingTask(this.plugin, runnable, interval, interval);
    }

    @Override
    public void async(@Nonnull final Runnable runnable) {
        if (FoliaUtil.isFoliaServer()) {
            this.plugin.getServer().getAsyncScheduler().runNow(this.plugin, scheduledTask -> runnable.run());
            return;
        }
        this.plugin.getServer().getScheduler().runTaskAsynchronously(this.plugin, runnable).getTaskId();
    }

    @Override
    public void task(@Nonnull final Runnable runnable) {
        if (FoliaUtil.isFoliaServer()) {
            this.plugin.getServer().getGlobalRegionScheduler().run(this.plugin, scheduledTask -> runnable.run());
            return;
        }
        this.plugin.getServer().getScheduler().runTask(this.plugin, runnable).getTaskId();
    }

    @Override
    public void later(@Nonnull final Runnable runnable, final int delay) {
        if (FoliaUtil.isFoliaServer()) {
            if (delay == 0) {
                this.plugin.getServer().getGlobalRegionScheduler().run(this.plugin, scheduledTask -> runnable.run());
            } else {
                this.plugin.getServer().getGlobalRegionScheduler().runDelayed(this.plugin, scheduledTask -> runnable.run(), delay);
            }
            return;
        }
        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, runnable, delay).getTaskId();
    }

    @Override
    public void laterAsync(@Nonnull final Runnable runnable, final int delay) {
        if (FoliaUtil.isFoliaServer()) {
            if (delay == 0) {
                this.plugin.getServer().getAsyncScheduler().runNow(this.plugin, scheduledTask -> runnable.run());
            } else {
                this.plugin.getServer().getAsyncScheduler().runDelayed(this.plugin, scheduledTask -> runnable.run(), delay * 50L, TimeUnit.MILLISECONDS);
            }
            return;
        }
        this.plugin.getServer().getScheduler().runTaskLaterAsynchronously(this.plugin, runnable, delay);
    }

    @Override
    public void cancel(final int task) {
        if (task != -1) {
            if (FoliaUtil.isFoliaServer()) {
                ScheduledTask scheduled = regionTasks.remove(task);
                if (scheduled != null) {
                    scheduled.cancel();
                }
                return;
            }
            Bukkit.getScheduler().cancelTask(task);
        }
    }

}
