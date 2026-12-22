package com.example.stopwatchapp.domain;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class StopwatchEngineTest {

    @Test
    public void initialState_isNotRunning_andZeroTime() {
        StopwatchEngine e = new StopwatchEngine();
        assertFalse(e.isRunning());
        assertEquals(0, e.getElapsedTime());
    }

    @Test
    public void start_setsRunning_true() {
        StopwatchEngine e = new StopwatchEngine();
        e.start();
        assertTrue(e.isRunning());
        e.stop();
    }

    @Test
    public void stop_setsRunning_false_andAccumulatesTime() throws InterruptedException {
        StopwatchEngine e = new StopwatchEngine();
        e.start();
        Thread.sleep(200); // let ~200ms pass
        e.stop();
        long t = e.getElapsedTime();
        assertTrue(t >= 150 && t < 1000); // sanity: small positive time
    }

    @Test
    public void reset_setsTimeToZero_andNotRunning() throws InterruptedException {
        StopwatchEngine e = new StopwatchEngine();
        e.start();
        Thread.sleep(200);
        e.reset();
        assertFalse(e.isRunning());
        assertEquals(0, e.getElapsedTime());
    }

    @Test
    public void startTwice_doesNotDoubleCount() throws InterruptedException {
        StopwatchEngine e = new StopwatchEngine();
        e.start();
        e.start(); // should be ignored
        Thread.sleep(200);
        e.stop();
        long t = e.getElapsedTime();
        assertTrue(t > 0 && t < 1000);
    }

    @Test
    public void recordLap_addsTimeString() {
        StopwatchEngine e = new StopwatchEngine();
        e.recordLap();
        assertEquals(1, e.getLaps().size());
        assertFalse(e.getLaps().get(0).isEmpty());
    }

    @Test
    public void clearLaps_removesAll() {
        StopwatchEngine e = new StopwatchEngine();
        e.recordLap();
        e.recordLap();
        assertEquals(2, e.getLaps().size());
        e.clearLaps();
        assertEquals(0, e.getLaps().size());
    }

    @Test
    public void formatTime_knownValues() {
        // 3661234 ms = 1h 1m 1s .23 -> "01:01:01.23"
        String s = StopwatchEngine.formatTime(3661234);
        assertEquals("01:01:01.23", s);
    }

    @Test
    public void formatTime_zero() {
        assertEquals("00:00:00.00", StopwatchEngine.formatTime(0));
    }

    private static long parseTime(String s) {
        String[] p = s.split(":");
        int h = Integer.parseInt(p[0]);
        int m = Integer.parseInt(p[1]);
        String[] sec = p[2].split("\\.");
        int secInt = Integer.parseInt(sec[0]);
        int cs = Integer.parseInt(sec[1]);
        return ((h * 3600) + (m * 60) + secInt) * 1000L + cs * 10L;
    }

    @Test
    public void lapsRecordSplitAndTotal() throws InterruptedException {
        StopwatchEngine e = new StopwatchEngine();
        e.start();
        Thread.sleep(200);
        e.recordLap();
        Thread.sleep(300);
        e.recordLap();
        e.stop();

        List<String> totals = e.getLaps();
        List<String> splits = e.getLapSplits();
        assertEquals(2, totals.size());
        assertEquals(2, splits.size());
        assertEquals(totals.get(0), splits.get(0));
        long firstTotal = parseTime(totals.get(0));
        long secondTotal = parseTime(totals.get(1));
        // Totals and splits are formatted independently, so allow the 10 ms
        // centisecond rounding difference between the two strings.
        long recordedSplit = parseTime(splits.get(1));
        assertTrue("split " + recordedSplit + " vs " + (secondTotal - firstTotal),
                Math.abs(recordedSplit - (secondTotal - firstTotal)) <= 20);

        long fastest = Math.min(parseTime(splits.get(0)), parseTime(splits.get(1)));
        assertEquals(StopwatchEngine.formatTime(fastest), e.getBestLapSplit());
    }

    @Test
    public void reset_clearsLaps() throws InterruptedException {
        StopwatchEngine e = new StopwatchEngine();
        e.start();
        Thread.sleep(100);
        e.recordLap();
        e.reset();
        assertTrue(e.getLaps().isEmpty());
        assertEquals(0, e.getElapsedTime());
    }
}
