package com.fir.simulacro;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.slider.Slider;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class SettingsActivity extends AppCompatActivity {
    private int[] questionCountOptions;

    private AutoCompleteTextView questionCountDropdown;
    private Slider thresholdSlider;
    private TextView thresholdValueText;
    private TextView permissionStatusText;
    private Button reminderTimeButton;
    private Button openPermissionSettingsButton;
    private Button testNotificationButton;
    private Button onboardingButton;
    private Button aboutButton;
    private Button selectTheoryCommunitiesButton;
    private Button selectLegislationCommunitiesButton;
    private Button cancelButton;
    private Button examDateButton;
    private Button clearExamDateButton;
    private MaterialButtonToggleGroup questionSourceGroup;
    private View communitiesSection;
    private AppDatabaseHelper appDatabaseHelper;

    private int reminderHour;
    private int reminderMinute;
    private String examDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        InsetsHelper.apply(this);

        startBackgroundAnimation();

        appDatabaseHelper = new AppDatabaseHelper(this);
        bindViews();
        setupControls();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        CloudSyncManager.syncSilently(this);
        refreshPermissionStatus();
    }

    private void bindViews() {
        questionCountDropdown = findViewById(R.id.questionCountDropdown);
        thresholdSlider = findViewById(R.id.thresholdSlider);
        thresholdValueText = findViewById(R.id.thresholdValueText);
        permissionStatusText = findViewById(R.id.permissionStatusText);
        reminderTimeButton = findViewById(R.id.reminderTimeButton);
        openPermissionSettingsButton = findViewById(R.id.openPermissionSettingsButton);
        testNotificationButton = findViewById(R.id.testNotificationButton);
        onboardingButton = findViewById(R.id.onboardingButton);
        aboutButton = findViewById(R.id.aboutButton);
        selectTheoryCommunitiesButton = findViewById(R.id.selectTheoryCommunitiesButton);
        selectLegislationCommunitiesButton = findViewById(R.id.selectLegislationCommunitiesButton);
        cancelButton = findViewById(R.id.cancelSettingsButton);
        examDateButton = findViewById(R.id.examDateButton);
        clearExamDateButton = findViewById(R.id.clearExamDateButton);
        questionSourceGroup = findViewById(R.id.questionSourceGroup);
        communitiesSection = findViewById(R.id.communitiesSection);
    }

    private void setupControls() {
        reminderHour = UserSettings.getReminderHour(this);
        reminderMinute = UserSettings.getReminderMinute(this);
        refreshReminderButton();

        questionCountOptions = UserSettings.getQuizQuestionCountOptions();
        String[] optionLabels = new String[questionCountOptions.length];
        for (int i = 0; i < questionCountOptions.length; i++) {
            optionLabels[i] = String.valueOf(questionCountOptions[i]);
        }
        questionCountDropdown.setAdapter(new ArrayAdapter<>(this, R.layout.item_dropdown, optionLabels));

        int currentCount = UserSettings.getQuizQuestionCount(this);
        int selectedIndex = questionCountOptions.length > 1 ? 1 : 0;
        for (int i = 0; i < questionCountOptions.length; i++) {
            if (questionCountOptions[i] == currentCount) {
                selectedIndex = i;
                break;
            }
        }
        if (questionCountOptions.length > 0) {
            questionCountDropdown.setText(optionLabels[selectedIndex], false);
        }

        int thresholdPercent = Math.max(0, Math.min(100, UserSettings.getAccuracyThresholdPercent(this)));
        thresholdSlider.setValue(thresholdPercent);
        thresholdValueText.setText(thresholdPercent + "%");

        refreshCommunityButtons();

        boolean eirSource = UserSettings.isEirSource(this);
        questionSourceGroup.check(eirSource ? R.id.sourceEirRadio : R.id.sourceComunidadRadio);
        communitiesSection.setVisibility(eirSource ? View.GONE : View.VISIBLE);

        examDate = UserSettings.getExamDate(this);
        refreshExamDate();
    }

    private void setupListeners() {
        openPermissionSettingsButton.setOnClickListener(v -> openRelevantPermissionSettings());
        testNotificationButton.setOnClickListener(v -> testNotificationNow());
        onboardingButton.setOnClickListener(v -> showOnboardingAgain());
        aboutButton.setOnClickListener(v -> openAbout());
        selectTheoryCommunitiesButton.setOnClickListener(v -> showCommunityPicker(false));
        selectLegislationCommunitiesButton.setOnClickListener(v -> showCommunityPicker(true));
        reminderTimeButton.setOnClickListener(v -> showReminderTimePicker());
        examDateButton.setOnClickListener(v -> showExamDatePicker());
        clearExamDateButton.setOnClickListener(v -> {
            examDate = null;
            UserSettings.saveExamDate(this, null);
            refreshExamDate();
        });

        questionCountDropdown.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < questionCountOptions.length) {
                UserSettings.saveQuizQuestionCount(this, questionCountOptions[position]);
            }
        });

        thresholdSlider.addOnChangeListener((slider, value, fromUser) ->
                thresholdValueText.setText((int) value + "%"));
        thresholdSlider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider slider) {
            }

            @Override
            public void onStopTrackingTouch(Slider slider) {
                UserSettings.saveAccuracyThresholdPercent(SettingsActivity.this, (int) slider.getValue());
            }
        });

        questionSourceGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            boolean eir = checkedId == R.id.sourceEirRadio;
            UserSettings.saveEirSource(this, eir);
            communitiesSection.setVisibility(eir ? View.GONE : View.VISIBLE);
        });

        cancelButton.setOnClickListener(v -> finish());
    }

    private void refreshReminderButton() {
        reminderTimeButton.setText(String.format(Locale.getDefault(), "%02d:%02d", reminderHour, reminderMinute));
    }

    private void showReminderTimePicker() {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(reminderHour)
                .setMinute(reminderMinute)
                .setTitleText("Hora de la notificación diaria")
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            reminderHour = picker.getHour();
            reminderMinute = picker.getMinute();
            UserSettings.saveReminderTime(this, reminderHour, reminderMinute);
            NotificationScheduler.scheduleDailyReminder(this);
            refreshReminderButton();
        });
        picker.show(getSupportFragmentManager(), "reminderTime");
    }

    private void refreshExamDate() {
        examDateButton.setText(examDate == null
                ? "Sin fecha (toca para elegir)"
                : UserSettings.formatExamDateForDisplay(examDate));
        clearExamDateButton.setVisibility(examDate == null ? View.GONE : View.VISIBLE);
    }

    private void showExamDatePicker() {
        long todayUtc = MaterialDatePicker.todayInUtcMilliseconds();
        long selection = todayUtc;
        if (examDate != null) {
            try {
                String[] p = examDate.split("-");
                Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                utc.clear();
                utc.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
                selection = Math.max(utc.getTimeInMillis(), todayUtc);
            } catch (RuntimeException ignored) {
            }
        }
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.from(todayUtc))
                .build();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Fecha del examen")
                .setSelection(selection)
                .setCalendarConstraints(constraints)
                .build();
        picker.addOnPositiveButtonClickListener(selected -> {
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.setTimeInMillis(selected);
            examDate = UserSettings.formatExamDate(
                    utc.get(Calendar.YEAR), utc.get(Calendar.MONTH) + 1, utc.get(Calendar.DAY_OF_MONTH));
            UserSettings.saveExamDate(this, examDate);
            refreshExamDate();
        });
        picker.show(getSupportFragmentManager(), "examDate");
    }

    private void refreshPermissionStatus() {
        boolean notificationsGranted = isNotificationPermissionGranted();
        boolean exactAlarmGranted = canScheduleExactAlarms();
        String notifStatus = notificationsGranted ? "OK" : "FALTA";
        String alarmStatus = exactAlarmGranted ? "OK" : "FALTA";
        permissionStatusText.setText(
                "Permiso notificaciones: " + notifStatus + "\n" +
                "Permiso alarma exacta: " + alarmStatus
        );
    }

    private boolean isNotificationPermissionGranted() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean canScheduleExactAlarms() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    private void openRelevantPermissionSettings() {
        if (!isNotificationPermissionGranted() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(intent);
            return;
        }
        if (!canScheduleExactAlarms() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    .setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            return;
        }
        Toast.makeText(this, "Ya tienes todos los permisos necesarios", Toast.LENGTH_SHORT).show();
    }

    private void testNotificationNow() {
        NotificationScheduler.createNotificationChannel(this);
        NotificationScheduler.triggerTestReminderNow(this);
        Toast.makeText(this, "Notificación de prueba enviada", Toast.LENGTH_SHORT).show();
    }

    private void showOnboardingAgain() {
        OnboardingHelper.resetOnboarding(this);
        startActivity(new Intent(this, OnboardingActivity.class));
        finish();
    }

    private void openAbout() {
        Uri uri = Uri.parse("https://racemprende.github.io/opostests_nursia_privacy/");
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "No se encontró un navegador para abrir el enlace", Toast.LENGTH_LONG).show();
        }
    }

    private void showCommunityPicker(boolean forLegislation) {
        final List<String> allCommunities = appDatabaseHelper.getAvailableCommunitiesForCategory(forLegislation);
        if (allCommunities.isEmpty()) {
            Toast.makeText(this, "No hay comunidades disponibles para esta categoría.", Toast.LENGTH_SHORT).show();
            return;
        }

        Set<String> currentSelection = forLegislation
                ? UserSettings.getLegislationCommunitiesFilter(this)
                : UserSettings.getTheoryCommunitiesFilter(this);

        final boolean[] checked = new boolean[allCommunities.size()];
        for (int i = 0; i < allCommunities.size(); i++) {
            checked[i] = currentSelection == null || currentSelection.contains(allCommunities.get(i));
        }

        String title = forLegislation
                ? "Comunidades (Legislación)"
                : "Comunidades (Teoría)";

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setMultiChoiceItems(
                        allCommunities.toArray(new String[0]),
                        checked,
                        (d, which, isChecked) -> checked[which] = isChecked
                )
                .setPositiveButton("Guardar", (d, which) -> {
                    Set<String> selected = new HashSet<>();
                    for (int i = 0; i < allCommunities.size(); i++) {
                        if (checked[i]) {
                            selected.add(allCommunities.get(i));
                        }
                    }
                    if (forLegislation) {
                        UserSettings.saveLegislationCommunities(this, selected);
                    } else {
                        UserSettings.saveTheoryCommunities(this, selected);
                    }
                    refreshCommunityButtons();
                })
                .setNeutralButton("INCLUIR TODAS", null)
                .setNegativeButton("QUITAR TODAS", null)
                .show();

        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> setAllChecked(dialog, checked, true));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> setAllChecked(dialog, checked, false));
    }

    private void setAllChecked(AlertDialog dialog, boolean[] checked, boolean value) {
        for (int i = 0; i < checked.length; i++) {
            checked[i] = value;
            dialog.getListView().setItemChecked(i, value);
        }
    }

    private void refreshCommunityButtons() {
        selectTheoryCommunitiesButton.setText(buildCommunityButtonLabel(false));
        selectLegislationCommunitiesButton.setText(buildCommunityButtonLabel(true));
    }

    private String buildCommunityButtonLabel(boolean forLegislation) {
        String prefix = forLegislation ? "Legislación: " : "Teoría: ";
        List<String> available = appDatabaseHelper.getAvailableCommunitiesForCategory(forLegislation);
        Set<String> selected = forLegislation
                ? UserSettings.getLegislationCommunitiesFilter(this)
                : UserSettings.getTheoryCommunitiesFilter(this);
        if (selected == null) {
            return prefix + "Todas";
        }
        if (selected.isEmpty()) {
            return prefix + "Ninguna";
        }
        if (!available.isEmpty() && selected.containsAll(available)) {
            return prefix + "Todas";
        }
        return prefix + selected.size() + "/" + available.size();
    }

    private void startBackgroundAnimation() {
        android.view.ViewGroup root = findViewById(android.R.id.content);
        if (root == null || root.getChildCount() == 0) {
            return;
        }
        android.view.View content = root.getChildAt(0);
        if (content != null && content.getBackground() instanceof android.graphics.drawable.AnimationDrawable) {
            android.graphics.drawable.AnimationDrawable animated = (android.graphics.drawable.AnimationDrawable) content.getBackground();
            animated.setEnterFadeDuration(2000);
            animated.setExitFadeDuration(2000);
            animated.start();
        }
    }
}
