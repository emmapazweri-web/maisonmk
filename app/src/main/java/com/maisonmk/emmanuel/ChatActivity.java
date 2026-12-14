package com.maisonmk.emmanuel;

import android.Manifest;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

/** One conversation: text messages and voice messages, refreshed every few seconds. */
public class ChatActivity extends MkActivity {

    public static final String EXTRA_PEER_ID = "peer_id";
    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_USERNAME = "username";
    public static final String EXTRA_PHOTO = "photo";

    private static final int POLL_MS = 3000;
    private static final int REQ_AUDIO = 77;
    private static final int REQ_IMAGE = 78;
    private static final int MAX_VOICE_MS = 180000;   // 3 minutes
    private static final int MIN_VOICE_MS = 700;

    // States of the voice bar
    private static final int REC_IDLE = 0;        // normal bar (type a message)
    private static final int REC_RECORDING = 1;
    private static final int REC_READY = 2;       // recorded but not sent (the upload failed)
    private static final int REC_SENDING = 3;

    /** The views of one voice message, so playback can update them. */
    private static class VoiceHolder {
        int id;
        int durationMs;
        PlayPauseView btn;
        VoiceBarView bar;
        TextView tvTime;
    }

    private Session session;
    private final Handler handler = new Handler();

    private int peerId;
    private String peerName;
    private String peerUsername;
    private String peerPhoto;

    private ScrollView scroll;
    private LinearLayout msgList;
    private View loadingBox;
    private View messageBox;
    private TextView tvMessage;
    private TextView tvEmpty;
    private TextView tvPeerName;
    private TextView tvPeerUser;
    private ImageView ivPeer;
    private EditText etMessage;
    private ChatIconView btnMic;
    private ChatIconView btnSend;
    private ChatIconView btnAttach;
    private View normalBar;
    private View recordBar;
    private View recDot;
    private TextView tvRecStatus;
    private ChatIconView btnRecCancel;
    private ChatIconView btnRecSend;

    // messages on screen
    private final HashSet<Integer> shown = new HashSet<Integer>();
    private final HashMap<Integer, View> rowViews = new HashMap<Integer, View>();
    private final HashMap<Integer, TextView> seenViews = new HashMap<Integer, TextView>();
    private final HashMap<Integer, VoiceHolder> voices = new HashMap<Integer, VoiceHolder>();
    private int lastId = 0;
    private int readUpto = 0;
    private int lastDay = -1;

    // loading
    private boolean initialLoaded = false;
    private boolean fetching = false;
    private boolean refetch = false;
    private boolean sendingText = false;

    // voice playback
    private MediaPlayer player;
    private int playingId = -1;
    private int wantedId = -1;
    private final HashSet<Integer> downloading = new HashSet<Integer>();

    // voice recording
    private MediaRecorder recorder;
    private File recFile;
    private long recStart;
    private int recState = REC_IDLE;
    private File pendingFile;
    private int pendingMs;
    private String sendingLabel = "Sending voice message...";

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (initialLoaded) fetch(false);
            handler.postDelayed(this, POLL_MS);
        }
    };

    private final Runnable playTick = new Runnable() {
        @Override
        public void run() {
            if (player == null) return;
            VoiceHolder h = voices.get(playingId);
            if (h != null) {
                try {
                    int pos = player.getCurrentPosition();
                    int dur = player.getDuration();
                    if (dur <= 0) dur = h.durationMs;
                    h.bar.setProgress(dur > 0 ? pos / (float) dur : 0f);
                    h.tvTime.setText(ChatUtil.duration(pos));
                } catch (Exception ignored) {
                }
            }
            handler.postDelayed(this, 150);
        }
    };

    private final Runnable recTick = new Runnable() {
        @Override
        public void run() {
            if (recState != REC_RECORDING) return;
            long ms = SystemClock.elapsedRealtime() - recStart;
            tvRecStatus.setText("Recording   " + ChatUtil.duration(ms));
            recDot.setVisibility((ms / 500) % 2 == 0 ? View.VISIBLE : View.INVISIBLE);
            handler.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        peerId = getIntent().getIntExtra(EXTRA_PEER_ID, 0);
        peerName = getIntent().getStringExtra(EXTRA_NAME);
        peerUsername = getIntent().getStringExtra(EXTRA_USERNAME);
        peerPhoto = getIntent().getStringExtra(EXTRA_PHOTO);
        if (peerName == null) peerName = "";
        if (peerUsername == null) peerUsername = "";
        if (peerPhoto == null) peerPhoto = "";
        if (!session.isLoggedIn() || peerId <= 0) {
            finish();
            return;
        }
        setContentView(R.layout.activity_chat);

        scroll = (ScrollView) findViewById(R.id.scroll);
        msgList = (LinearLayout) findViewById(R.id.msgList);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        tvMessage = (TextView) findViewById(R.id.tvMessage);
        tvEmpty = (TextView) findViewById(R.id.tvEmpty);
        tvPeerName = (TextView) findViewById(R.id.tvPeerName);
        tvPeerUser = (TextView) findViewById(R.id.tvPeerUser);
        ivPeer = (ImageView) findViewById(R.id.ivPeer);
        etMessage = (EditText) findViewById(R.id.etMessage);
        btnMic = (ChatIconView) findViewById(R.id.btnMic);
        btnSend = (ChatIconView) findViewById(R.id.btnSend);
        btnAttach = (ChatIconView) findViewById(R.id.btnAttach);
        normalBar = findViewById(R.id.normalBar);
        recordBar = findViewById(R.id.recordBar);
        recDot = findViewById(R.id.recDot);
        tvRecStatus = (TextView) findViewById(R.id.tvRecStatus);
        btnRecCancel = (ChatIconView) findViewById(R.id.btnRecCancel);
        btnRecSend = (ChatIconView) findViewById(R.id.btnRecSend);

        btnMic.setIcon(ChatIconView.MIC);
        btnSend.setIcon(ChatIconView.SEND);
        btnAttach.setIcon(ChatIconView.IMAGE);
        btnAttach.setColor(0xFF5D6478);
        btnRecCancel.setIcon(ChatIconView.CLOSE);
        btnRecCancel.setColor(0xFF5D6478);
        btnRecSend.setIcon(ChatIconView.SEND);

        bindPeer();
        tvEmpty.setText("No messages yet.\nSay hello to " + (peerUsername.length() > 0 ? "@" + peerUsername : peerName) + "!");

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnRetry).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fetch(true);
            }
        });
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendText();
            }
        });
        btnAttach.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        });
        btnMic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onMicTap();
            }
        });
        btnRecCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelVoice();
            }
        });
        btnRecSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (recState == REC_RECORDING) {
                    finishRecording(true);
                } else if (recState == REC_READY) {
                    uploadVoice();
                }
            }
        });
        etMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateSendOrMic();
            }
        });
        updateSendOrMic();
        setRecState(REC_IDLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (scroll == null) return;
        handler.removeCallbacks(pollTask);
        if (!initialLoaded) {
            fetch(true);
        } else {
            fetch(false);
        }
        handler.postDelayed(pollTask, POLL_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(pollTask);
        if (scroll == null) return;
        stopPlayback();
        if (recState == REC_RECORDING) {
            // The microphone must not stay on in the background.
            finishRecording(false);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (recorder != null) {
            try {
                recorder.release();
            } catch (Exception ignored) {
            }
            recorder = null;
        }
        if (player != null) {
            try {
                player.release();
            } catch (Exception ignored) {
            }
            player = null;
        }
    }

    // ---------- header ----------

    private void bindPeer() {
        tvPeerName.setText(peerName);
        tvPeerUser.setText(peerUsername.length() > 0 ? "@" + peerUsername : "");
        Bitmap placeholder = ImageUtil.initials(peerName, dp(84));
        if (peerPhoto.length() > 0) {
            ImageLoader.loadCircle(this, ivPeer, peerPhoto, 140, placeholder);
        } else {
            ivPeer.setImageBitmap(placeholder);
        }
    }

    // ---------- loading and polling ----------

    /** initial = true: load the latest messages. false: only what is new since the last one. */
    private void fetch(final boolean initial) {
        if (fetching) {
            if (!initial) refetch = true;
            return;
        }
        fetching = true;
        if (initial && !initialLoaded) {
            loadingBox.setVisibility(View.VISIBLE);
            messageBox.setVisibility(View.GONE);
            scroll.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.GONE);
        }
        final int after = initial ? 0 : lastId;
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get(
                            "chat_messages.php?with=" + peerId + "&after=" + after, token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            fetching = false;
                            if (isFinishing()) return;
                            onFetched(r, initial);
                            if (refetch) {
                                refetch = false;
                                fetch(false);
                            }
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            fetching = false;
                            if (isFinishing()) return;
                            if (e.code == 401) {
                                Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, "Session expired. Please log in again."), Toast.LENGTH_LONG).show();
                                finish();
                            } else if (!initialLoaded) {
                                loadingBox.setVisibility(View.GONE);
                                messageBox.setVisibility(View.VISIBLE);
                                tvMessage.setText(e.getMessage());
                            }
                            // while polling, a failed try is ignored: the next one will work
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            fetching = false;
                            if (isFinishing()) return;
                            if (!initialLoaded) {
                                loadingBox.setVisibility(View.GONE);
                                messageBox.setVisibility(View.VISIBLE);
                                tvMessage.setText("Unexpected reply from the server.");
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void onFetched(JSONObject r, boolean initial) {
        JSONObject peer = r.optJSONObject("peer");
        if (peer != null) {
            String n = peer.optString("name", peerName);
            String u = peer.optString("username", peerUsername);
            String p = peer.optString("photo_url", peerPhoto);
            if (!n.equals(peerName) || !u.equals(peerUsername) || !p.equals(peerPhoto)) {
                peerName = n;
                peerUsername = u;
                peerPhoto = p;
                bindPeer();
            }
        }
        readUpto = r.optInt("read_upto", readUpto);

        if (!initialLoaded) {
            initialLoaded = true;
            loadingBox.setVisibility(View.GONE);
            messageBox.setVisibility(View.GONE);
            scroll.setVisibility(View.VISIBLE);
        }
        appendMessages(r.optJSONArray("messages"), initial || forceScrollNext);
        forceScrollNext = false;
        updateSeen();
        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean isNearBottom() {
        return scroll.getScrollY() + scroll.getHeight() >= msgList.getHeight() - dp(120);
    }

    private void scrollToBottom() {
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.scrollTo(0, msgList.getBottom());
            }
        });
    }

    private void appendMessages(JSONArray arr, boolean forceScroll) {
        if (arr == null) return;
        boolean wasNearBottom = isNearBottom();
        boolean added = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject m = arr.optJSONObject(i);
            if (m == null) continue;
            int id = m.optInt("id");
            if (id > lastId) lastId = id;
            if (shown.contains(id)) continue;
            shown.add(id);

            long ts = m.optLong("ts", 0);
            int day = ChatUtil.dayKeyOf(ts);
            if (day != lastDay) {
                lastDay = day;
                msgList.addView(buildDayLabel(ChatUtil.dayLabel(ts)));
            }
            View row = buildMessage(m);
            rowViews.put(id, row);
            msgList.addView(row);
            added = true;
        }
        if (added) {
            tvEmpty.setVisibility(View.GONE);
            if (forceScroll || wasNearBottom) scrollToBottom();
        }
    }

    /** Only the newest of my messages that the friend has read says "Seen". */
    private void updateSeen() {
        for (Iterator<java.util.Map.Entry<Integer, TextView>> it = seenViews.entrySet().iterator(); it.hasNext(); ) {
            java.util.Map.Entry<Integer, TextView> e = it.next();
            e.getValue().setVisibility(e.getKey().intValue() == readUpto ? View.VISIBLE : View.GONE);
        }
    }

    // ---------- building the bubbles ----------

    private View buildDayLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTextColor(getResources().getColor(R.color.text_muted));
        tv.setBackgroundResource(R.drawable.bg_date_pill);
        tv.setPadding(dp(12), dp(3), dp(12), dp(3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private View buildMessage(JSONObject m) {
        final int id = m.optInt("id");
        final boolean mine = m.optBoolean("mine", false);
        boolean voice = "voice".equals(m.optString("kind"));
        final String[] photo = voice ? null : ChatUtil.parseImage(m.optString("text", ""));
        long ts = m.optLong("ts", 0);

        int maxBubble = (int) (getResources().getDisplayMetrics().widthPixels * 0.78f);
        int textColor = mine ? 0xFFFFFFFF : getResources().getColor(R.color.text_dark);
        int mutedColor = mine ? 0xFFC8D0EC : getResources().getColor(R.color.text_muted);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(6);
        row.setLayoutParams(rowLp);

        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        bubble.setBackgroundResource(mine ? R.drawable.bg_bubble_me : R.drawable.bg_bubble_them);
        if (photo != null) {
            bubble.setPadding(dp(4), dp(4), dp(4), dp(4));
        } else {
            bubble.setPadding(dp(14), dp(9), dp(14), dp(7));
        }
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bl.gravity = mine ? Gravity.RIGHT : Gravity.LEFT;
        bubble.setLayoutParams(bl);

        if (photo != null) {
            addPhoto(bubble, photo, maxBubble, id, mine);
        } else if (voice) {
            int width = Math.min(dp(250), maxBubble - dp(28));
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setLayoutParams(new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT));

            final VoiceHolder h = new VoiceHolder();
            h.id = id;
            h.durationMs = m.optInt("duration_ms", 0);

            h.btn = new PlayPauseView(this);
            h.btn.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
            if (mine) {
                h.btn.setColors(0xFFFFFFFF, getResources().getColor(R.color.primary));
            } else {
                h.btn.setColors(getResources().getColor(R.color.primary), 0xFFFFFFFF);
            }
            line.addView(h.btn);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            colLp.leftMargin = dp(10);
            col.setLayoutParams(colLp);

            h.bar = new VoiceBarView(this);
            h.bar.setSeed(id);
            h.bar.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(28)));
            if (mine) {
                h.bar.setColors(0x55FFFFFF, 0xFFFFFFFF);
            } else {
                h.bar.setColors(0xFFD5DCEC, getResources().getColor(R.color.primary));
            }
            col.addView(h.bar);

            h.tvTime = new TextView(this);
            h.tvTime.setText(ChatUtil.duration(h.durationMs));
            h.tvTime.setTextSize(12);
            h.tvTime.setTextColor(mutedColor);
            h.tvTime.setTypeface(Typeface.DEFAULT_BOLD);
            h.tvTime.setPadding(0, dp(2), 0, 0);
            col.addView(h.tvTime);
            line.addView(col);
            bubble.addView(line);

            voices.put(id, h);
            h.btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleVoice(h);
                }
            });
        } else {
            TextView tv = new TextView(this);
            tv.setText(m.optString("text", ""));
            tv.setTextSize(15);
            tv.setTextColor(textColor);
            tv.setMaxWidth(maxBubble - dp(24));
            bubble.addView(tv);
        }

        TextView tvTime = new TextView(this);
        tvTime.setText(ChatUtil.clock(ts));
        tvTime.setTextSize(11);
        tvTime.setTextColor(mutedColor);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.gravity = Gravity.RIGHT;
        tl.topMargin = dp(2);
        if (photo != null) {
            tl.rightMargin = dp(8);
            tl.bottomMargin = dp(2);
        }
        tvTime.setLayoutParams(tl);
        bubble.addView(tvTime);
        row.addView(bubble);

        if (mine) {
            bubble.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmDelete(id);
                    return true;
                }
            });
            TextView seen = new TextView(this);
            seen.setText("Seen");
            seen.setTextSize(11);
            seen.setTextColor(getResources().getColor(R.color.text_muted));
            seen.setVisibility(View.GONE);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sl.gravity = Gravity.RIGHT;
            sl.topMargin = dp(2);
            sl.rightMargin = dp(4);
            seen.setLayoutParams(sl);
            row.addView(seen);
            seenViews.put(id, seen);
        }
        return row;
    }

    // ---------- sending text ----------

    private void updateSendOrMic() {
        boolean hasText = etMessage.getText().toString().trim().length() > 0;
        btnSend.setVisibility(hasText ? View.VISIBLE : View.GONE);
        btnMic.setVisibility(hasText ? View.GONE : View.VISIBLE);
    }

    private void sendText() {
        if (sendingText) return;
        final String text = etMessage.getText().toString().trim();
        if (text.length() == 0) return;
        sendingText = true;
        etMessage.setText("");      // feels instant; the text comes back if sending fails

        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("to_id", String.valueOf(peerId));
        fields.put("kind", "text");
        fields.put("body", text);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("chat_send.php", token, fields);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        sendingText = false;
                        if (isFinishing()) return;
                        if (err != null) {
                            if (etMessage.getText().toString().length() == 0) etMessage.setText(text);
                            Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, err) , Toast.LENGTH_LONG).show();
                            return;
                        }
                        // Fetch right away: the server returns everything new, in the right order.
                        fetchNowForced();
                    }
                });
            }
        }).start();
    }

    private boolean forceScrollNext = false;

    private void fetchNowForced() {
        forceScrollNext = true;
        fetch(false);
    }

    // ---------- delete my message ----------

    private void confirmDelete(final int id) {
        new LanguageManager.Builder(this)
                .setMessage("Delete this message for everyone?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        deleteMessage(id);
                    }
                })
                .show();
    }

    private void deleteMessage(final int id) {
        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("id", String.valueOf(id));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.post("chat_delete.php", token, fields);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (err != null) {
                            Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, err) , Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (playingId == id) stopPlayback();
                        new File(ChatUtil.voiceDir(ChatActivity.this), id + ".m4a").delete();
                        voices.remove(id);
                        seenViews.remove(id);
                        View row = rowViews.remove(id);
                        if (row != null) msgList.removeView(row);
                        tvEmpty.setVisibility(rowViews.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                });
            }
        }).start();
    }

    // ---------- recording a voice message ----------

    private void onMicTap() {
        if (recState != REC_IDLE) return;
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            return;
        }
        startRecording();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_AUDIO) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startRecording();
        } else {
            Toast.makeText(this, LanguageManager.tr(this, "Allow the microphone to send voice messages."), Toast.LENGTH_LONG).show();
        }
    }

    private void startRecording() {
        stopPlayback();
        hideKeyboard();
        recFile = new File(ChatUtil.voiceDir(this), "rec_" + System.currentTimeMillis() + ".m4a");
        MediaRecorder mr = new MediaRecorder();
        try {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC);
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mr.setAudioChannels(1);
            mr.setAudioSamplingRate(44100);
            mr.setAudioEncodingBitRate(64000);
            mr.setMaxDuration(MAX_VOICE_MS);
            mr.setOutputFile(recFile.getAbsolutePath());
            mr.setOnInfoListener(new MediaRecorder.OnInfoListener() {
                @Override
                public void onInfo(MediaRecorder r, int what, int extra) {
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, "Maximum length reached: sending your voice message."), Toast.LENGTH_SHORT).show();
                        finishRecording(true);
                    }
                }
            });
            mr.prepare();
            mr.start();
        } catch (Exception e) {
            try {
                mr.release();
            } catch (Exception ignored) {
            }
            recFile.delete();
            Toast.makeText(this, LanguageManager.tr(this, "Can't start the microphone. Is another app using it?"), Toast.LENGTH_LONG).show();
            return;
        }
        recorder = mr;
        recStart = SystemClock.elapsedRealtime();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setRecState(REC_RECORDING);
        handler.post(recTick);
    }

    /** Stops the microphone. send = true: upload it. send = false: throw it away. */
    private void finishRecording(boolean send) {
        if (recState != REC_RECORDING || recorder == null) return;
        handler.removeCallbacks(recTick);
        long elapsed = SystemClock.elapsedRealtime() - recStart;
        boolean ok = true;
        try {
            recorder.stop();
        } catch (RuntimeException e) {
            ok = false;     // stopped too quickly: nothing was recorded
        }
        try {
            recorder.release();
        } catch (Exception ignored) {
        }
        recorder = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (!send) {
            if (recFile != null) recFile.delete();
            setRecState(REC_IDLE);
            return;
        }
        if (!ok || elapsed < MIN_VOICE_MS || recFile == null || recFile.length() < 500) {
            if (recFile != null) recFile.delete();
            setRecState(REC_IDLE);
            Toast.makeText(this, LanguageManager.tr(this, "Too short. Tap the microphone, speak, then tap send."), Toast.LENGTH_LONG).show();
            return;
        }
        pendingFile = recFile;
        pendingMs = (int) Math.min(elapsed, MAX_VOICE_MS);
        uploadVoice();
    }

    private void cancelVoice() {
        if (recState == REC_RECORDING) {
            finishRecording(false);
        } else if (recState == REC_READY) {
            if (pendingFile != null) pendingFile.delete();
            pendingFile = null;
            setRecState(REC_IDLE);
        }
    }

    private void uploadVoice() {
        if (pendingFile == null) {
            setRecState(REC_IDLE);
            return;
        }
        setRecState(REC_SENDING);
        final File file = pendingFile;
        final int ms = pendingMs;
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                int newId = 0;
                try {
                    byte[] bytes = readFile(file);
                    HashMap<String, String> fields = new HashMap<String, String>();
                    fields.put("to_id", String.valueOf(peerId));
                    fields.put("kind", "voice");
                    fields.put("duration_ms", String.valueOf(ms));
                    List<ApiClient.FilePart> parts = new ArrayList<ApiClient.FilePart>();
                    parts.add(new ApiClient.FilePart("voice", "voice.m4a", "audio/mp4", bytes));
                    JSONObject r = ApiClient.postMultipartMixed("chat_send.php", token, fields, parts,
                            null, null, null, null, 0, null);
                    JSONObject msg = r.optJSONObject("message");
                    if (msg != null) newId = msg.optInt("id");
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (IOException e) {
                    error = "Could not read the recording.";
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String err = error;
                final int id = newId;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (err != null) {
                            if (isFinishing()) return;
                            setRecState(REC_READY);
                            Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, err) , Toast.LENGTH_LONG).show();
                            return;
                        }
                        // Keep my own recording on the phone, so playing it needs no download.
                        if (id > 0) {
                            File keep = new File(ChatUtil.voiceDir(ChatActivity.this), id + ".m4a");
                            if (!file.renameTo(keep)) file.delete();
                        } else {
                            file.delete();
                        }
                        pendingFile = null;
                        if (isFinishing()) return;
                        setRecState(REC_IDLE);
                        fetchNowForced();
                    }
                });
            }
        }).start();
    }

    private static byte[] readFile(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private void setRecState(int state) {
        recState = state;
        if (state != REC_SENDING) sendingLabel = "Sending voice message...";
        boolean idle = (state == REC_IDLE);
        normalBar.setVisibility(idle ? View.VISIBLE : View.GONE);
        recordBar.setVisibility(idle ? View.GONE : View.VISIBLE);
        recDot.setVisibility(View.VISIBLE);

        boolean buttons = (state == REC_RECORDING || state == REC_READY);
        btnRecCancel.setVisibility(buttons ? View.VISIBLE : View.GONE);
        btnRecSend.setVisibility(buttons ? View.VISIBLE : View.GONE);

        if (state == REC_RECORDING) {
            tvRecStatus.setText("Recording   0:00");
        } else if (state == REC_SENDING) {
            tvRecStatus.setText(sendingLabel);
        } else if (state == REC_READY) {
            tvRecStatus.setText("Not sent. Tap the arrow to try again.");
        }
    }

    // ---------- playing voice messages ----------

    private void toggleVoice(final VoiceHolder h) {
        if (playingId == h.id && player != null) {
            try {
                if (player.isPlaying()) {
                    player.pause();
                    h.btn.setPlaying(false);
                    handler.removeCallbacks(playTick);
                } else {
                    player.start();
                    h.btn.setPlaying(true);
                    handler.removeCallbacks(playTick);
                    handler.post(playTick);
                }
            } catch (Exception e) {
                stopPlayback();
            }
            return;
        }
        stopPlayback();
        wantedId = h.id;

        final File f = new File(ChatUtil.voiceDir(this), h.id + ".m4a");
        if (f.exists() && f.length() > 0) {
            startPlayback(h, f);
            return;
        }
        if (downloading.contains(h.id)) return;
        downloading.add(h.id);
        h.tvTime.setText("Loading...");

        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                try {
                    ApiClient.downloadToFile("chat_audio.php?id=" + h.id, token, f);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Could not download the voice message.";
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        downloading.remove(h.id);
                        if (isFinishing()) return;
                        h.tvTime.setText(ChatUtil.duration(h.durationMs));
                        if (err != null) {
                            Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, err) , Toast.LENGTH_LONG).show();
                            return;
                        }
                        // Play it only if the person did not tap another voice message meanwhile.
                        if (wantedId == h.id && playingId != h.id) startPlayback(h, f);
                    }
                });
            }
        }).start();
    }

    private void startPlayback(VoiceHolder h, File f) {
        stopPlayback();
        MediaPlayer mp = new MediaPlayer();
        try {
            FileInputStream fis = new FileInputStream(f);
            try {
                mp.setDataSource(fis.getFD());
            } finally {
                fis.close();
            }
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer m) {
                    stopPlayback();
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer m, int what, int extra) {
                    stopPlayback();
                    return true;
                }
            });
            mp.prepare();
            mp.start();
        } catch (Exception e) {
            try {
                mp.release();
            } catch (Exception ignored) {
            }
            f.delete();     // maybe a broken download: it will be downloaded again next time
            Toast.makeText(this, LanguageManager.tr(this, "Can't play this voice message."), Toast.LENGTH_LONG).show();
            return;
        }
        player = mp;
        playingId = h.id;
        h.btn.setPlaying(true);
        handler.removeCallbacks(playTick);
        handler.post(playTick);
    }

    private void stopPlayback() {
        handler.removeCallbacks(playTick);
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            try {
                player.release();
            } catch (Exception ignored) {
            }
            player = null;
        }
        VoiceHolder h = voices.get(playingId);
        if (h != null) {
            h.btn.setPlaying(false);
            h.bar.setProgress(0f);
            h.tvTime.setText(ChatUtil.duration(h.durationMs));
        }
        playingId = -1;
    }


    // ---------- photos ----------

    private void addPhoto(LinearLayout bubble, final String[] photo, int maxBubble,
                          final int id, final boolean mine) {
        int w0 = 0;
        int h0 = 0;
        try {
            w0 = Integer.parseInt(photo[1]);
            h0 = Integer.parseInt(photo[2]);
        } catch (NumberFormatException ignored) {
        }
        float ratio = (w0 > 0 && h0 > 0) ? (float) h0 / w0 : 0.75f;
        ratio = Math.max(0.55f, Math.min(1.35f, ratio));
        int width = Math.min(dp(240), maxBubble - dp(8));
        int height = Math.round(width * ratio);

        RoundedImageView iv = new RoundedImageView(this, 16);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackgroundColor(0xFFDDE3F0);
        iv.setLayoutParams(new LinearLayout.LayoutParams(width, height));
        ImageLoader.load(this, iv, photo[0], 720, null);
        iv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPhoto(photo[0]);
            }
        });
        if (mine) {
            iv.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmDelete(id);
                    return true;
                }
            });
        }
        bubble.addView(iv);
    }

    /** Full-screen picture you can pinch and double-tap. */
    private void showPhoto(final String url) {
        final Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0B0F1A);

        final ZoomImageView zoom = new ZoomImageView(this);
        root.addView(zoom, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final TextView hint = new TextView(this);
        hint.setText("Loading photo...");
        hint.setTextColor(0xFFFFFFFF);
        hint.setTextSize(15);
        root.addView(hint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        TextView close = new TextView(this);
        close.setText("Close \u2715");
        close.setTextColor(0xFFFFFFFF);
        close.setTextSize(15);
        close.setBackgroundResource(R.drawable.bg_pill_dark);
        close.setPadding(dp(16), dp(8), dp(16), dp(8));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.RIGHT);
        clp.topMargin = dp(28);
        clp.rightMargin = dp(16);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        root.addView(close, clp);

        d.setContentView(root);
        d.show();

        final boolean[] gone = new boolean[1];
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                gone[0] = true;
                zoom.setImageDrawable(null);
            }
        });
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap b = ApiClient.downloadBitmapScaled(url, 2048);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (gone[0] || isFinishing()) return;
                        if (b == null) {
                            hint.setText("Can't load this photo.");
                            return;
                        }
                        hint.setVisibility(View.GONE);
                        zoom.setImageBitmap(b);
                    }
                });
            }
        }).start();
    }

    private void pickImage() {
        if (recState != REC_IDLE) return;
        hideKeyboard();
        startActivityForResult(new Intent(this, ImagePickerActivity.class), REQ_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMAGE || resultCode != RESULT_OK || data == null) return;
        ArrayList<String> list = data.getStringArrayListExtra(ImagePickerActivity.EXTRA_URIS);
        if (list == null || list.isEmpty()) return;
        ArrayList<Uri> uris = new ArrayList<Uri>();
        for (int i = 0; i < list.size(); i++) uris.add(Uri.parse(list.get(i)));
        sendPhotos(uris);
    }

    private void sendPhotos(final List<Uri> uris) {
        if (recState != REC_IDLE) return;
        sendingLabel = uris.size() > 1 ? "Sending photo 1 of " + uris.size() + "..." : "Sending photo...";
        setRecState(REC_SENDING);
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                int sent = 0;
                for (int i = 0; i < uris.size() && error == null; i++) {
                    final int n = i + 1;
                    if (uris.size() > 1) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                tvRecStatus.setText("Sending photo " + n + " of " + uris.size() + "...");
                            }
                        });
                    }
                    Uri uri = uris.get(i);
                    try {
                        Bitmap bmp = ImageUtil.decodeOriented(getContentResolver(), uri, 1600);
                        if (bmp == null) throw new IOException("Can't read this picture.");
                        int w = bmp.getWidth();
                        int h = bmp.getHeight();
                        byte[] jpg = ImageUtil.toJpeg(bmp, 82);
                        bmp.recycle();

                        HashMap<String, String> up = new HashMap<String, String>();
                        List<ApiClient.FilePart> parts = new ArrayList<ApiClient.FilePart>();
                        parts.add(new ApiClient.FilePart("photo", "photo.jpg", "image/jpeg", jpg));
                        JSONObject r = ApiClient.postMultipartMixed("chat_image_upload.php", token, up, parts,
                                null, null, null, null, 0, null);
                        String url = r.optString("url", "");
                        if (!url.startsWith(ChatUtil.imageHost())) {
                            throw new IOException("The server did not accept the photo.");
                        }
                        HashMap<String, String> fields = new HashMap<String, String>();
                        fields.put("to_id", String.valueOf(peerId));
                        fields.put("kind", "text");
                        fields.put("body", ChatUtil.imageBody(url, w, h));
                        ApiClient.post("chat_send.php", token, fields);
                        sent++;
                        // photos taken with our camera are only kept until they are sent
                        if ("file".equals(uri.getScheme()) && uri.getPath() != null
                                && uri.getPath().startsWith(getCacheDir().getAbsolutePath())) {
                            new File(uri.getPath()).delete();
                        }
                    } catch (ApiClient.ApiException e) {
                        error = e.getMessage();
                    } catch (IOException e) {
                        error = e.getMessage() != null ? e.getMessage() : "Could not send the photo.";
                    } catch (OutOfMemoryError e) {
                        error = "This picture is too big for the phone's memory.";
                    } catch (Exception e) {
                        error = "Unexpected reply from the server.";
                    }
                }
                final String err = error;
                final int done = sent;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        setRecState(REC_IDLE);
                        if (err != null) {
                            String more = uris.size() > 1 ? " (" + done + " of " + uris.size() + " sent)" : "";
                            Toast.makeText(ChatActivity.this, LanguageManager.tr(ChatActivity.this, err + more) , Toast.LENGTH_LONG).show();
                        }
                        if (done > 0) fetchNowForced();
                    }
                });
            }
        }).start();
    }

    // ---------- small helpers ----------

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etMessage.getWindowToken(), 0);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
