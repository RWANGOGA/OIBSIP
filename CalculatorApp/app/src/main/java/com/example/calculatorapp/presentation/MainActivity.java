package com.example.calculatorapp.presentation;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.calculatorapp.R;
import com.example.calculatorapp.domain.CalculatorEngine;

public class MainActivity extends AppCompatActivity {
    private TextView tvExpression;
    private TextView tvDisplay;
    private Button btnMode;
    private GridLayout gridStd;
    private GridLayout gridSci;
    private CalculatorEngine engine;
    private boolean scientific = false;
    private boolean justCalculated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvExpression = findViewById(R.id.tv_expression);
        tvDisplay = findViewById(R.id.tv_display);
        btnMode = findViewById(R.id.btn_mode);
        gridStd = findViewById(R.id.grid_std);
        gridSci = findViewById(R.id.grid_sci);
        engine = new CalculatorEngine();

        btnMode.setOnClickListener(v -> toggleMode());

        // Number buttons
        setDigit(R.id.btn_0, '0');
        setDigit(R.id.btn_1, '1');
        setDigit(R.id.btn_2, '2');
        setDigit(R.id.btn_3, '3');
        setDigit(R.id.btn_4, '4');
        setDigit(R.id.btn_5, '5');
        setDigit(R.id.btn_6, '6');
        setDigit(R.id.btn_7, '7');
        setDigit(R.id.btn_8, '8');
        setDigit(R.id.btn_9, '9');
        setDigit(R.id.btn_sci_0, '0');
        setDigit(R.id.btn_sci_1, '1');
        setDigit(R.id.btn_sci_2, '2');
        setDigit(R.id.btn_sci_3, '3');
        setDigit(R.id.btn_sci_4, '4');
        setDigit(R.id.btn_sci_5, '5');
        setDigit(R.id.btn_sci_6, '6');
        setDigit(R.id.btn_sci_7, '7');
        setDigit(R.id.btn_sci_8, '8');
        setDigit(R.id.btn_sci_9, '9');

        // Decimal
        setDecimal(R.id.btn_decimal);
        setDecimal(R.id.btn_sci_decimal);

        // Operators (binary + parentheses + power + factorial)
        setOp(R.id.btn_add, "+");
        setOp(R.id.btn_subtract, "−");
        setOp(R.id.btn_multiply, "×");
        setOp(R.id.btn_divide, "÷");
        setOp(R.id.btn_sci_add, "+");
        setOp(R.id.btn_sci_subtract, "−");
        setOp(R.id.btn_sci_multiply, "×");
        setOp(R.id.btn_sci_divide, "÷");
        setOp(R.id.btn_lparen, "(");
        setOp(R.id.btn_rparen, ")");
        setOp(R.id.btn_sci_lparen, "(");
        setOp(R.id.btn_sci_rparen, ")");
        setOp(R.id.btn_sci_pow, "^");
        setOp(R.id.btn_fact, "!");

        // Equals
        findViewById(R.id.btn_equals).setOnClickListener(v -> evaluate());
        findViewById(R.id.btn_sci_equals).setOnClickListener(v -> evaluate());

        // Clear
        findViewById(R.id.btn_clear).setOnClickListener(v -> clear());
        findViewById(R.id.btn_sci_clear).setOnClickListener(v -> clear());

        // Backspace
        findViewById(R.id.btn_backspace).setOnClickListener(v -> backspace());
        findViewById(R.id.btn_sci_backspace).setOnClickListener(v -> backspace());

        // Negate (+/-)
        findViewById(R.id.btn_neg).setOnClickListener(v -> negate());

        // Scientific functions
        setFunc(R.id.btn_sin, "sin");
        setFunc(R.id.btn_cos, "cos");
        setFunc(R.id.btn_tan, "tan");
        setFunc(R.id.btn_log, "log");
        setFunc(R.id.btn_ln, "ln");
        setFunc(R.id.btn_sqrt, "sqrt");
        setFunc(R.id.btn_sq, "sq");
        setFunc(R.id.btn_cb, "cb");
        setFunc(R.id.btn_inv, "inv");

        // Constants
        findViewById(R.id.btn_pi).setOnClickListener(v -> inputConstant("π"));
        findViewById(R.id.btn_e_const).setOnClickListener(v -> inputConstant("e"));

        refresh();
    }

    private void toggleMode() {
        scientific = !scientific;
        gridStd.setVisibility(scientific ? View.GONE : View.VISIBLE);
        gridSci.setVisibility(scientific ? View.VISIBLE : View.GONE);
        btnMode.setText(scientific ? R.string.mode_std : R.string.mode_sci);
    }

    private void setDigit(int resId, final char digit) {
        findViewById(resId).setOnClickListener(v -> {
            if (justCalculated) {
                engine.clear();
                justCalculated = false;
                tvExpression.setText("");
            }
            engine.inputDigit(digit);
            refresh();
        });
    }

    private void setDecimal(int resId) {
        findViewById(resId).setOnClickListener(v -> {
            if (justCalculated) {
                engine.clear();
                justCalculated = false;
                tvExpression.setText("");
            }
            engine.inputDecimal();
            refresh();
        });
    }

    private void setOp(int resId, final String op) {
        findViewById(resId).setOnClickListener(v -> {
            if (justCalculated) justCalculated = false;
            engine.inputOperator(op);
            refresh();
        });
    }

    private void setFunc(int resId, final String name) {
        findViewById(resId).setOnClickListener(v -> {
            if (justCalculated) {
                engine.clear();
                justCalculated = false;
                tvExpression.setText("");
            }
            engine.inputFunction(name);
            refresh();
        });
    }

    private void inputConstant(String c) {
        if (justCalculated) {
            engine.clear();
            justCalculated = false;
            tvExpression.setText("");
        }
        engine.inputConstant(c);
        refresh();
    }

    private void negate() {
        if (justCalculated) justCalculated = false;
        engine.inputNegate();
        refresh();
    }

    private void evaluate() {
        String result = engine.evaluate();
        justCalculated = true;
        if (result.equals("Error")) {
            Toast.makeText(this, getString(R.string.divide_by_zero), Toast.LENGTH_SHORT).show();
        }
        tvExpression.setText("");
        tvDisplay.setText(result);
    }

    private void clear() {
        engine.clear();
        justCalculated = false;
        refresh();
    }

    private void backspace() {
        if (justCalculated) {
            engine.clear();
            justCalculated = false;
            tvExpression.setText("");
        }
        engine.backspace();
        refresh();
    }

    private void refresh() {
        String expr = engine.getExpression();
        tvExpression.setText(expr);
        tvDisplay.setText(expr.isEmpty() ? "0" : expr);
    }
}
