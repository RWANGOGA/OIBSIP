package com.example.unitconverterapp.presentation;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.unitconverterapp.R;
import com.example.unitconverterapp.domain.ConverterEngine;
import com.example.unitconverterapp.domain.Unit;

import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private Spinner catSpinner, fromSpinner, toSpinner;
    private EditText input;
    private TextView result;
    private Unit.Category currentCategory = Unit.Category.LENGTH;
    private Unit fromUnit, toUnit;

    private static final String[] CATEGORY_NAMES = {
            "Length", "Mass / Weight", "Volume", "Area", "Temperature", "Time", "Speed", "Data", "Money"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        catSpinner = findViewById(R.id.catSpinner);
        fromSpinner = findViewById(R.id.fromSpinner);
        toSpinner = findViewById(R.id.toSpinner);
        input = findViewById(R.id.input);
        result = findViewById(R.id.result);
        View swapButton = findViewById(R.id.swapButton);

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, CATEGORY_NAMES);
        catSpinner.setAdapter(catAdapter);
        catSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                currentCategory = Unit.Category.values()[position];
                updateUnits();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        fromSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                fromUnit = unitsList().get(position);
                convert();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        toSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                toUnit = unitsList().get(position);
                convert();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        swapButton.setOnClickListener(v -> {
            Unit tmp = fromUnit;
            fromUnit = toUnit;
            toUnit = tmp;
            fromSpinner.setSelection(unitsList().indexOf(fromUnit));
            toSpinner.setSelection(unitsList().indexOf(toUnit));
            convert();
        });

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) { convert(); }
            @Override
            public void afterTextChanged(Editable s) { }
        });

        updateUnits();
    }

    private List<Unit> unitsList() {
        return ConverterEngine.units(currentCategory);
    }

    private void updateUnits() {
        if (currentCategory == null) currentCategory = Unit.Category.LENGTH;
        List<Unit> units = unitsList();
        if (units.isEmpty()) return;
        String[] names = new String[units.size()];
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            names[i] = u.name + " (" + u.symbol + ")";
        }
        fromSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        toSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        fromUnit = units.get(0);
        toUnit = units.size() > 1 ? units.get(1) : units.get(0);
        fromSpinner.setSelection(0);
        toSpinner.setSelection(units.size() > 1 ? 1 : 0);
        convert();
    }

    private void convert() {
        if (fromUnit == null || toUnit == null) return;
        String text = input.getText().toString().trim();
        double value;
        try {
            value = Double.parseDouble(text.isEmpty() ? "0" : text);
        } catch (NumberFormatException e) {
            result.setText("—");
            return;
        }
        double out = ConverterEngine.convert(value, fromUnit, toUnit);
        result.setText(ConverterEngine.format(out) + " " + toUnit.symbol);
    }
}
