package com.fir.simulacro;

import android.content.Intent;
import android.graphics.drawable.AnimationDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CustomPracticeActivity extends AppCompatActivity {
    public static final String EXTRA_TEMA = "tema";
    public static final String EXTRA_SUBTEMA = "subtema";
    public static final String EXTRA_STATE_POSITION = "statePosition";
    public static final String EXTRA_TEXTO = "texto";

    private static final int MIN_SEARCH_CHARS = 3;
    private static final long SEARCH_DEBOUNCE_MS = 400;

    public static final String[] STATE_LABELS = {"Todas", "Nuevas", "Falladas", "Dudadas"};

    private FirQuestionsDbHelper dbHelper;
    private AutoCompleteTextView temaDropdown;
    private AutoCompleteTextView subtemaDropdown;
    private String selectedTema;
    private String selectedSubtema;
    private int selectedState = 0;
    private TextView countText;
    private Button startButton;
    private EditText searchInput;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshRunnable = this::refreshCount;

    public static List<String> statesFor(int statePosition) {
        switch (statePosition) {
            case 1:
                return Arrays.asList("Pendiente");
            case 2:
                return Arrays.asList("Fallada", "Duda_Fallada");
            case 3:
                return Arrays.asList("Duda_Primera", "Duda_Segunda");
            default:
                return null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_custom_practice);
        InsetsHelper.apply(this);
        startBackgroundAnimation();

        dbHelper = new FirQuestionsDbHelper(this);
        temaDropdown = findViewById(R.id.customTemaDropdown);
        subtemaDropdown = findViewById(R.id.customSubtemaDropdown);
        countText = findViewById(R.id.customCountText);
        startButton = findViewById(R.id.customStartButton);
        searchInput = findViewById(R.id.customSearchInput);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());

        List<String> temas = new ArrayList<>();
        try {
            temas = dbHelper.getAvailableTemas();
        } catch (Exception e) {
            Toast.makeText(this, "Error cargando temas: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        bindDropdown(temaDropdown, "Todos los temas", temas);
        bindDropdown(subtemaDropdown, "Todos los subtemas", new ArrayList<>());

        temaDropdown.setOnItemClickListener((parent, v, position, id) -> {
            selectedTema = position == 0 ? null : (String) parent.getItemAtPosition(position);
            selectedSubtema = null;
            List<String> subtemas = new ArrayList<>();
            try {
                subtemas = dbHelper.getAvailableSubtemas(selectedTema);
            } catch (Exception ignored) {
            }
            bindDropdown(subtemaDropdown, "Todos los subtemas", subtemas);
            refreshCount();
        });
        subtemaDropdown.setOnItemClickListener((parent, v, position, id) -> {
            selectedSubtema = position == 0 ? null : (String) parent.getItemAtPosition(position);
            refreshCount();
        });

        MaterialButtonToggleGroup stateGroup = findViewById(R.id.customStateGroup);
        stateGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            selectedState = stateIndexFor(checkedId);
            refreshCount();
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                startButton.setEnabled(false);
                searchHandler.removeCallbacks(refreshRunnable);
                searchHandler.postDelayed(refreshRunnable, SEARCH_DEBOUNCE_MS);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        startButton.setOnClickListener(v -> {
            if (searchTooShort()) {
                return;
            }
            Intent result = new Intent();
            result.putExtra(EXTRA_TEMA, selectedTema);
            result.putExtra(EXTRA_SUBTEMA, selectedSubtema);
            result.putExtra(EXTRA_STATE_POSITION, selectedState);
            result.putExtra(EXTRA_TEXTO, searchText());
            setResult(RESULT_OK, result);
            finish();
        });
        refreshCount();
    }

    @Override
    protected void onDestroy() {
        searchHandler.removeCallbacks(refreshRunnable);
        super.onDestroy();
    }

    private static int stateIndexFor(int buttonId) {
        if (buttonId == R.id.stateNew) {
            return 1;
        }
        if (buttonId == R.id.stateFailed) {
            return 2;
        }
        if (buttonId == R.id.stateDoubt) {
            return 3;
        }
        return 0;
    }

    private void bindDropdown(AutoCompleteTextView view, String allLabel, List<String> values) {
        List<String> items = new ArrayList<>();
        items.add(allLabel);
        items.addAll(values);
        view.setAdapter(new ArrayAdapter<>(this, R.layout.item_dropdown, items));
        view.setText(allLabel, false);
    }

    private String searchText() {
        String raw = searchInput.getText().toString();
        return raw.trim().isEmpty() ? null : raw;
    }

    private boolean searchTooShort() {
        String text = searchText();
        return text != null && text.length() < MIN_SEARCH_CHARS;
    }

    private void refreshCount() {
        if (searchTooShort()) {
            countText.setText("Escribe al menos " + MIN_SEARCH_CHARS + " caracteres para buscar");
            startButton.setEnabled(false);
            return;
        }
        int available = 0;
        try {
            available = dbHelper.countQuestionsByTopic(
                    selectedTema,
                    selectedSubtema,
                    statesFor(selectedState),
                    searchText());
        } catch (Exception e) {
            Toast.makeText(this, "Error contando preguntas: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        if (available > 0) {
            countText.setText(available == 1 ? "1 pregunta disponible" : available + " preguntas disponibles");
        } else {
            countText.setText("No hay preguntas con esas condiciones");
        }
        startButton.setEnabled(available > 0);
    }

    private void startBackgroundAnimation() {
        ViewGroup root = findViewById(android.R.id.content);
        if (root == null || root.getChildCount() == 0) {
            return;
        }
        View content = root.getChildAt(0);
        if (content != null && content.getBackground() instanceof AnimationDrawable) {
            AnimationDrawable animated = (AnimationDrawable) content.getBackground();
            animated.setEnterFadeDuration(2000);
            animated.setExitFadeDuration(2000);
            animated.start();
        }
    }
}
