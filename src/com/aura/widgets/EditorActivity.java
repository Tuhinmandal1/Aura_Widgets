package com.aura.widgets;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.view.View;
import android.widget.*;
import java.text.DateFormat;
import java.util.*;

/** Widget editor. Opened from the app icon it lists the widgets already on the home screen. */
public class EditorActivity extends Activity {
    private int id;
    private AuraWidget.Design design;
    private LinearLayout page;
    private FrameLayout preview;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setResult(RESULT_CANCELED); // backing out while placing a widget removes it
        id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
    }

    @Override protected void onResume() {
        super.onResume();
        if (page != null && id != 0) return;
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(32));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF101419);
        scroll.addView(page);
        setContentView(scroll);
        if (id == 0) home(); else if (ours(id)) editor(); else finish();
    }

    private boolean ours(int widget) {
        for (int w : AuraWidget.ids(this)) if (w == widget) return true;
        return false;
    }

    private void home() {
        text(24, "Aura Widgets");
        text(15, "To add a widget: long-press an empty spot on your home screen, choose Widgets, "
                + "then drag Aura Widgets into place. The editor opens by itself.");
        int[] ids = AuraWidget.ids(this);
        text(13, ids.length == 0 ? "No widgets yet." : "Your widgets (tap to edit)");
        for (final int w : ids) {
            AuraWidget.Design d = AuraWidget.Design.load(this, w);
            button(AuraWidget.TYPES[d.type] + " · " + AuraWidget.THEMES[d.theme], new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(EditorActivity.this, EditorActivity.class)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w));
                }
            });
        }
    }

    private void editor() {
        design = AuraWidget.Design.load(this, id);
        preview = new FrameLayout(this);
        page.addView(preview, -1, dp(130));

        choice("Widget type", AuraWidget.TYPES, design.type, 0);
        choice("Theme", AuraWidget.THEMES, design.theme, 1);
        choice("Font", AuraWidget.FONTS, design.font, 2);
        slider("Text size", 16, 64, design.size, 0);
        slider("Background opacity (%)", 0, 100, design.opacity, 1);
        slider("Corner radius", 0, 40, design.corner, 2);
        slider("Daily counter goal", 1, 30, design.goal, 3);

        text(13, "Text (countdown name, note or counter label)");
        EditText input = new EditText(this);
        input.setText(design.text);
        input.setTextColor(0xFFF4F5F2);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
        input.setContentDescription("Widget text");
        input.addTextChangedListener(new TextWatcher() {
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { design.text = s.toString(); show(); }
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { }
        });
        page.addView(input);

        final Button date = button("", null);
        showDate(date);
        date.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Calendar now = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                now.setTimeInMillis(design.target * 86400000L);
                new DatePickerDialog(EditorActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override public void onDateSet(DatePicker p, int y, int m, int d) {
                        design.target = Days.of(y, m, d);
                        showDate(date);
                        show();
                    }
                }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        button("Save widget", new View.OnClickListener() {
            @Override public void onClick(View v) {
                design.save(EditorActivity.this, id);
                AuraWidget.update(EditorActivity.this, id);
                setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
                finish();
            }
        });
        show();
    }

    private void show() {
        preview.removeAllViews();
        preview.addView(AuraWidget.views(this, id, design, 320, 130).apply(getApplicationContext(), preview));
    }

    private void showDate(Button b) {
        DateFormat f = DateFormat.getDateInstance();
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        b.setText("Countdown date: " + f.format(new Date(design.target * 86400000L)));
    }

    private void choice(String title, String[] options, int selected, final int field) {
        text(13, title);
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, options);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a);
        s.setSelection(selected);
        s.setMinimumHeight(dp(48));
        s.setContentDescription(title);
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int n, long row) {
                if (field == 0) design.type = n; else if (field == 1) design.theme = n; else design.font = n;
                show();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        page.addView(s);
    }

    private void slider(final String title, final int min, int max, int value, final int field) {
        final TextView label = text(13, title + ": " + value);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        bar.setContentDescription(title);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int p, boolean fromUser) {
                int n = p + min;
                if (field == 0) design.size = n; else if (field == 1) design.opacity = n;
                else if (field == 2) design.corner = n; else design.goal = n;
                label.setText(title + ": " + n);
                show();
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        page.addView(bar, -1, dp(40));
    }

    private TextView text(int sp, String s) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(0xFFF4F5F2);
        t.setPadding(0, dp(12), 0, 0);
        t.setText(s);
        page.addView(t);
        return t;
    }

    private Button button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(l);
        page.addView(b);
        return b;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
