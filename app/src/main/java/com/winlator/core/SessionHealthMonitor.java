package com.winlator.core;

import android.app.ActivityManager;
import android.content.Context;
import android.util.Log;

import java.util.List;

/**
 * GalgameBox session health guard.
 *
 * - Periodically records available memory and guest-process RSS (tag GalgameBoxHealth).
 * - If the activity is in the foreground but a guest process is unexpectedly SIGSTOPped
 *   (e.g. after a flaky pause/resume or overlay), sends SIGCONT so the game cannot stay frozen.
 * - When Android reports low memory / available RAM drops below the guard threshold, asks the
 *   activity to show a save-and-close-apps warning before the system starts thrashing.
 */
public class SessionHealthMonitor {
    private static final String TAG = "GalgameBoxHealth";
    private static final long SAMPLE_INTERVAL_MS = 10_000L;
    private static final long LOG_INTERVAL_MS = 60_000L;
    private static final long LOW_MEMORY_WARNING_COOLDOWN_MS = 120_000L;
    private static final long LOW_MEMORY_AVAIL_BYTES = 512L * 1024L * 1024L;

    public interface Callback {
        boolean isSessionForeground();
        void onLowMemoryWarning(long availMemBytes, long totalMemBytes);
    }

    private final Context context;
    private final Callback callback;
    private volatile boolean running;
    private Thread thread;
    private long lastLogTime;
    private long lastLowMemoryWarningTime;

    public SessionHealthMonitor(Context context, Callback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        thread = new Thread(this::run, "galgamebox-health");
        thread.setDaemon(true);
        thread.start();
    }

    public synchronized void stop() {
        running = false;
        Thread t = thread;
        thread = null;
        if (t != null) {
            t.interrupt();
            try {
                t.join(1000);
            } catch (InterruptedException ignored) {}
        }
    }

    private void run() {
        while (running) {
            try {
                sample();
            } catch (Throwable t) {
                Log.w(TAG, "health sample failed", t);
            }
            try {
                Thread.sleep(SAMPLE_INTERVAL_MS);
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    private void sample() {
        ActivityManager activityManager = (ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager == null) return;

        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(memoryInfo);

        boolean foreground = callback.isSessionForeground();
        int guestProcesses = 0;
        int resumedStopped = 0;
        long guestMemory = 0;

        List<ProcessHelper.PStat> processes = ProcessHelper.getChildProcesses();
        if (processes != null) {
            for (ProcessHelper.PStat process : processes) {
                if (!process.guestProcess) continue;
                guestProcesses++;
                guestMemory += ProcessHelper.getMemoryUsage(process.pid);
                if (foreground && process.state == ProcessHelper.PState.STOPPED) {
                    ProcessHelper.resumeProcess(process.pid);
                    resumedStopped++;
                }
            }
        }

        long now = System.currentTimeMillis();
        if (now - lastLogTime >= LOG_INTERVAL_MS) {
            lastLogTime = now;
            Log.i(TAG, "availMemMB=" + (memoryInfo.availMem / (1024 * 1024))
                    + " totalMemMB=" + (memoryInfo.totalMem / (1024 * 1024))
                    + " lowMemory=" + memoryInfo.lowMemory
                    + " thresholdMB=" + (memoryInfo.threshold / (1024 * 1024))
                    + " guestProcesses=" + guestProcesses
                    + " guestRssMB=" + (guestMemory / (1024 * 1024))
                    + " resumedStopped=" + resumedStopped);
        }

        if (resumedStopped > 0) {
            Log.w(TAG, "resumed " + resumedStopped + " unexpectedly suspended guest process(es)");
        }

        boolean lowMemory = memoryInfo.lowMemory || memoryInfo.availMem < LOW_MEMORY_AVAIL_BYTES;
        if (foreground && lowMemory && now - lastLowMemoryWarningTime >= LOW_MEMORY_WARNING_COOLDOWN_MS) {
            lastLowMemoryWarningTime = now;
            Log.w(TAG, "LOW MEMORY: availMemMB=" + (memoryInfo.availMem / (1024 * 1024)));
            callback.onLowMemoryWarning(memoryInfo.availMem, memoryInfo.totalMem);
        }
    }
}
