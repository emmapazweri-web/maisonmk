package com.maisonmk.emmanuel;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Intent;
import android.content.res.Configuration;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Toast;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;

/**
 * Plays one video lesson with its title and caption, a custom loading
 * animation and a playback progress bar (with a lighter "buffered" track).
 */
public class PlayerActivity extends MkActivity {

    public static final String EXTRA_URL = "url";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_CAPTION = "caption";
    public static final String EXTRA_META = "meta";
    // Optional: a lesson from the Videos list can be liked and commented on while watching.
    public static final String EXTRA_VIDEO_ID = "video_id";
    public static final String EXTRA_LIKED = "liked";
    public static final String EXTRA_LIKES = "likes";
    public static final String EXTRA_COMMENTS = "comments";
    /** Optional: the course this video belongs to; watching 80% of it marks it done in the course. */
    public static final String EXTRA_COURSE_ID = "course_id";
    /** Optional: size of the video file in bytes (to check the free space before saving it offline). */
    public static final String EXTRA_SIZE = "size";

    private static final float WATCHED_FRACTION = 0.8f;
    private int courseId = 0;
    private boolean watchedMarked = false;

    private static final int SEEK_MAX = 1000;
    private static final long HIDE_DELAY = 3000;

    private FrameLayout videoFrame;
    private VideoView videoView;
    private LoadingView loading;
    private View topBar;
    private View bottomBar;
    private View errorBox;
    private View infoPanel;
    private PlayPauseView btnPlay;
    private SeekBar seek;
    private TextView tvCurrent;
    private TextView tvTotal;

    // like / comment
    private int videoId = 0;
    private boolean liked = false;
    private boolean likeBusy = false;
    private int likes = 0;
    private int commentCount = 0;
    private String videoTitle = "";
    private boolean sideAllowed = false;
    private Session session;
    private View actionBar, actionDivider, sideActions;
    private ActionIconView ivHeart, ivComment, sHeart, sComment;
    private TextView tvLikeCount, tvCommentCount, sLikeCount, sCommentCount;

    private final Handler handler = new Handler();
    private Uri uri;
    private boolean prepared = false;
    private boolean firstStart = true;
    private boolean completed = false;
    private boolean userSeeking = false;
    private boolean controlsVisible = true;
    private int resumePos = 0;
    private String videoKey = "";
    private int saveTicks = 0;
    private int lastPos = -1;
    private int stalledTicks = 0;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            handler.postDelayed(this, 250);
        }
    };

    private final Runnable hider = new Runnable() {
        @Override
        public void run() {
            if (prepared && videoView.isPlaying() && !userSeeking) {
                setControlsVisible(false);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_player);

        String url = getIntent().getStringExtra(EXTRA_URL);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String caption = getIntent().getStringExtra(EXTRA_CAPTION);
        String meta = getIntent().getStringExtra(EXTRA_META);
        courseId = getIntent().getIntExtra(EXTRA_COURSE_ID, 0);
        addBookmarkButton();
        if (url == null || url.length() == 0) {
            finish();
            return;
        }
        uri = Uri.parse(url);
        videoKey = url;
        videoTitle = title == null ? "" : title;
        resumePos = Resume.video(this, url);      // continue where the student stopped last time
        if (resumePos > 0) {
            Toast.makeText(this, LanguageManager.tr(this, "Continuing from ") + Resume.clock(resumePos), Toast.LENGTH_SHORT).show();
        }
        // A lesson saved for offline use plays from the phone (no data used, no buffering).
        if (Downloads.allowed(this) && Downloads.hasVideo(this, url)) {
            uri = Uri.fromFile(Downloads.fileFor(this, Downloads.KIND_VIDEO, url));
        }

        videoFrame = (FrameLayout) findViewById(R.id.videoFrame);
        videoView = (VideoView) findViewById(R.id.videoView);
        loading = (LoadingView) findViewById(R.id.loading);
        topBar = findViewById(R.id.topBar);
        bottomBar = findViewById(R.id.bottomBar);
        errorBox = findViewById(R.id.errorBox);
        infoPanel = findViewById(R.id.infoPanel);
        btnPlay = (PlayPauseView) findViewById(R.id.btnPlay);
        seek = (SeekBar) findViewById(R.id.seek);
        tvCurrent = (TextView) findViewById(R.id.tvCurrent);
        tvTotal = (TextView) findViewById(R.id.tvTotal);
        Button btnRetry = (Button) findViewById(R.id.btnRetry);

        loading.setOnDark(true);
        btnPlay.setColors(0xFFB8222F, 0xFFFFFFFF);

        ((TextView) findViewById(R.id.tvBarTitle)).setText(title == null ? "" : title);
        ((TextView) findViewById(R.id.tvTitle)).setText(title == null ? "" : title);
        TextView tvMeta = (TextView) findViewById(R.id.tvMeta);
        tvMeta.setText(meta == null ? "" : meta);
        tvMeta.setVisibility(meta == null || meta.length() == 0 ? View.GONE : View.VISIBLE);
        TextView tvCaption = (TextView) findViewById(R.id.tvCaption);
        if (caption == null || caption.length() == 0) {
            tvCaption.setText("No description for this video.");
            tvCaption.setTextColor(getResources().getColor(R.color.text_muted));
        } else {
            tvCaption.setText(caption);
        }

        setupActions(title);
        addDownloadButton(url, title, caption);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        videoFrame.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (errorBox.getVisibility() == View.VISIBLE) return;
                if (controlsVisible) {
                    setControlsVisible(false);
                } else {
                    setControlsVisible(true);
                    scheduleHide();
                }
            }
        });

        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                togglePlay();
            }
        });

        btnRetry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startPlayback();
            }
        });

        seek.setMax(SEEK_MAX);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && prepared) {
                    long d = videoView.getDuration();
                    tvCurrent.setText(format((int) (d * progress / SEEK_MAX)));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                userSeeking = true;
                handler.removeCallbacks(hider);
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                userSeeking = false;
                if (prepared) {
                    long d = videoView.getDuration();
                    videoView.seekTo((int) (d * bar.getProgress() / SEEK_MAX));
                    completed = false;
                }
                scheduleHide();
            }
        });

        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                prepared = true;
                completed = false;
                tvTotal.setText(format(videoView.getDuration()));
                mp.setOnInfoListener(new MediaPlayer.OnInfoListener() {
                    @Override
                    public boolean onInfo(MediaPlayer m, int what, int extra) {
                        if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
                            loading.setVisibility(View.VISIBLE);
                        } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END
                                || what == 3 /* first frame rendered */) {
                            loading.setVisibility(View.GONE);
                        }
                        return false;
                    }
                });
                if (resumePos > 0) {
                    videoView.seekTo(resumePos);
                }
                if (firstStart) {
                    firstStart = false;
                    videoView.start();
                    btnPlay.setPlaying(true);
                    scheduleHide();
                } else {
                    // Came back to the screen: stay paused until the student taps play.
                    loading.setVisibility(View.GONE);
                    btnPlay.setPlaying(false);
                    setControlsVisible(true);
                }
            }
        });

        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override
            public void onCompletion(MediaPlayer mp) {
                completed = true;
                markWatched();
                resumePos = 0;
                Resume.clearVideo(PlayerActivity.this, videoKey);
                btnPlay.setPlaying(false);
                seek.setProgress(SEEK_MAX);
                loading.setVisibility(View.GONE);
                handler.removeCallbacks(hider);
                setControlsVisible(true);
            }
        });

        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer mp, int what, int extra) {
                showError();
                return true; // we show our own message instead of the system dialog
            }
        });

        applyOrientation();
        startPlayback();
    }

    private void startPlayback() {
        prepared = false;
        firstStart = true;
        completed = false;
        lastPos = -1;
        stalledTicks = 0;
        errorBox.setVisibility(View.GONE);
        loading.setVisibility(View.VISIBLE);
        btnPlay.setPlaying(false);
        setControlsVisible(true);
        videoView.setVideoURI(uri);
    }

    private void showError() {
        prepared = false;
        loading.setVisibility(View.GONE);
        errorBox.setVisibility(View.VISIBLE);
        setControlsVisible(false);
    }

    private void togglePlay() {
        if (!prepared) return;
        if (videoView.isPlaying()) {
            videoView.pause();
            btnPlay.setPlaying(false);
            handler.removeCallbacks(hider);
            setControlsVisible(true);
        } else {
            if (completed) {
                videoView.seekTo(0);
                completed = false;
            }
            videoView.start();
            btnPlay.setPlaying(true);
            scheduleHide();
        }
    }

    /**
     * YouTube-style download button in the top bar. The video itself always plays online (streamed);
     * this button only saves a private copy INSIDE the app for watching without internet.
     * The copy lives in the app's own storage, so it never appears in the phone's gallery or file manager.
     */
    private void addDownloadButton(String url, String title, String caption) {
        if (!OfflineSave.isDirectVideo(url)) return;          // web links (YouTube...) cannot be stored
        View bar = findViewById(R.id.topBar);
        if (!(bar instanceof android.widget.LinearLayout)) return;
        float d = getResources().getDisplayMetrics().density;
        DownloadIconView icon = new DownloadIconView(this);
        android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams((int) (34 * d), (int) (34 * d));
        lp.leftMargin = (int) (6 * d);
        icon.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
        // placed just before the bookmark button, so the bar reads: back, title, download, bookmark
        int at = Math.max(0, ((android.widget.LinearLayout) bar).getChildCount() - 1);
        ((android.widget.LinearLayout) bar).addView(icon, at, lp);
        OfflineSave.bindIcon(this, icon, Downloads.KIND_VIDEO, url, title == null ? "Video" : title,
                caption, getIntent().getLongExtra(EXTRA_SIZE, 0));
    }

    /** A "save this moment" button in the top bar. */
    private void addBookmarkButton() {
        View bar = findViewById(R.id.topBar);
        if (!(bar instanceof android.widget.LinearLayout)) return;
        TextView bm = new TextView(this);
        bm.setText("\uD83D\uDD16");
        bm.setTextSize(20);
        bm.setTextColor(0xFFFFFFFF);
        bm.setPadding((int) (10 * getResources().getDisplayMetrics().density), 0,
                (int) (6 * getResources().getDisplayMetrics().density), 0);
        bm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!prepared) return;
                final int pos = videoView.getCurrentPosition();
                if (videoView.isPlaying()) {
                    videoView.pause();
                    btnPlay.setPlaying(false);
                }
                Notes.prompt(PlayerActivity.this, "Save " + Resume.clock(pos), "", new Notes.OnText() {
                    @Override
                    public void done(String text) {
                        Notes.add(PlayerActivity.this, Notes.VIDEO,
                                videoTitle.length() > 0 ? videoTitle : "Video", videoKey, courseId, 0, pos, text);
                        Toast.makeText(PlayerActivity.this, LanguageManager.tr(PlayerActivity.this, "Saved ") + Resume.clock(pos) + " to My notes",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        ((android.widget.LinearLayout) bar).addView(bm);
    }

    /** The student watched most of the lesson: only now does it count as done in the course. */
    private void markWatched() {
        if (watchedMarked || courseId <= 0) return;
        watchedMarked = true;
        Session session = new Session(this);
        session.setItemDone("c" + courseId, "v");
        ProgressSync.push(session, courseId, "v");
    }

    /** Moves the progress bar, the buffered track and the clock; shows the spinner if playback stalls. */
    private void updateProgress() {
        if (!prepared || userSeeking) return;
        int duration = videoView.getDuration();
        if (duration <= 0) return;
        int pos = videoView.getCurrentPosition();

        seek.setProgress((int) ((long) pos * SEEK_MAX / duration));
        seek.setSecondaryProgress(videoView.getBufferPercentage() * SEEK_MAX / 100);
        tvCurrent.setText(format(pos));

        // Keep the place every few seconds, so even a crash or a swiped-away app loses almost nothing.
        if (videoView.isPlaying() && ++saveTicks >= 20) {
            saveTicks = 0;
            Resume.saveVideo(this, videoKey, pos, duration);
        }
        if (pos >= duration * WATCHED_FRACTION) markWatched();

        if (videoView.isPlaying()) {
            if (pos > 0 && pos != lastPos) {
                stalledTicks = 0;
                loading.setVisibility(View.GONE);
            } else if (++stalledTicks >= 3) {
                loading.setVisibility(View.VISIBLE);
            }
        }
        lastPos = pos;
    }

    private void scheduleHide() {
        handler.removeCallbacks(hider);
        handler.postDelayed(hider, HIDE_DELAY);
    }

    private void setControlsVisible(boolean show) {
        controlsVisible = show;
        if (show) {
            fadeIn(topBar);
            fadeIn(bottomBar);
            if (sideAllowed) fadeIn(sideActions);
        } else {
            fadeOut(topBar);
            fadeOut(bottomBar);
            if (sideAllowed) fadeOut(sideActions);
        }
    }

    private void fadeIn(View v) {
        v.animate().cancel();
        v.animate().setListener(null);
        if (v.getVisibility() != View.VISIBLE) {
            v.setAlpha(0f);
            v.setVisibility(View.VISIBLE);
        }
        v.animate().alpha(1f).setDuration(180);
    }

    private void fadeOut(final View v) {
        v.animate().cancel();
        v.animate().setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (v.getAlpha() == 0f) v.setVisibility(View.GONE);
            }
        });
        v.animate().alpha(0f).setDuration(180);
    }

    // ------------------------------------------------------------ like and comment

    private void setupActions(String title) {
        actionBar = findViewById(R.id.actionBar);
        actionDivider = findViewById(R.id.actionDivider);
        sideActions = findViewById(R.id.sideActions);
        videoId = getIntent().getIntExtra(EXTRA_VIDEO_ID, 0);
        videoTitle = title == null ? "" : title;
        if (videoId <= 0) return;           // not a lesson from the list: no like / comment

        session = new Session(this);
        liked = getIntent().getBooleanExtra(EXTRA_LIKED, false);
        likes = getIntent().getIntExtra(EXTRA_LIKES, 0);
        commentCount = getIntent().getIntExtra(EXTRA_COMMENTS, 0);

        ivHeart = (ActionIconView) findViewById(R.id.ivHeart);
        ivComment = (ActionIconView) findViewById(R.id.ivComment);
        sHeart = (ActionIconView) findViewById(R.id.sHeart);
        sComment = (ActionIconView) findViewById(R.id.sComment);
        tvLikeCount = (TextView) findViewById(R.id.tvLikeCount);
        tvCommentCount = (TextView) findViewById(R.id.tvCommentCount);
        sLikeCount = (TextView) findViewById(R.id.sLikeCount);
        sCommentCount = (TextView) findViewById(R.id.sCommentCount);
        ivComment.setKind(ActionIconView.COMMENT);
        sComment.setKind(ActionIconView.COMMENT);
        sComment.setIdleColor(0xFFFFFFFF);
        sHeart.setIdleColor(0xFFFFFFFF);

        View.OnClickListener like = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleLike();
            }
        };
        View.OnClickListener comment = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(PlayerActivity.this, CommentsActivity.class);
                i.putExtra(CommentsActivity.EXTRA_VIDEO_ID, videoId);
                i.putExtra(CommentsActivity.EXTRA_TITLE, videoTitle);
                startActivity(i);
            }
        };
        findViewById(R.id.btnLike).setOnClickListener(like);
        findViewById(R.id.sBtnLike).setOnClickListener(like);
        findViewById(R.id.btnComment).setOnClickListener(comment);
        findViewById(R.id.sBtnComment).setOnClickListener(comment);
        bindActions(false);
    }

    /** Portrait shows the buttons under the video, landscape floats them on its right side. */
    private void showActions(boolean portrait) {
        if (videoId <= 0 || actionBar == null) return;
        actionBar.setVisibility(portrait ? View.VISIBLE : View.GONE);
        actionDivider.setVisibility(portrait ? View.VISIBLE : View.GONE);
        sideAllowed = !portrait;
        if (portrait) {
            sideActions.setVisibility(View.GONE);
        } else {
            sideActions.setAlpha(1f);
            sideActions.setVisibility(controlsVisible ? View.VISIBLE : View.GONE);
        }
    }

    private void bindActions(boolean animateHeart) {
        if (videoId <= 0 || tvLikeCount == null) return;
        String likeText = likes > 0 ? String.valueOf(likes) : (liked ? "Liked" : "Like");
        tvLikeCount.setText(likeText);
        tvLikeCount.setTextColor(getResources().getColor(liked ? R.color.accent : R.color.text_dark));
        findViewById(R.id.btnLike).setBackgroundResource(liked ? R.drawable.bg_pill_liked : R.drawable.bg_pill_action);
        ivHeart.setActive(liked);
        sHeart.setActive(liked);
        sLikeCount.setText(String.valueOf(likes));
        tvCommentCount.setText(commentCount > 0 ? String.valueOf(commentCount) : "Comment");
        sCommentCount.setText(String.valueOf(commentCount));
        if (animateHeart) {
            Anim.pop(ivHeart, 0);
            Anim.pop(sHeart, 0);
        }
    }

    /** Like or unlike: shown at once, then confirmed by the server (or undone if it fails). */
    private void toggleLike() {
        if (likeBusy || videoId <= 0) return;
        likeBusy = true;
        final boolean oldLiked = liked;
        final int oldLikes = likes;
        liked = !liked;
        likes = Math.max(0, likes + (liked ? 1 : -1));
        bindActions(liked);

        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("video_id", String.valueOf(videoId));
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONObject res = null;
                String error = null;
                try {
                    res = ApiClient.post("video_like.php", token, fields);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final JSONObject r = res;
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        likeBusy = false;
                        if (isFinishing()) return;
                        if (r != null) {
                            liked = r.optBoolean("liked", liked);
                            likes = r.optInt("likes", likes);
                        } else {
                            liked = oldLiked;
                            likes = oldLikes;
                            Toast.makeText(PlayerActivity.this, LanguageManager.tr(PlayerActivity.this, err) , Toast.LENGTH_LONG).show();
                        }
                        bindActions(false);
                    }
                });
            }
        }).start();
    }

    /** Fresh like and comment numbers (also after coming back from the comments screen). */
    private void refreshCounts() {
        if (videoId <= 0 || session == null) return;
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("video_comments.php?video_id=" + videoId, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing() || likeBusy) return;
                            liked = r.optBoolean("liked", liked);
                            likes = r.optInt("likes", likes);
                            org.json.JSONArray arr = r.optJSONArray("comments");
                            if (arr != null) commentCount = arr.length();
                            bindActions(false);
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /** Portrait: video on top, title and caption below. Landscape: full screen video. */
    private void applyOrientation() {
        boolean land = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) videoFrame.getLayoutParams();
        if (land) {
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            infoPanel.setVisibility(View.GONE);
            showActions(false);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        } else {
            int width = getResources().getDisplayMetrics().widthPixels;
            lp.height = width * 9 / 16;
            infoPanel.setVisibility(View.VISIBLE);
            showActions(true);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        videoFrame.setLayoutParams(lp);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyOrientation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
        refreshCounts();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        handler.removeCallbacks(hider);
        if (prepared) {
            int pos = videoView.getCurrentPosition();
            if (pos > 0) resumePos = pos;
            if (!completed) Resume.saveVideo(this, videoKey, pos, videoView.getDuration());
            if (videoView.isPlaying()) videoView.pause();
            btnPlay.setPlaying(false);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (videoView != null) videoView.stopPlayback();
        super.onDestroy();
    }

    private static String format(int ms) {
        int total = ms / 1000;
        int h = total / 3600;
        int m = (total % 3600) / 60;
        int s = total % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%d:%02d", m, s);
    }
}
