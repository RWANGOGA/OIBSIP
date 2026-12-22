package com.example.stopwatchapp.presentation;

import android.os.Bundle;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stopwatchapp.R;
import com.example.stopwatchapp.domain.StopwatchEngine;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements StopwatchEngine.TimeListener, StopwatchEngine.LapListener {
    private static final int DEFAULT_DISPLAY_SP = 50;
    private static final int WATCH_DISPLAY_SP = 96;
    private static final int DEFAULT_SPLIT_SP = 22;
    private static final int WATCH_SPLIT_SP = 34;

    private TextView tvDisplay;
    private TextView tvSplit;
    private TextView tvLapCount;
    private TextView tvLapsEmpty;
    private Button btnStart, btnStop, btnReset, btnLap, btnWatch;
    private LinearLayout lvLaps, lapsWrap;
    private StopwatchEngine engine;
    private final List<Lap> lapsChrono = new ArrayList<>();
    private final List<LapEntry> entries = new ArrayList<>();
    private long bestSplit = Long.MAX_VALUE;
    private boolean watchMode = false;

    private static class Lap {
        final long totalMillis;
        final long splitMillis;
        final int number;
        Lap(long totalMillis, long splitMillis, int number) {
            this.totalMillis = totalMillis;
            this.splitMillis = splitMillis;
            this.number = number;
        }
    }

    private static class LapEntry {
        final int number;
        final String split;
        final String total;
        final boolean best;
        LapEntry(int number, String split, String total, boolean best) {
            this.number = number;
            this.split = split;
            this.total = total;
            this.best = best;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvDisplay = findViewById(R.id.tv_display);
        tvSplit = findViewById(R.id.tv_split);
        tvLapCount = findViewById(R.id.tv_lap_count);
        tvLapsEmpty = findViewById(R.id.tv_laps_empty);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        btnReset = findViewById(R.id.btn_reset);
        btnLap = findViewById(R.id.btn_lap);
        btnWatch = findViewById(R.id.btn_watch);
        lvLaps = findViewById(R.id.lv_laps);
        lapsWrap = findViewById(R.id.laps_wrap);

        engine = new StopwatchEngine();
        engine.addTimeListener(this);
        engine.addLapListener(this);

        updateButtonStates();
        renderLaps();

        btnStart.setOnClickListener(v -> {
            engine.start();
            updateButtonStates();
        });
        btnStop.setOnClickListener(v -> {
            engine.stop();
            updateButtonStates();
        });
        btnReset.setOnClickListener(v -> {
            engine.reset();
            lapsChrono.clear();
            entries.clear();
            bestSplit = Long.MAX_VALUE;
            renderLaps();
            updateLapCount();
            updateButtonStates();
        });
        btnLap.setOnClickListener(v -> engine.recordLap());
        btnWatch.setOnClickListener(v -> toggleWatchMode());
    }

    private void toggleWatchMode() {
        watchMode = !watchMode;
        int displaySp = watchMode ? WATCH_DISPLAY_SP : DEFAULT_DISPLAY_SP;
        int splitSp = watchMode ? WATCH_SPLIT_SP : DEFAULT_SPLIT_SP;
        tvDisplay.setTextSize(displaySp);
        tvSplit.setTextSize(splitSp);
        btnWatch.setText(watchMode ? R.string.exit_watch_mode : R.string.watch_mode);
        lapsWrap.setVisibility(watchMode ? View.GONE : View.VISIBLE);
    }

    private void updateLapCount() {
        tvLapCount.setText(lapsChrono.size() + " lap" + (lapsChrono.size() == 1 ? "" : "s"));
    }

    private void refreshLaps() {
        entries.clear();
        long best = Long.MAX_VALUE;
        for (Lap lap : lapsChrono) {
            if (lap.splitMillis > 0 && lap.splitMillis < best) best = lap.splitMillis;
        }
        bestSplit = best;
        for (int i = lapsChrono.size() - 1; i >= 0; i--) {
            Lap lap = lapsChrono.get(i);
            entries.add(new LapEntry(lap.number, StopwatchEngine.formatTime(lap.splitMillis),
                    StopwatchEngine.formatTime(lap.totalMillis), lap.splitMillis == best));
        }
        renderLaps();
        updateLapCount();
    }

    private void renderLaps() {
        lvLaps.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (LapEntry e : entries) {
            View row = inflater.inflate(R.layout.item_lap, lvLaps, false);
            TextView num = row.findViewById(R.id.lap_num);
            TextView split = row.findViewById(R.id.lap_split);
            TextView star = row.findViewById(R.id.lap_star);
            TextView total = row.findViewById(R.id.lap_total);
            num.setText("Lap " + e.number);
            split.setText(e.split);
            star.setText("\u2605");
            star.setVisibility(e.best ? View.VISIBLE : View.GONE);
            total.setText(e.total);
            split.setTextColor(e.best ? 0xFF00FF88 : 0xFFFFFFFF);
            lvLaps.addView(row);
        }
        tvLapsEmpty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        lvLaps.setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void updateSplit() {
        long total = engine.getElapsedTime();
        long lastLap = engine.getLastLapTotal();
        long split = total - lastLap;
        tvSplit.setText("Split  " + StopwatchEngine.formatTime(split));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDisplay();
        updateSplit();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        engine.removeTimeListener(this);
        engine.removeLapListener(this);
    }

    private void refreshDisplay() {
        tvDisplay.setText(StopwatchEngine.formatTime(engine.getElapsedTime()));
    }

    @Override
    public void onTimeChanged(long millis) {
        refreshDisplay();
        updateSplit();
    }

    @Override
    public void onLapRecorded(long totalMillis, long splitMillis) {
        int number = lapsChrono.size() + 1;
        lapsChrono.add(new Lap(totalMillis, splitMillis, number));
        if (splitMillis > 0 && splitMillis < bestSplit) bestSplit = splitMillis;
        refreshLaps();
        vibrate();
    }

    @Override
    public void onLapsCleared() {
        lapsChrono.clear();
        entries.clear();
        bestSplit = Long.MAX_VALUE;
        renderLaps();
        updateLapCount();
    }

    private void vibrate() {
        Vibrator vibrator = getSystemService(Vibrator.class);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(60);
        }
    }

    private void updateButtonStates() {
        boolean running = engine.isRunning();
        btnStart.setEnabled(!running);
        btnStop.setEnabled(running);
        btnStart.setAlpha(running ? 0.4f : 1f);
        btnStop.setAlpha(running ? 1f : 0.4f);
    }
}
