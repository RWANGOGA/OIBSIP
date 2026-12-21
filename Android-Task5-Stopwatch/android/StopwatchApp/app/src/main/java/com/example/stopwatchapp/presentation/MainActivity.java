package com.example.stopwatchapp.presentation;

import android.os.Bundle;
import android.os.Vibrator;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stopwatchapp.R;
import com.example.stopwatchapp.domain.StopwatchEngine;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements StopwatchEngine.TimeListener, StopwatchEngine.LapListener {
    private static final int DEFAULT_DISPLAY_SP = 56;
    private static final int WATCH_DISPLAY_SP = 96;
    private static final int DEFAULT_SPLIT_SP = 20;
    private static final int WATCH_SPLIT_SP = 30;

    private TextView tvDisplay;
    private TextView tvSplit;
    private TextView tvLapCount;
    private Button btnStart, btnStop, btnReset, btnLap, btnWatch;
    private ListView lvLaps;
    private StopwatchEngine engine;
    private final List<Lap> lapsChrono = new ArrayList<>();
    private final List<LapEntry> entries = new ArrayList<>();
    private LapAdapter adapter;
    private long bestSplit = Long.MAX_VALUE;
    private boolean watchMode = false;
    private boolean justCalculated = false;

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

    private class LapAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return entries.size();
        }

        @Override
        public Object getItem(int position) {
            return entries.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LapEntry e = entries.get(position);
            if (convertView == null) {
                convertView = getLayoutInflater().inflate(R.layout.item_lap, parent, false);
            }
            TextView num = convertView.findViewById(R.id.lap_num);
            TextView split = convertView.findViewById(R.id.lap_split);
            TextView total = convertView.findViewById(R.id.lap_total);
            num.setText("Lap " + e.number);
            split.setText(e.split);
            total.setText(e.total);
            if (e.best) {
                split.setText(e.split + "  ★");
                split.setTextColor(0xFF00FF88);
            } else {
                split.setTextColor(0xFFFFFFFF);
            }
            return convertView;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvDisplay = findViewById(R.id.tv_display);
        tvSplit = findViewById(R.id.tv_split);
        tvLapCount = findViewById(R.id.tv_lap_count);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        btnReset = findViewById(R.id.btn_reset);
        btnLap = findViewById(R.id.btn_lap);
        btnWatch = findViewById(R.id.btn_watch);
        lvLaps = findViewById(R.id.lv_laps);

        engine = new StopwatchEngine();
        engine.addTimeListener(this);
        engine.addLapListener(this);

        adapter = new LapAdapter();
        lvLaps.setAdapter(adapter);

        updateButtonStates();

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
            adapter.notifyDataSetChanged();
            bestSplit = Long.MAX_VALUE;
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
        btnWatch.setText(watchMode ? "Exit watch" : "Watch");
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
        adapter.notifyDataSetChanged();
        updateLapCount();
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
        adapter.notifyDataSetChanged();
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
        btnStart.setAlpha(running ? 0.5f : 1f);
        btnStop.setAlpha(running ? 1f : 0.5f);
    }
}
