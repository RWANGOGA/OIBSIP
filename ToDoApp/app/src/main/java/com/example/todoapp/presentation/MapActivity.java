package com.example.todoapp.presentation;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.google.android.material.appbar.MaterialToolbar;

import com.example.todoapp.R;

public class MapActivity extends AppCompatActivity {
    private static final int REQ_LOC = 100;
    private WebView webView;
    private TextView tvCoords, tvStatus;
    private Button btnLocate;
    private LocationManager lm;
    private LocationListener currentListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.map);
        toolbar.setNavigationOnClickListener(v -> finish());

        webView = findViewById(R.id.map_webview);
        tvCoords = findViewById(R.id.tv_map_coords);
        tvStatus = findViewById(R.id.tv_map_status);
        btnLocate = findViewById(R.id.btn_map_locate);

        webView.setWebViewClient(new WebViewClient());
        webView.getSettings().setJavaScriptEnabled(true);

        btnLocate.setOnClickListener(v -> locate());
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            locate();
        } else {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOC) {
            boolean granted = grantResults.length > 0
                    && (grantResults[0] == PackageManager.PERMISSION_GRANTED
                    || (grantResults.length > 1 && grantResults[1] == PackageManager.PERMISSION_GRANTED));
            if (granted) locate();
            else { tvStatus.setText(R.string.location_denied); loadDefaultMap(); }
        }
    }

    private void locate() {
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm == null) { tvStatus.setText(R.string.location_not_available); loadDefaultMap(); return; }
        Location loc = lastKnown(LocationManager.NETWORK_PROVIDER);
        if (loc == null) loc = lastKnown(LocationManager.GPS_PROVIDER);
        if (loc != null) { showMap(loc.getLatitude(), loc.getLongitude(), loc.getAccuracy()); return; }
        tvStatus.setText(R.string.locating);
        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] done = {false};
        currentListener = new LocationListener() {
            @Override public void onLocationChanged(Location location) {
                if (done[0]) return;
                done[0] = true;
                handler.removeCallbacksAndMessages(null);
                showMap(location.getLatitude(), location.getLongitude(), location.getAccuracy());
            }
            @Override public void onProviderDisabled(String provider) { }
            @Override public void onProviderEnabled(String provider) { }
        };
        try {
            boolean any = false;
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, currentListener); any = true; }
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, currentListener); any = true; }
            if (!any) { tvStatus.setText(R.string.location_no_provider); loadDefaultMap(); return; }
        } catch (Exception e) {
            tvStatus.setText(getString(R.string.location_error) + ": " + e.getMessage());
            loadDefaultMap();
            return;
        }
        handler.postDelayed(() -> { if (!done[0]) { done[0] = true; tvStatus.setText(R.string.location_unavailable); loadDefaultMap(); } }, 12000);
    }

    private Location lastKnown(String provider) {
        try { return lm.getLastKnownLocation(provider); } catch (Exception e) { return null; }
    }

    private void showMap(double lat, double lng, float accuracy) {
        tvCoords.setVisibility(View.VISIBLE);
        tvCoords.setText("Lat " + lat + ", Lon " + lng + "  (±" + Math.round(accuracy) + " m)");
        tvStatus.setText(R.string.location_captured);
        loadMap(lat, lng);
    }

    private void loadDefaultMap() {
        tvCoords.setVisibility(View.GONE);
        loadMap(null, null);
    }

    private void loadMap(Double lat, Double lng) {
        String html = "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>#map{height:100%;width:100%;}</style></head><body>"
                + "<div id='map'></div><script>"
                + "var map = L.map('map').setView([" + (lat != null ? lat : 20) + "," + (lng != null ? lng : 0) + "], " + (lat != null ? 14 : 2) + ");"
                + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; OpenStreetMap'}).addTo(map);"
                + (lat != null ? "L.marker([" + lat + "," + lng + "]).addTo(map).bindPopup('Your location').openPopup();" : "")
                + "</script></body></html>";
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    @Override
    protected void onDestroy() {
        if (currentListener != null && lm != null) {
            try { lm.removeUpdates(currentListener); } catch (Exception e) { }
        }
        super.onDestroy();
    }
}
