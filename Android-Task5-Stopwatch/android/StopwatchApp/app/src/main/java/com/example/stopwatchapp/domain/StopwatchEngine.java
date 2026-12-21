package com.example.stopwatchapp.domain;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StopwatchEngine {
    private Handler handler;
    private final Runnable updateRunnable;

    private long startTime = 0;
    private long elapsedTime = 0;
    private boolean running = false;

    private final List<Long> lapTotals = new ArrayList<>();
    private final List<Long> lapSplits = new ArrayList<>();
    private long lastLapTotal = 0;

    private final List<TimeListener> timeListeners = new ArrayList<>();
    private final List<LapListener> lapListeners = new ArrayList<>();

    public StopwatchEngine() {
        updateRunnable = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                notifyTimeChanged(getElapsedTime());
                if (handler != null) handler.postDelayed(this, 50);
            }
        };
    }

    private void ensureTicker() {
        if (handler != null) return;
        Looper looper = Looper.myLooper();
        if (looper != null) handler = new Handler(looper);
    }

    public interface TimeListener {
        void onTimeChanged(long millis);
    }

    public interface LapListener {
        void onLapRecorded(long totalMillis, long splitMillis);
        void onLapsCleared();
    }

    public void addTimeListener(TimeListener listener) {
        timeListeners.add(listener);
    }

    public void removeTimeListener(TimeListener listener) {
        timeListeners.remove(listener);
    }

    public void addLapListener(LapListener listener) {
        lapListeners.add(listener);
    }

    public void removeLapListener(LapListener listener) {
        lapListeners.remove(listener);
    }

    private void notifyTimeChanged(long millis) {
        for (TimeListener l : timeListeners) l.onTimeChanged(millis);
    }

    private void notifyLapRecorded(long totalMillis, long splitMillis) {
        for (LapListener l : lapListeners) l.onLapRecorded(totalMillis, splitMillis);
    }

    private void notifyLapsCleared() {
        for (LapListener l : lapListeners) l.onLapsCleared();
    }

    public void start() {
        if (running) return;
        ensureTicker();
        running = true;
        startTime = System.currentTimeMillis();
        if (handler != null) handler.post(updateRunnable);
    }

    public void stop() {
        if (!running) return;
        running = false;
        elapsedTime += System.currentTimeMillis() - startTime;
        if (handler != null) handler.removeCallbacks(updateRunnable);
    }

    public void reset() {
        stop();
        elapsedTime = 0;
        lastLapTotal = 0;
        lapTotals.clear();
        lapSplits.clear();
        notifyTimeChanged(0);
        notifyLapsCleared();
    }

    public long getElapsedTime() {
        if (running) return elapsedTime + (System.currentTimeMillis() - startTime);
        return elapsedTime;
    }

    public boolean isRunning() {
        return running;
    }

    public long getLastLapTotal() {
        return lapTotals.isEmpty() ? 0 : lastLapTotal;
    }

    public static String formatTime(long millis) {
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        long cs = (millis % 1000) / 10;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d.%02d", hours, minutes, seconds, cs);
    }

    public void recordLap() {
        long total = getElapsedTime();
        long split = total - lastLapTotal;
        lastLapTotal = total;
        lapTotals.add(total);
        lapSplits.add(split);
        notifyLapRecorded(total, split);
    }

    public void clearLaps() {
        lapTotals.clear();
        lapSplits.clear();
        lastLapTotal = 0;
        notifyLapsCleared();
    }

    public List<String> getLaps() {
        List<String> out = new ArrayList<>();
        for (long t : lapTotals) out.add(formatTime(t));
        return out;
    }

    public List<String> getLapSplits() {
        List<String> out = new ArrayList<>();
        for (long s : lapSplits) out.add(formatTime(s));
        return out;
    }

    public String getBestLapSplit() {
        long best = -1;
        for (long s : lapSplits) {
            if (s > 0 && (best < 0 || s < best)) best = s;
        }
        return best < 0 ? null : formatTime(best);
    }
}
