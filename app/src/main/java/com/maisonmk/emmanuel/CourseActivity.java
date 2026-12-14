package com.maisonmk.emmanuel;

import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ClipData;
import android.os.Build;
import android.app.AlertDialog;
import android.view.Gravity;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/** One course: pictures, description, video, contact info and the student's progress. */
public class CourseActivity extends MkActivity {

    public static final String EXTRA_COURSE = "course";   // the course as JSON text
    /** Optional "v", "p:<pdfId>" or "q:<quizId>": open that item straight away (Continue learning). */
    public static final String EXTRA_RESUME = "resume";

    private String resumeKind = "";
    private int resumeId = 0;

    private Session session;
    private String progressKey;
    private TextView tvProgress;
    private ProgressBar barProgress;

    private static final int REQ_PDF = 41;
    private JSONObject course;
    private Button btnAddPdf;
    private Button btnComplete;
    private volatile boolean uploadingPdf = false;

    private static final int REQ_QUIZ_PLAY = 51;
    private static final int REQ_QUIZ_EDIT = 52;
    /** The quizzes of this course with the student's results, from the server. */
    private JSONArray quizzes = new JSONArray();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }

        try {
            course = new JSONObject(getIntent().getStringExtra(EXTRA_COURSE));
        } catch (Exception e) {
            finish();
            return;
        }
        if (course.optBoolean("locked", false)) {
            // A paid course and no premium account: show the premium screen instead.
            PremiumActivity.open(this, course.optString("title", ""));
            finish();
            return;
        }
        setContentView(R.layout.activity_course);

        String resume = getIntent().getStringExtra(EXTRA_RESUME);
        if (resume != null && resume.length() > 0) {
            resumeKind = resume.substring(0, 1);
            int colon = resume.indexOf(':');
            if (colon >= 0) {
                try {
                    resumeId = Integer.parseInt(resume.substring(colon + 1));
                } catch (Exception ignored) {
                }
            }
            getIntent().removeExtra(EXTRA_RESUME);      // only once, not again after a rotation
        }

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        final String title = course.optString("title", "");
        ((TextView) findViewById(R.id.tvTitle)).setText(title);

        TextView tvDesc = (TextView) findViewById(R.id.tvDesc);
        String desc = course.optString("description", "");
        if (desc.length() > 0) {
            tvDesc.setText(desc);
        } else {
            tvDesc.setVisibility(View.GONE);
        }

        progressKey = "c" + course.optInt("id");
        tvProgress = (TextView) findViewById(R.id.tvProgress);
        barProgress = (ProgressBar) findViewById(R.id.barProgress);
        btnComplete = (Button) findViewById(R.id.btnComplete);
        btnComplete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean nowComplete = !session.isCourseComplete(progressKey);
                if (nowComplete && !allQuizzesPassed()) {
                    Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, "Pass all the quizzes and the final test first"), Toast.LENGTH_LONG).show();
                    return;
                }
                if (nowComplete && doneItems() < totalItems()) {
                    Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, "Open the video and every document of this course first"), Toast.LENGTH_LONG).show();
                    return;
                }
                session.setCourseComplete(progressKey, nowComplete);
                updateProgress();
                if (nowComplete) {
                    requestCertificate();
                }
            }
        });
        showProgress();

        buildCourseMark();

        buildGallery(course.optJSONArray("images"), title);
        buildVideo(course, title);

        btnAddPdf = (Button) findViewById(R.id.btnAddPdf);
        if (session.isAdmin()) {
            btnAddPdf.setVisibility(View.VISIBLE);
            btnAddPdf.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickPdfs();
                }
            });
        }
        buildPdfs();
        buildQuizzes();
        loadQuizzes();
        buildContact(course.optJSONObject("contact"));

        if (LastActivity.VIDEO.equals(resumeKind)) {
            resumeKind = "";
            final View vb = findViewById(R.id.btnVideo);
            if (vb != null && vb.getVisibility() == View.VISIBLE) {
                vb.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) vb.performClick();
                    }
                });
            }
        }
    }

    /** The FREE / PRO tag of this course, and (admin) the button that switches it. */
    private void buildCourseMark() {
        final boolean paid = course.optBoolean("premium", false);
        LinearLayout row = (LinearLayout) findViewById(R.id.badgeRow);
        row.removeAllViews();
        if (paid || session.isAdmin()) {
            row.addView(ProBadge.create(this, paid));
        } else {
            row.setVisibility(View.GONE);
        }
        Button btn = (Button) findViewById(R.id.btnCoursePremium);
        if (session.isAdmin()) {
            btn.setVisibility(View.VISIBLE);
            btn.setText(paid ? "This course is PRO (paid) - make it FREE" : "This course is FREE - make it PRO (paid)");
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setPremium("course", course.optInt("id"), !paid);
                }
            });
        }
    }

    /** Admin: marks the course or one PDF as PRO or FREE. */
    private void setPremium(final String target, final int id, final boolean premium) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    java.util.Map<String, String> f = new java.util.HashMap<String, String>();
                    f.put("target", target);
                    f.put("id", String.valueOf(id));
                    f.put("premium", premium ? "1" : "0");
                    JSONObject r = ApiClient.post("set_premium.php", token, f);
                    final JSONObject updated = r.optJSONObject("course");
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            if (updated != null) course = updated;
                            buildCourseMark();
                            buildPdfs();
                            Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, premium ? "Now PRO (paid)." : "Now FREE.") ,
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private boolean wentToPremium = false;
    private String videoUrl = "";

    /** "Resume video (3:42)" on the video button, once the student has started it. */
    private void refreshResumeLabels() {
        if (videoUrl.length() == 0) return;
        Button btn = (Button) findViewById(R.id.btnVideo);
        if (btn == null) return;
        int pos = Resume.video(this, videoUrl);
        boolean watched = session != null && session.isItemDone(progressKey, "v");
        btn.setText(pos > 0 ? "Resume video from " + Resume.clock(pos)
                : (watched ? "\u2713 Watched - watch again" : "Watch the course video"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session != null && course != null && findViewById(R.id.pdfList) != null) {
            refreshResumeLabels();
            updateProgress();        // the video may have just been watched to the end
            buildPdfs();             // "page 12" hints refresh after reading
        }
        // Back from the premium screen: reload the course, it may be unlocked now.
        if (wentToPremium && session != null && session.isPremium()) {
            wentToPremium = false;
            final String token = session.token();
            final int id = course.optInt("id");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        JSONArray all = ApiClient.get("courses.php", token).getJSONArray("courses");
                        for (int i = 0; i < all.length(); i++) {
                            final JSONObject c = all.optJSONObject(i);
                            if (c != null && c.optInt("id") == id) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (isFinishing()) return;
                                        getIntent().putExtra(EXTRA_COURSE, c.toString());
                                        recreate();
                                    }
                                });
                                return;
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
            }).start();
        }
    }

    /** The things a student can finish in this course: the video and every unlocked PDF. */
    private int totalItems() {
        int t = course.optString("video_url", "").length() > 0 ? 1 : 0;
        JSONArray pdfs = course.optJSONArray("pdfs");
        for (int i = 0; pdfs != null && i < pdfs.length(); i++) {
            JSONObject d = pdfs.optJSONObject(i);
            if (d != null && !d.optBoolean("locked", false)) t++;
        }
        t += quizzes.length();
        return t;
    }

    private int doneItems() {
        int n = 0;
        if (course.optString("video_url", "").length() > 0 && session.isItemDone(progressKey, "v")) n++;
        JSONArray pdfs = course.optJSONArray("pdfs");
        for (int i = 0; pdfs != null && i < pdfs.length(); i++) {
            JSONObject d = pdfs.optJSONObject(i);
            if (d != null && !d.optBoolean("locked", false)
                    && session.isItemDone(progressKey, "p" + d.optInt("id"))) n++;
        }
        for (int i = 0; i < quizzes.length(); i++) {
            JSONObject q = quizzes.optJSONObject(i);
            if (q != null && q.optBoolean("passed", false)) n++;
        }
        return n;
    }

    /** Progress follows what the student opened (video, PDFs); "complete" sets it to 100%. */
    private void updateProgress() {
        int total = totalItems();
        int p;
        if (session.isCourseComplete(progressKey)) p = 100;
        else p = total == 0 ? 0 : doneItems() * 100 / total;
        int prev = session.getProgress(progressKey);
        session.setProgress(progressKey, p);
        showProgress();
        buildPdfs();
        if (p >= 100 && prev < 100) {
            session.setCourseComplete(progressKey, true);
            requestCertificate();
        }
    }

    /** Ask the server for an official certificate (idempotent). */
    private void requestCertificate() {
        final int courseId = course.optInt("id", 0);
        final String title = course.optString("title", "");
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    java.util.Map<String, String> f = new java.util.HashMap<String, String>();
                    f.put("course_id", String.valueOf(courseId));
                    f.put("course_title", title);
                    final org.json.JSONObject r = ApiClient.post("certificates.php", token, f);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (r.optBoolean("ok", false)) {
                                Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, "Certificate ready — open My certificates"),
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    // The server decides: a course certificate needs that course finished (video, documents, quizzes).
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (e.code != 401) Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private void showProgress() {
        int p = session.getProgress(progressKey);
        int total = totalItems();
        tvProgress.setText("Your progress: " + p + "%"
                + (total > 0 ? "  (" + doneItems() + " of " + total + " done)" : ""));
        barProgress.setProgress(p);
        if (btnComplete != null) {
            btnComplete.setText(session.isCourseComplete(progressKey)
                    ? "Course completed - tap to undo" : "Mark course as complete");
        }
    }

    // ----------------------------------------------------------------- pictures

    private void buildGallery(JSONArray images, String title) {
        View gallery = findViewById(R.id.gallery);
        if (images == null || images.length() == 0) {
            gallery.setVisibility(View.GONE);
            return;
        }
        LinearLayout strip = (LinearLayout) findViewById(R.id.galleryStrip);
        int screen = getResources().getDisplayMetrics().widthPixels;
        int many = images.length() > 1 ? 1 : 0;
        // One picture fills the width; several are narrower so the next one peeks in.
        int width = many == 1 ? (int) (screen * 0.78f) : screen - dp(32);
        int height = dp(210);
        Bitmap placeholder = ImageUtil.tile(title, 200);

        for (int i = 0; i < images.length(); i++) {
            JSONObject im = images.optJSONObject(i);
            if (im == null) continue;
            final String url = im.optString("url", "");

            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(getResources().getColor(R.color.track));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
            lp.rightMargin = dp(10);
            iv.setLayoutParams(lp);
            iv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showFullScreen(url);
                }
            });
            strip.addView(iv);
            ImageLoader.load(this, iv, url, 1000, placeholder);
        }
        findViewById(R.id.tvGalleryHint).setVisibility(View.VISIBLE);
    }

    private void showFullScreen(String url) {
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        iv.setBackgroundColor(0xFF000000);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        iv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        d.setContentView(iv);
        d.show();
        ImageLoader.load(this, iv, url, 1000, null);
    }

    // -------------------------------------------------------------------- video

    private void buildVideo(JSONObject course, final String title) {
        final String url = course.optString("video_url", "");
        if (url.length() == 0) return;

        Button btn = (Button) findViewById(R.id.btnVideo);
        btn.setVisibility(View.VISIBLE);
        long size = course.optLong("video_size", 0);
        final long videoBytes = size;
        final String meta = size > 0 ? Formatter.formatShortFileSize(this, size) : "";
        final String caption = course.optString("description", "");

        if (isDirectVideo(url)) {
            TextView save = new TextView(this);
            save.setTextSize(14);
            save.setGravity(Gravity.CENTER);
            save.setPadding(dp(20), dp(10), dp(20), dp(2));
            ((ViewGroup) btn.getParent()).addView(save,
                    ((ViewGroup) btn.getParent()).indexOfChild(btn) + 1,
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
            OfflineSave.bind(this, save, Downloads.KIND_VIDEO, url, title, caption, size, null);
        }

        videoUrl = url;
        refreshResumeLabels();
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LastActivity.save(CourseActivity.this, course.optInt("id"),
                        course.optString("title", ""), LastActivity.VIDEO, 0, "Course video");
                if (!isDirectVideo(url)) {
                    // A web page (YouTube...) cannot be tracked, so opening it counts.
                    session.setItemDone(progressKey, "v");
                    ProgressSync.push(session, course.optInt("id"), "v");
                    updateProgress();
                }
                if (isDirectVideo(url)) {
                    Intent i = new Intent(CourseActivity.this, PlayerActivity.class);
                    i.putExtra(PlayerActivity.EXTRA_COURSE_ID, course.optInt("id"));
                    i.putExtra(PlayerActivity.EXTRA_URL, url);
                    i.putExtra(PlayerActivity.EXTRA_TITLE, title);
                    i.putExtra(PlayerActivity.EXTRA_CAPTION, caption);
                    i.putExtra(PlayerActivity.EXTRA_META, meta);
                    i.putExtra(PlayerActivity.EXTRA_SIZE, videoBytes);
                    startActivity(i);
                } else {
                    // A web page (YouTube, Vimeo...): let the phone open it in the right app.
                    open(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                }
            }
        });
    }

    private static boolean isDirectVideo(String url) {
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        return u.endsWith(".mp4") || u.endsWith(".m4v") || u.endsWith(".3gp") || u.endsWith(".webm");
    }

    // ------------------------------------------------------------------ quizzes

    private boolean allQuizzesPassed() {
        for (int i = 0; i < quizzes.length(); i++) {
            JSONObject q = quizzes.optJSONObject(i);
            if (q != null && !q.optBoolean("passed", false)) return false;
        }
        return true;
    }

    private boolean lessonQuizzesPassed() {
        for (int i = 0; i < quizzes.length(); i++) {
            JSONObject q = quizzes.optJSONObject(i);
            if (q != null && !"final".equals(q.optString("kind")) && !q.optBoolean("passed", false)) return false;
        }
        return true;
    }

    /** Asks the server for this course's quizzes and the student's results. */
    private void loadQuizzes() {
        final String token = session.token();
        final int id = course.optInt("id");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("quiz.php?action=list&course_id=" + id, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) return;
                            JSONArray list = r.optJSONArray("quizzes");
                            quizzes = list == null ? new JSONArray() : list;
                            updateProgress();       // counts passed quizzes, and may award the certificate
                            buildQuizzes();
                        }
                    });
                } catch (Exception ignored) {
                    // Offline: the quiz card simply stays as it was.
                }
            }
        }).start();
    }

    /** The "Quizzes & tests" card: one row per quiz, the final test last. */
    private void buildQuizzes() {
        LinearLayout list = (LinearLayout) findViewById(R.id.quizList);
        list.removeAllViews();
        int n = quizzes.length();
        findViewById(R.id.quizBox).setVisibility(n > 0 || session.isAdmin() ? View.VISIBLE : View.GONE);
        Button add = (Button) findViewById(R.id.btnAddQuiz);
        if (session.isAdmin()) {
            add.setVisibility(View.VISIBLE);
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openEditor(0);
                }
            });
        }
        if (n == 0 && session.isAdmin()) {
            TextView none = new TextView(this);
            none.setText("No quizzes yet. Add one \u2014 students pass them to earn their certificate.");
            none.setTextSize(13);
            none.setTextColor(getResources().getColor(R.color.text_muted));
            none.setPadding(0, dp(8), 0, 0);
            list.addView(none);
        }

        boolean lessonsDone = lessonQuizzesPassed();
        for (int i = 0; i < n; i++) {
            final JSONObject q = quizzes.optJSONObject(i);
            if (q == null) continue;
            final int quizId = q.optInt("id");
            final String name = q.optString("title", "Quiz");
            final boolean isFinal = "final".equals(q.optString("kind"));
            final boolean passed = q.optBoolean("passed", false);
            final boolean locked = isFinal && !lessonsDone && !session.isAdmin();
            final int waitSec = q.isNull("wait_seconds") ? 0 : q.optInt("wait_seconds", 0);
            final boolean waiting = !passed && !session.isAdmin() && waitSec > 0;
            final int timeMin = q.optInt("time_limit_min", 0);
            final int maxTries = q.optInt("max_attempts", 0);
            final int perTry = q.optInt("questions", 0);
            final int triesLeft = q.has("attempts_left") && !q.isNull("attempts_left") ? q.optInt("attempts_left") : -1;
            int best = q.has("best") && !q.isNull("best") ? q.optInt("best") : -1;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(12), dp(12), dp(12));
            row.setBackgroundResource(R.drawable.bg_quiz_row);
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (locked) {
                        Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, "Pass the lesson quizzes to unlock the final test"), Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (waiting) {
                        Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, "You can try this again in ")
                                + (waitSec >= 3600 ? ((waitSec + 3599) / 3600) + " h" : ((waitSec + 59) / 60) + " min"),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    LastActivity.save(CourseActivity.this, course.optInt("id"),
                            course.optString("title", ""), LastActivity.QUIZ, quizId, name);
                    final Intent it = new Intent(CourseActivity.this, QuizActivity.class);
                    it.putExtra(QuizActivity.EXTRA_QUIZ_ID, quizId);
                    it.putExtra(QuizActivity.EXTRA_TITLE, name);
                    it.putExtra(QuizActivity.EXTRA_COURSE_ID, course.optInt("id"));
                    boolean rules = !session.isAdmin() && !passed && (timeMin > 0 || maxTries > 0 || isFinal);
                    if (!rules) {
                        startActivityForResult(it, REQ_QUIZ_PLAY);
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    sb.append(perTry).append(" questions");
                    if (timeMin > 0) sb.append(" in ").append(timeMin).append(" minutes");
                    sb.append(".");
                    if (isFinal) sb.append("\nThe right answers are shown only at the end.");
                    if (triesLeft >= 0) sb.append("\nAttempts left: ").append(triesLeft).append(". Quitting also uses one attempt.");
                    sb.append("\n\nReady?");
                    new LanguageManager.Builder(CourseActivity.this)
                            .setTitle(name)
                            .setMessage(sb.toString())
                            .setNegativeButton("Not now", null)
                            .setPositiveButton("Start", new android.content.DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(android.content.DialogInterface d, int w) {
                                    startActivityForResult(it, REQ_QUIZ_PLAY);
                                }
                            })
                            .show();
                }
            });

            TextView icon = new TextView(this);
            icon.setText(passed ? "\u2713" : (locked ? "\uD83D\uDD12" : (isFinal ? "\uD83C\uDFC6" : "\uD83D\uDCDD")));
            icon.setGravity(Gravity.CENTER);
            icon.setTextSize(passed ? 20 : 18);
            icon.setTextColor(passed ? 0xFFFFFFFF : 0xFF173B8F);
            android.graphics.drawable.GradientDrawable chip = new android.graphics.drawable.GradientDrawable();
            chip.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            chip.setCornerRadius(dp(14));
            chip.setColor(passed ? 0xFF16845B : (isFinal ? 0xFFFFF3DC : 0xFFE3EAFB));
            icon.setBackgroundDrawable(chip);
            row.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));

            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = dp(12);
            row.addView(text, tlp);

            TextView tvName = new TextView(this);
            tvName.setText(name + (isFinal ? "  \u00B7  Final test" : ""));
            tvName.setTextSize(15.5f);
            tvName.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            tvName.setTextColor(getResources().getColor(R.color.text_dark));
            text.addView(tvName);

            TextView meta = new TextView(this);
            String info = q.optInt("questions") + " questions \u00B7 pass mark " + q.optInt("pass_mark", 70) + "%"
                    + (timeMin > 0 ? " \u00B7 " + timeMin + " min" : "")
                    + (maxTries > 0 ? (triesLeft >= 0 && !passed
                            ? " \u00B7 " + triesLeft + " of " + maxTries + " tries left"
                            : " \u00B7 " + maxTries + " tries") : "");
            if (locked) info = "Locked \u00B7 pass the lesson quizzes first";
            else if (waiting) info = "Wait " + (waitSec >= 3600 ? ((waitSec + 3599) / 3600) + " h" : ((waitSec + 59) / 60) + " min")
                    + " before your next try";
            else if (passed) info = "Passed \u00B7 best score " + best + "%";
            else if (best >= 0) info = "Best score " + best + "% \u00B7 not passed yet \u2014 try again";
            meta.setText(info);
            meta.setTextSize(12);
            meta.setTextColor(passed ? 0xFF16845B : getResources().getColor(R.color.text_muted));
            text.addView(meta);

            if (session.isAdmin()) {
                TextView edit = new TextView(this);
                edit.setText("Edit");
                edit.setTextSize(13);
                edit.setTextColor(getResources().getColor(R.color.primary));
                edit.setPadding(dp(10), dp(8), dp(6), dp(8));
                edit.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openEditor(quizId);
                    }
                });
                row.addView(edit);
            } else if (!locked) {
                TextView go = new TextView(this);
                go.setText(waiting ? "Wait" : (passed ? "Retake" : (best >= 0 ? "Retry" : "Start")));
                go.setTextSize(13);
                go.setGravity(Gravity.CENTER);
                go.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
                go.setTextColor(waiting ? 0xFF6B7488 : (passed ? 0xFF16845B : 0xFFFFFFFF));
                android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
                pill.setCornerRadius(dp(20));
                pill.setColor(waiting ? 0xFFE9EDF7 : (passed ? 0xFFE6F6EF : 0xFF173B8F));
                go.setBackgroundDrawable(pill);
                go.setPadding(dp(16), dp(8), dp(16), dp(8));
                LinearLayout.LayoutParams golp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                golp.leftMargin = dp(8);
                row.addView(go, golp);
            }
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = dp(10);
            list.addView(row, rowLp);
            if (LastActivity.QUIZ.equals(resumeKind) && resumeId == quizId) {
                resumeKind = "";
                final View target = row;
                target.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) target.performClick();
                    }
                });
            }
        }
    }

    private void openEditor(int quizId) {
        Intent it = new Intent(this, QuizEditorActivity.class);
        it.putExtra(QuizEditorActivity.EXTRA_COURSE_ID, course.optInt("id"));
        it.putExtra(QuizEditorActivity.EXTRA_COURSE_TITLE, course.optString("title", ""));
        it.putExtra(QuizEditorActivity.EXTRA_QUIZ_ID, quizId);
        startActivityForResult(it, REQ_QUIZ_EDIT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_QUIZ_PLAY || requestCode == REQ_QUIZ_EDIT) {
            loadQuizzes();          // fresh results; passing the last quiz can finish the course
        }
        handlePdfResult(requestCode, resultCode, data);
    }

    // --------------------------------------------------------------------- PDFs

    /** The "Documents (PDF)" card: one row per PDF. The admin can also add and remove them. */
    private void buildPdfs() {
        LinearLayout list = (LinearLayout) findViewById(R.id.pdfList);
        list.removeAllViews();
        JSONArray pdfs = course.optJSONArray("pdfs");
        int n = pdfs == null ? 0 : pdfs.length();

        // Students see the card only when there is something in it; the admin always sees it.
        findViewById(R.id.pdfBox).setVisibility(n > 0 || session.isAdmin() ? View.VISIBLE : View.GONE);
        if (btnAddPdf != null) {
            btnAddPdf.setText(n >= PdfUpload.MAX_PDFS ? "Maximum of " + PdfUpload.MAX_PDFS + " PDFs reached"
                    : "Add a PDF (admin)");
        }
        if (n == 0 && session.isAdmin()) {
            TextView none = new TextView(this);
            none.setText("No documents yet.");
            none.setTextSize(13);
            none.setTextColor(getResources().getColor(R.color.text_muted));
            none.setPadding(0, dp(8), 0, 0);
            list.addView(none);
        }

        for (int i = 0; i < n; i++) {
            final JSONObject d = pdfs.optJSONObject(i);
            if (d == null) continue;
            final String url = d.optString("url", "");
            final String name = d.optString("title", "Document");
            final int id = d.optInt("id");
            final boolean pdfPaid = d.optBoolean("premium", false);
            final boolean pdfLocked = d.optBoolean("locked", false);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(12), 0, 0);
            row.setBackgroundResource(R.drawable.bg_row_press);
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (pdfLocked) {
                        wentToPremium = true;
                        PremiumActivity.open(CourseActivity.this, name);
                        return;
                    }
                    session.setItemDone(progressKey, "p" + id);
                    LastActivity.save(CourseActivity.this, course.optInt("id"),
                            course.optString("title", ""), LastActivity.PDF, id, name);
                    ProgressSync.push(session, course.optInt("id"), "p" + id);
                    openPdf(url, name);
                    updateProgress();
                }
            });

            android.widget.ImageView tag = new android.widget.ImageView(this);
            tag.setImageDrawable(getResources().getDrawable(R.drawable.ic_pdf));
            tag.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            row.addView(tag, new LinearLayout.LayoutParams(dp(36), dp(36)));

            LinearLayout text = new LinearLayout(this);
            text.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.leftMargin = dp(12);
            row.addView(text, tlp);

            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            text.addView(nameRow);

            TextView tvName = new TextView(this);
            tvName.setText(name);
            tvName.setTextSize(15);
            tvName.setTextColor(getResources().getColor(R.color.primary));
            nameRow.addView(tvName, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // Admin sees FREE or PRO on every PDF (tap to change); students see PRO on the paid ones.
            if (pdfPaid || session.isAdmin()) {
                TextView badge = ProBadge.create(this, pdfPaid);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.leftMargin = dp(8);
                nameRow.addView(badge, blp);
                if (session.isAdmin()) {
                    badge.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            setPremium("pdf", id, !pdfPaid);
                        }
                    });
                }
            }

            long size = d.optLong("size", 0);
            TextView tvMeta = new TextView(this);
            String sizeText = size > 0 ? Formatter.formatShortFileSize(this, size) + " - " : "";
            if (!pdfLocked && session.isItemDone(progressKey, "p" + id)) sizeText = "\u2713 Opened - " + sizeText;
            tvMeta.setText(pdfLocked ? sizeText + "Premium - tap to unlock"
                    : (session.isAdmin() ? sizeText + "tap " + (pdfPaid ? "PRO" : "FREE") + " to change"
                    : sizeText + (Resume.pdfPage(this, url) > 0
                            ? "tap to continue on page " + (Resume.pdfPage(this, url) + 1) : "tap to read")));
            tvMeta.setTextSize(12);
            tvMeta.setTextColor(getResources().getColor(R.color.text_muted));
            text.addView(tvMeta);

            if (!pdfLocked && url.length() > 0) {
                TextView dl = new TextView(this);
                dl.setTextSize(13);
                dl.setPadding(dp(10), dp(8), dp(4), dp(8));
                OfflineSave.bind(this, dl, Downloads.KIND_PDF, url, name, "", d.optLong("size", 0),
                        new Runnable() {
                            @Override
                            public void run() {
                                if (!isFinishing()) buildPdfs();
                            }
                        });
                row.addView(dl);
            }

            if (session.isAdmin()) {
                TextView del = new TextView(this);
                del.setText("Remove");
                del.setTextSize(13);
                del.setTextColor(getResources().getColor(R.color.accent));
                del.setPadding(dp(10), dp(8), dp(4), dp(8));
                del.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmRemovePdf(id, name);
                    }
                });
                row.addView(del);
            }
            list.addView(row);
            if (LastActivity.PDF.equals(resumeKind) && resumeId == id) {
                resumeKind = "";
                final View target = row;
                target.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) target.performClick();
                    }
                });
            }
        }
    }

    /** Opens the PDF inside the app. Phones older than Android 5 cannot, so they use another app. */
    private void openPdf(String url, String name) {
        if (url.length() == 0) return;
        if (Build.VERSION.SDK_INT >= 21) {
            Intent i = new Intent(this, PdfViewerActivity.class);
            i.putExtra(PdfViewerActivity.EXTRA_URL, url);
            i.putExtra(PdfViewerActivity.EXTRA_TITLE, name);
            startActivity(i);
        } else {
            Toast.makeText(this, LanguageManager.tr(this, "This Android version can't show PDFs inside the app. ")
                    + "Opening it with another app.", Toast.LENGTH_LONG).show();
            PdfViewerActivity.openElsewhere(this, url);
        }
    }

    // ------------------------------------------------------------ admin: PDFs

    private void pickPdfs() {
        if (uploadingPdf) return;
        JSONArray pdfs = course.optJSONArray("pdfs");
        int have = pdfs == null ? 0 : pdfs.length();
        if (have >= PdfUpload.MAX_PDFS) {
            Toast.makeText(this, LanguageManager.tr(this, "A course can have up to ") + PdfUpload.MAX_PDFS
                    + " PDFs. Remove one first.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("application/pdf");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        if (Build.VERSION.SDK_INT >= 18) {
            i.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        }
        try {
            startActivityForResult(Intent.createChooser(i, "Choose PDF files"), REQ_PDF);
        } catch (Exception e) {
            Toast.makeText(this, LanguageManager.tr(this, "No app found to pick files."), Toast.LENGTH_LONG).show();
        }
    }

    /** Picks the PDF files chosen by the admin and uploads them. */
    private void handlePdfResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_PDF || resultCode != RESULT_OK || data == null) return;

        final java.util.ArrayList<Uri> uris = new java.util.ArrayList<Uri>();
        ClipData clip = data.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                if (clip.getItemAt(i).getUri() != null) uris.add(clip.getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.size() > 0) uploadPdfs(uris);
    }

    private void uploadPdfs(final java.util.ArrayList<Uri> uris) {
        final String token = session.token();
        final int courseId = course.optInt("id");
        uploadingPdf = true;
        btnAddPdf.setEnabled(false);

        new Thread(new Runnable() {
            @Override
            public void run() {
                int done = 0;
                String lastError = "";
                for (int i = 0; i < uris.size(); i++) {
                    final int index = i;
                    final PdfUpload.Info info = PdfUpload.read(getContentResolver(), uris.get(i));
                    String problem = PdfUpload.problem(info);
                    if (problem != null) {
                        lastError = info.name + ": " + problem;
                        continue;
                    }
                    try {
                        final int total = uris.size();
                        JSONObject updated = PdfUpload.upload(CourseActivity.this, token, courseId,
                                uris.get(i), info, new ApiClient.UploadListener() {
                                    private int last = -1;

                                    @Override
                                    public boolean onProgress(long sent, long all) {
                                        final int pct = all > 0 ? (int) (sent * 100 / all) : 0;
                                        if (pct != last) {
                                            last = pct;
                                            runOnUiThread(new Runnable() {
                                                @Override
                                                public void run() {
                                                    btnAddPdf.setText("Uploading " + (index + 1) + " of "
                                                            + total + "... " + pct + "%");
                                                }
                                            });
                                        }
                                        return true;
                                    }
                                });
                        done++;
                        if (updated != null) setCourse(updated);
                    } catch (ApiClient.ApiException e) {
                        lastError = info.name + ": " + e.getMessage();
                        if (e.getMessage() != null && e.getMessage().contains("up to")) break;
                    }
                }
                final int ok = done;
                final String err = lastError;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        uploadingPdf = false;
                        btnAddPdf.setEnabled(true);
                        buildPdfs();
                        if (err.length() > 0) {
                            Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, (ok > 0 ? ok + " added. " : "")
                                    + "Problem - " + err) , Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, ok == 1 ? "PDF added. Students can read it now."
                                    : ok + " PDFs added. Students can read them now.") , Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    /** Takes the newer copy of this course the server sent back. */
    private void setCourse(final JSONObject updated) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                course = updated;
                buildPdfs();
            }
        });
    }

    private void confirmRemovePdf(final int pdfId, String name) {
        new LanguageManager.Builder(this)
                .setMessage("Remove \"" + name + "\" from this course? Students will no longer see it.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        removePdf(pdfId);
                    }
                })
                .show();
    }

    private void removePdf(final int pdfId) {
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    java.util.Map<String, String> f = new java.util.HashMap<String, String>();
                    f.put("id", String.valueOf(pdfId));
                    JSONObject r = ApiClient.post("delete_course_pdf.php", token, f);
                    JSONObject updated = r.optJSONObject("course");
                    if (updated != null) setCourse(updated);
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CourseActivity.this, LanguageManager.tr(CourseActivity.this, e.getMessage()) , Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    // ------------------------------------------------------------------ contact

    private void buildContact(JSONObject c) {
        if (c == null) return;
        LinearLayout list = (LinearLayout) findViewById(R.id.contactList);

        final String phone = c.optString("phone", "");
        final String whatsapp = c.optString("whatsapp", "");
        final String email = c.optString("email", "");
        final String website = c.optString("website", "");
        String note = c.optString("note", "");

        if (phone.length() > 0) {
            addContactRow(list, "Phone", phone, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))));
                }
            });
        }
        if (whatsapp.length() > 0) {
            addContactRow(list, "WhatsApp", whatsapp, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String digits = whatsapp.replaceAll("[^0-9]", "");
                    open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + digits)));
                }
            });
        }
        if (email.length() > 0) {
            addContactRow(list, "Email", email, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    open(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + email)));
                }
            });
        }
        if (website.length() > 0) {
            addContactRow(list, "Website", website, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    open(new Intent(Intent.ACTION_VIEW, Uri.parse(website)));
                }
            });
        }
        if (note.length() > 0) {
            addContactRow(list, "More info", note, null);
        }
        if (list.getChildCount() > 0) {
            findViewById(R.id.contactBox).setVisibility(View.VISIBLE);
        }
    }

    private void addContactRow(LinearLayout list, String label, String value, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, 0);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(12);
        tvLabel.setTextColor(getResources().getColor(R.color.text_muted));
        row.addView(tvLabel);

        TextView tvValue = new TextView(this);
        tvValue.setText(value);
        tvValue.setTextSize(16);
        if (click != null) {
            tvValue.setTextColor(getResources().getColor(R.color.primary));
            tvValue.setPadding(0, dp(2), 0, dp(4));
            tvValue.setOnClickListener(click);
        } else {
            tvValue.setTextColor(getResources().getColor(R.color.text_dark));
        }
        row.addView(tvValue);
        list.addView(row);
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, LanguageManager.tr(this, "No app found to open this."), Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
