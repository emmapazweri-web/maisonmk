package com.maisonmk.emmanuel;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/** Admin: schedule a live class (or edit one) by pasting a Google Meet link. */
public class AddLiveClassActivity extends MkActivity {

    private Session session;
    private EditText etTitle;
    private EditText etLink;
    private EditText etDuration;
    private EditText etDescription;
    private Button btnDate;
    private Button btnTime;
    private Button btnCourse;
    private Button btnSave;
    private TextView tvStatus;

    private final Calendar when = Calendar.getInstance();
    private int editId = 0;
    private int courseId = 0;
    private String courseTitle = "";
    private JSONArray courses = new JSONArray();
    private boolean saving = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn() || !session.isAdmin()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_add_live_class);

        etTitle = (EditText) findViewById(R.id.etTitle);
        etLink = (EditText) findViewById(R.id.etLink);
        etDuration = (EditText) findViewById(R.id.etDuration);
        etDescription = (EditText) findViewById(R.id.etDescription);
        btnDate = (Button) findViewById(R.id.btnDate);
        btnTime = (Button) findViewById(R.id.btnTime);
        btnCourse = (Button) findViewById(R.id.btnCourse);
        btnSave = (Button) findViewById(R.id.btnSave);
        tvStatus = (TextView) findViewById(R.id.tvStatus);

        // default: tomorrow, 18:00
        when.add(Calendar.DAY_OF_YEAR, 1);
        when.set(Calendar.HOUR_OF_DAY, 18);
        when.set(Calendar.MINUTE, 0);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);

        Bundle ex = getIntent().getExtras();
        if (ex != null && ex.getInt("id", 0) > 0) {
            editId = ex.getInt("id");
            etTitle.setText(ex.getString("title", ""));
            etLink.setText(ex.getString("link", ""));
            etDescription.setText(ex.getString("description", ""));
            etDuration.setText(String.valueOf(ex.getInt("duration_min", 60)));
            long ts = ex.getLong("starts_ts", 0);
            if (ts > 0) when.setTimeInMillis(ts * 1000L);
            courseId = ex.getInt("course_id", 0);
            courseTitle = ex.getString("course_title", "");
            ((TextView) findViewById(R.id.tvHeading)).setText(LanguageManager.tr(this, "Edit live class"));
            btnSave.setText(LanguageManager.tr(this, "Save changes"));
        }
        showWhen();
        showCourse();

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new DatePickerDialog(AddLiveClassActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker p, int y, int m, int d) {
                        when.set(Calendar.YEAR, y);
                        when.set(Calendar.MONTH, m);
                        when.set(Calendar.DAY_OF_MONTH, d);
                        showWhen();
                    }
                }, when.get(Calendar.YEAR), when.get(Calendar.MONTH), when.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        btnTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new TimePickerDialog(AddLiveClassActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker p, int h, int min) {
                        when.set(Calendar.HOUR_OF_DAY, h);
                        when.set(Calendar.MINUTE, min);
                        showWhen();
                    }
                }, when.get(Calendar.HOUR_OF_DAY), when.get(Calendar.MINUTE), true).show();
            }
        });
        btnCourse.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseCourse();
            }
        });
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        loadCourses();
    }

    private void showWhen() {
        btnDate.setText(new java.text.SimpleDateFormat("EEE d MMM yyyy", LiveUtil.localeFor(this))
                .format(when.getTime()));
        btnTime.setText(new java.text.SimpleDateFormat("HH:mm", LiveUtil.localeFor(this))
                .format(when.getTime()));
    }

    private void showCourse() {
        btnCourse.setText(LanguageManager.tr(this, "Course (optional)") + ": "
                + (courseId > 0 && courseTitle.length() > 0 ? courseTitle : LanguageManager.tr(this, "none")));
    }

    private void loadCourses() {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONArray arr = ApiClient.get("courses.php", token).getJSONArray("courses");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            courses = arr;
                        }
                    });
                } catch (Exception ignored) {
                    // the course choice is optional: the form still works without it
                }
            }
        }).start();
    }

    private void chooseCourse() {
        final int n = courses.length();
        final String[] names = new String[n + 1];
        final int[] ids = new int[n + 1];
        names[0] = LanguageManager.tr(this, "No specific course");
        ids[0] = 0;
        for (int i = 0; i < n; i++) {
            JSONObject c = courses.optJSONObject(i);
            names[i + 1] = c == null ? "" : c.optString("title", "");
            ids[i + 1] = c == null ? 0 : c.optInt("id", 0);
        }
        new LanguageManager.Builder(this)
                .setTitle("Link to a course")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        courseId = ids[which];
                        courseTitle = which == 0 ? "" : names[which];
                        showCourse();
                    }
                })
                .show();
    }

    private void problem(String msg) {
        tvStatus.setText(LanguageManager.tr(this, msg));
        tvStatus.setVisibility(View.VISIBLE);
    }

    private void save() {
        if (saving) return;
        final String title = etTitle.getText().toString().trim();
        final String link = etLink.getText().toString().trim();
        String durText = etDuration.getText().toString().trim();
        int dur = 60;
        try {
            if (durText.length() > 0) dur = Integer.parseInt(durText);
        } catch (NumberFormatException ignored) {
        }
        if (title.length() < 2) {
            problem("Please enter a title for the class.");
            return;
        }
        String lowLink = link.toLowerCase(java.util.Locale.ROOT);
        if (!(lowLink.contains("meet.google.com/") || lowLink.contains("g.co/meet/"))) {
            problem("Please paste a Google Meet link (meet.google.com/...).");
            return;
        }
        if (dur < 10 || dur > 480) {
            problem("The duration must be between 10 and 480 minutes.");
            return;
        }
        if (editId == 0 && when.getTimeInMillis() < System.currentTimeMillis() - 5 * 60000L) {
            problem("This time is already in the past. Please choose a future time.");
            return;
        }
        tvStatus.setVisibility(View.GONE);
        saving = true;
        btnSave.setEnabled(false);
        btnSave.setText(LanguageManager.tr(this, "Saving..."));

        final Map<String, String> f = new HashMap<String, String>();
        f.put("title", title);
        f.put("link", link);
        f.put("description", etDescription.getText().toString().trim());
        f.put("starts_ts", String.valueOf(when.getTimeInMillis() / 1000L));
        f.put("duration_min", String.valueOf(dur));
        f.put("course_id", String.valueOf(courseId));
        if (editId > 0) f.put("id", String.valueOf(editId));
        final String token = session.token();

        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    ApiClient.post("add_live_class.php", token, f);
                } catch (ApiClient.ApiException e) {
                    err = e.getMessage();
                }
                final String msg = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        saving = false;
                        btnSave.setEnabled(true);
                        btnSave.setText(LanguageManager.tr(AddLiveClassActivity.this,
                                editId > 0 ? "Save changes" : "Schedule class"));
                        if (msg != null) {
                            problem(msg);
                            return;
                        }
                        Toast.makeText(AddLiveClassActivity.this,
                                LanguageManager.tr(AddLiveClassActivity.this,
                                        editId > 0 ? "Class updated." : "Class scheduled. Students were notified."),
                                Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
            }
        }).start();
    }
}
