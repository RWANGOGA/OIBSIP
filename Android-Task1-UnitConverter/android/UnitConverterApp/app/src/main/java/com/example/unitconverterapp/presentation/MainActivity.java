package com.example.unitconverterapp.presentation;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.unitconverterapp.R;
import com.example.unitconverterapp.domain.ConverterEngine;
import com.example.unitconverterapp.domain.Unit;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final Unit.Category[] CATEGORIES = {
            Unit.Category.LENGTH, Unit.Category.MASS, Unit.Category.VOLUME, Unit.Category.AREA,
            Unit.Category.TEMPERATURE, Unit.Category.TIME, Unit.Category.SPEED,
            Unit.Category.DATA, Unit.Category.MONEY
    };
    private static final int[] NAV_IDS = {
            R.id.nav_length, R.id.nav_mass, R.id.nav_volume, R.id.nav_area, R.id.nav_temperature,
            R.id.nav_time, R.id.nav_speed, R.id.nav_data, R.id.nav_money
    };
    private static final String[] HEADINGS = {
            "Length", "Mass / Weight", "Volume", "Area", "Temperature", "Time", "Speed", "Data", "Money"
    };
    private static final String[] SUBTITLES = {
            "Convert length units.", "Convert mass units.", "Convert volume units.",
            "Convert area units.", "Convert temperature units.", "Convert time units.",
            "Convert speed units.", "Convert data units.",
            "Convert currencies (fixed reference rates)."
    };

    private Spinner fromSpinner, toSpinner, precisionSpinner, viewModeSpinner;
    private EditText input;
    private TextView result, tvRef, tvUnitInfo, tvCategoryTitle, tvCategorySub;
    private View swapButton, btnSwapResult, btnCopy, cardConverter, cardTable;
    private LinearLayout tableRows;

    private final TextView[] navItems = new TextView[NAV_IDS.length];
    private Unit.Category currentCategory = Unit.Category.LENGTH;
    private Unit fromUnit, toUnit;
    private int precision = 6;
    private boolean referenceMode = false;
    private boolean suppressCallbacks = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fromSpinner = findViewById(R.id.fromSpinner);
        toSpinner = findViewById(R.id.toSpinner);
        precisionSpinner = findViewById(R.id.precisionSpinner);
        viewModeSpinner = findViewById(R.id.viewModeSpinner);
        input = findViewById(R.id.input);
        result = findViewById(R.id.result);
        tvRef = findViewById(R.id.tvRef);
        tvUnitInfo = findViewById(R.id.unitInfo);
        tvCategoryTitle = findViewById(R.id.tvCategoryTitle);
        tvCategorySub = findViewById(R.id.tvCategorySub);
        swapButton = findViewById(R.id.swapButton);
        btnSwapResult = findViewById(R.id.btnSwapResult);
        btnCopy = findViewById(R.id.btnCopy);
        cardConverter = findViewById(R.id.cardConverter);
        cardTable = findViewById(R.id.cardTable);
        tableRows = findViewById(R.id.tableRows);

        for (int i = 0; i < NAV_IDS.length; i++) {
            navItems[i] = findViewById(NAV_IDS[i]);
            final int index = i;
            navItems[i].setOnClickListener(v -> selectCategory(CATEGORIES[index]));
        }

        setupTopSpinners();

        fromSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressCallbacks) return;
                List<Unit> units = unitsList();
                if (position >= 0 && position < units.size()) {
                    fromUnit = units.get(position);
                    updateResult();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        toSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressCallbacks) return;
                List<Unit> units = unitsList();
                if (position >= 0 && position < units.size()) {
                    toUnit = units.get(position);
                    updateResult();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        View.OnClickListener swapListener = v -> swapUnits();
        swapButton.setOnClickListener(swapListener);
        btnSwapResult.setOnClickListener(swapListener);
        btnCopy.setOnClickListener(v -> copyResult());

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!suppressCallbacks) updateResult();
            }
            @Override
            public void afterTextChanged(Editable s) { }
        });

        selectCategory(Unit.Category.LENGTH);
    }

    private void setupTopSpinners() {
        String[] precisionItems = {"Precision: 6", "Precision: 10", "Integers"};
        ArrayAdapter<String> precisionAdapter =
                new ArrayAdapter<>(this, R.layout.spinner_item, precisionItems);
        precisionAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        precisionSpinner.setAdapter(precisionAdapter);
        precisionSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                precision = position == 0 ? 6 : (position == 1 ? 10 : 0);
                if (!suppressCallbacks && !referenceMode) updateResult();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        String[] viewItems = {"Converter", "Units table"};
        ArrayAdapter<String> viewAdapter =
                new ArrayAdapter<>(this, R.layout.spinner_item, viewItems);
        viewAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        viewModeSpinner.setAdapter(viewAdapter);
        viewModeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressCallbacks) return;
                referenceMode = position == 1;
                applyViewMode();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private List<Unit> unitsList() {
        return ConverterEngine.units(currentCategory);
    }

    private int categoryIndex() {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i] == currentCategory) return i;
        }
        return 0;
    }

    private void selectCategory(Unit.Category category) {
        currentCategory = category;
        updateNavStyles();

        List<Unit> units = unitsList();
        String[] names = new String[units.size()];
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            names[i] = u.name + " (" + u.symbol + ")";
        }

        suppressCallbacks = true;
        ArrayAdapter<String> fromAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, names);
        fromAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        ArrayAdapter<String> toAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, names);
        toAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        fromSpinner.setAdapter(fromAdapter);
        toSpinner.setAdapter(toAdapter);

        int fromIndex = 0;
        int toIndex = units.size() > 1 ? 1 : 0;
        fromUnit = units.isEmpty() ? null : units.get(fromIndex);
        toUnit = units.isEmpty() ? null : units.get(toIndex);
        fromSpinner.setSelection(fromIndex);
        toSpinner.setSelection(toIndex);
        input.setText("1");
        suppressCallbacks = false;

        int idx = categoryIndex();
        tvCategoryTitle.setText(HEADINGS[idx]);
        tvCategorySub.setText(SUBTITLES[idx]);
        applyViewMode();
    }

    private void applyViewMode() {
        int idx = categoryIndex();
        if (referenceMode) {
            tvCategoryTitle.setText("Units table — " + HEADINGS[idx]);
            tvCategorySub.setText("All units in the current category, in base units.");
            cardConverter.setVisibility(View.GONE);
            cardTable.setVisibility(View.VISIBLE);
            renderTable();
        } else {
            tvCategoryTitle.setText(HEADINGS[idx]);
            tvCategorySub.setText(SUBTITLES[idx]);
            cardConverter.setVisibility(View.VISIBLE);
            cardTable.setVisibility(View.GONE);
            updateResult();
        }
    }

    private void updateNavStyles() {
        for (int i = 0; i < navItems.length; i++) {
            boolean active = CATEGORIES[i] == currentCategory;
            TextView item = navItems[i];
            item.setBackgroundResource(active ? R.drawable.bg_sidebar_active : R.drawable.bg_sidebar_item);
            int color = ContextCompat.getColor(this, active ? R.color.colorOnPrimary : R.color.colorSidebarText);
            item.setTextColor(color);
            item.setCompoundDrawableTintList(ColorStateList.valueOf(color));
        }
    }

    private void swapUnits() {
        if (fromUnit == null || toUnit == null) return;
        Unit tmp = fromUnit;
        fromUnit = toUnit;
        toUnit = tmp;
        suppressCallbacks = true;
        fromSpinner.setSelection(unitsList().indexOf(fromUnit));
        toSpinner.setSelection(unitsList().indexOf(toUnit));
        suppressCallbacks = false;
        updateResult();
    }

    private Unit baseUnit() {
        List<Unit> units = unitsList();
        for (Unit u : units) {
            if (u.factor == 1.0) return u;
        }
        return units.isEmpty() ? null : units.get(0);
    }

    private void updateResult() {
        if (fromUnit == null || toUnit == null) return;
        String text = input.getText().toString().trim();
        double value;
        try {
            value = Double.parseDouble(text.isEmpty() ? "0" : text);
        } catch (NumberFormatException e) {
            value = Double.NaN;
        }
        double out = ConverterEngine.convert(value, fromUnit, toUnit);
        String formatted = formatNumber(out);
        String unit = toUnit.symbol;

        SpannableString spannable = new SpannableString(formatted + " " + unit);
        int unitStart = formatted.length() + 1;
        if (unitStart < spannable.length()) {
            spannable.setSpan(new RelativeSizeSpan(0.45f), unitStart, spannable.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannable.setSpan(
                    new ForegroundColorSpan(ContextCompat.getColor(this, R.color.colorTextSecondary)),
                    unitStart, spannable.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        result.setText(spannable);

        double one = ConverterEngine.convert(1, fromUnit, toUnit);
        tvRef.setText("1 " + fromUnit.symbol + " = " + formatNumber(one) + " " + toUnit.symbol);

        Unit base = baseUnit();
        if (base != null) {
            tvUnitInfo.setText(base.name + " · " + unitsList().size() + " units");
        }
    }

    private void copyResult() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && result.getText() != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("result", result.getText().toString()));
        }
        btnCopy.setEnabled(false);
        ((TextView) btnCopy).setText("Copied!");
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing()) {
                ((TextView) btnCopy).setText("Copy result");
                btnCopy.setEnabled(true);
            }
        }, 1200);
    }

    private void renderTable() {
        tableRows.removeAllViews();
        List<Unit> units = unitsList();
        Unit base = baseUnit();
        int nameColor = ContextCompat.getColor(this, R.color.colorTextPrimary);
        int mutedColor = ContextCompat.getColor(this, R.color.colorTextSecondary);
        float density = getResources().getDisplayMetrics().density;

        for (Unit u : units) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, Math.round(6 * density), 0, Math.round(6 * density));

            TextView name = new TextView(this);
            name.setText(u.name);
            name.setTextSize(8.5f);
            name.setTextColor(nameColor);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 4f));

            TextView symbol = new TextView(this);
            symbol.setText(u.symbol);
            symbol.setTextSize(8.5f);
            symbol.setTextColor(mutedColor);
            row.addView(symbol, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 2f));

            TextView baseValue = new TextView(this);
            baseValue.setText(u.temperature || base == null
                    ? "—"
                    : rawNumber(u.factor) + " " + base.symbol);
            baseValue.setTextSize(8.5f);
            baseValue.setTextColor(mutedColor);
            baseValue.setGravity(Gravity.END);
            row.addView(baseValue, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 3f));

            tableRows.addView(row);

            View divider = new View(this);
            divider.setBackgroundColor(ContextCompat.getColor(this, R.color.colorDividerSoft));
            tableRows.addView(divider, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(density))));
        }
    }

    private String formatNumber(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "—";
        if (precision == 0) {
            if (value == Math.floor(value)) return String.valueOf((long) value);
            return String.valueOf(Math.round(value));
        }
        if (value == Math.floor(value) && Math.abs(value) < 1e15) {
            return String.valueOf((long) value);
        }
        BigDecimal bd = BigDecimal.valueOf(value)
                .setScale(precision, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        if (bd.scale() < 0) bd = bd.setScale(0);
        return bd.toPlainString();
    }

    private static String rawNumber(double value) {
        if (value == Math.floor(value) && Math.abs(value) < 1e15) {
            return String.valueOf((long) value);
        }
        BigDecimal bd = BigDecimal.valueOf(value).stripTrailingZeros();
        if (bd.scale() < 0) bd = bd.setScale(0);
        return bd.toPlainString();
    }
}
