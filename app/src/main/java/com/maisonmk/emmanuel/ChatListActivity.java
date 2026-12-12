package com.maisonmk.emmanuel;

import androidx.appcompat.app.AppCompatActivity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.HashMap;

/**
 * The Chat home: the first time it asks the person to choose a username, then it lists the
 * conversations and lets them start a new one by typing a friend's username.
 */
public class ChatListActivity extends AppCompatActivity {

    private static final int POLL_MS = 6000;

    private Session session;
    private final Handler handler = new Handler();

    private ScrollView scroll;
    private ScrollView setupBox;
    private LinearLayout convList;
    private View loadingBox;
    private View messageBox;
    private View meCard;
    private TextView tvMessage;
    private TextView tvMe;
    private TextView tvSetupTitle;
    private TextView tvSetupText;
    private TextView tvSetupError;
    private EditText etUsername;
    private Button btnSaveUsername;
    private Button btnCancelSetup;
    private Button btnNewChat;

    private boolean firstLoad = true;
    private boolean loading = false;
    private boolean setupMode = false;       // the "choose a username" panel is showing
    private boolean setupIsFirstTime = false;
    private boolean savingUsername = false;
    private boolean finding = false;
    private AlertDialog friendDialog;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            load();
            handler.postDelayed(this, POLL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_chat_list);
        BottomNav.attach(this, 3);

        scroll = (ScrollView) findViewById(R.id.scroll);
        setupBox = (ScrollView) findViewById(R.id.setupBox);
        convList = (LinearLayout) findViewById(R.id.convList);
        Anim.listTransition(convList);
        loadingBox = findViewById(R.id.loadingBox);
        messageBox = findViewById(R.id.messageBox);
        meCard = findViewById(R.id.meCard);
        tvMessage = (TextView) findViewById(R.id.tvMessage);
        tvMe = (TextView) findViewById(R.id.tvMe);
        tvSetupTitle = (TextView) findViewById(R.id.tvSetupTitle);
        tvSetupText = (TextView) findViewById(R.id.tvSetupText);
        tvSetupError = (TextView) findViewById(R.id.tvSetupError);
        etUsername = (EditText) findViewById(R.id.etUsername);
        btnSaveUsername = (Button) findViewById(R.id.btnSaveUsername);
        btnCancelSetup = (Button) findViewById(R.id.btnCancelSetup);
        btnNewChat = (Button) findViewById(R.id.btnNewChat);

        findViewById(R.id.tvBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnRetry).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                firstLoad = true;
                load();
            }
        });
        findViewById(R.id.tvChange).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSetup(false);
            }
        });
        btnNewChat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showFriendDialog();
            }
        });
        btnSaveUsername.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveUsername();
            }
        });
        btnCancelSetup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideSetup();
            }
        });
        etUsername.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    saveUsername();
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    protected void onResume() {
        NotificationChecker.check(this);

        super.onResume();
        if (scroll == null) return;
        handler.removeCallbacks(pollTask);
        pollTask.run();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(pollTask);
    }

    // ---------- loading the conversations ----------

    private void load() {
        if (loading) return;
        loading = true;
        if (firstLoad) {
            loadingBox.setVisibility(View.VISIBLE);
            messageBox.setVisibility(View.GONE);
            if (!setupMode) scroll.setVisibility(View.GONE);
        }
        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject r = ApiClient.get("chat_conversations.php", token);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            if (isFinishing()) return;
                            firstLoad = false;
                            render(r);
                        }
                    });
                } catch (final ApiClient.ApiException e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            if (isFinishing()) return;
                            if (e.code == 401) {
                                Toast.makeText(ChatListActivity.this,
                                        "Session expired. Please log in again.", Toast.LENGTH_LONG).show();
                                finish();
                            } else if (firstLoad) {
                                showError(e.getMessage());
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            if (!isFinishing() && firstLoad) showError("Unexpected reply from the server.");
                        }
                    });
                }
            }
        }).start();
    }

    private void showError(String text) {
        loadingBox.setVisibility(View.GONE);
        scroll.setVisibility(View.GONE);
        meCard.setVisibility(View.GONE);
        btnNewChat.setVisibility(View.GONE);
        messageBox.setVisibility(View.VISIBLE);
        tvMessage.setText(text);
    }

    private void render(JSONObject r) {
        String username = r.optString("username", "");
        session.setUsername(username);
        loadingBox.setVisibility(View.GONE);
        messageBox.setVisibility(View.GONE);

        if (username.length() == 0) {
            // The very first time in Chat: ask for a username.
            if (!setupMode) showSetup(true);
            return;
        }
        if (setupMode) return;      // the person is typing a new username: don't disturb them

        meCard.setVisibility(View.VISIBLE);
        tvMe.setText("Your username:  @" + username);
        btnNewChat.setVisibility(View.VISIBLE);
        scroll.setVisibility(View.VISIBLE);

        convList.removeAllViews();
        JSONArray arr = r.optJSONArray("conversations");
        if (arr == null || arr.length() == 0) {
            TextView empty = new TextView(this);
            empty.setText("No chats yet.\nTap \"New chat\" and type the username of a friend.");
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setTextSize(15);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(50), dp(16), dp(50));
            convList.addView(empty);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject c = arr.optJSONObject(i);
            if (c != null) convList.addView(buildRow(c));
        }
    }

    private View buildRow(JSONObject conv) {
        final JSONObject peer = conv.optJSONObject("peer");
        JSONObject last = conv.optJSONObject("last");
        int unread = conv.optInt("unread", 0);
        if (peer == null) return new View(this);

        String name = peer.optString("name", "");
        String username = peer.optString("username", "");

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.bg_card);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(10);
        row.setLayoutParams(rowLp);

        ImageView avatar = new ImageView(this);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        Bitmap placeholder = ImageUtil.initials(name, dp(104));
        String photo = peer.optString("photo_url", "");
        if (photo.length() > 0) {
            ImageLoader.loadCircle(this, avatar, photo, 160, placeholder);
        } else {
            avatar.setImageBitmap(placeholder);
        }
        row.addView(avatar);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(12);
        col.setLayoutParams(colLp);

        TextView tvName = new TextView(this);
        tvName.setText(name + (username.length() > 0 ? "   @" + username : ""));
        tvName.setTextSize(15);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(getResources().getColor(R.color.text_dark));
        tvName.setSingleLine(true);
        tvName.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(tvName);

        TextView tvPreview = new TextView(this);
        tvPreview.setText(previewOf(last));
        tvPreview.setTextSize(14);
        tvPreview.setTextColor(getResources().getColor(unread > 0 ? R.color.text_dark : R.color.text_muted));
        tvPreview.setTypeface(null, unread > 0 ? Typeface.BOLD : Typeface.NORMAL);
        tvPreview.setSingleLine(true);
        tvPreview.setEllipsize(TextUtils.TruncateAt.END);
        tvPreview.setPadding(0, dp(3), 0, 0);
        col.addView(tvPreview);
        row.addView(col);

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rightLp.leftMargin = dp(8);
        right.setLayoutParams(rightLp);

        TextView tvTime = new TextView(this);
        tvTime.setText(last == null ? "" : ChatUtil.listTime(last.optLong("ts", 0)));
        tvTime.setTextSize(12);
        tvTime.setTextColor(getResources().getColor(unread > 0 ? R.color.accent : R.color.text_muted));
        right.addView(tvTime);

        if (unread > 0) {
            TextView badge = new TextView(this);
            badge.setText(unread > 99 ? "99+" : String.valueOf(unread));
            badge.setTextSize(11);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundResource(R.drawable.bg_badge);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(dp(7), dp(1), dp(7), dp(1));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bl.topMargin = dp(6);
            bl.gravity = Gravity.RIGHT;
            badge.setLayoutParams(bl);
            right.addView(badge);
        }
        row.addView(right);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openChat(peer);
            }
        });
        return row;
    }

    private String previewOf(JSONObject last) {
        if (last == null) return "";
        String prefix = last.optBoolean("mine", false) ? "You: " : "";
        if ("voice".equals(last.optString("kind"))) {
            return prefix + "Voice message (" + ChatUtil.duration(last.optLong("duration_ms", 0)) + ")";
        }
        if (ChatUtil.parseImage(last.optString("text", "")) != null) {
            return prefix + "Photo";
        }
        return prefix + last.optString("text", "").replace('\n', ' ');
    }

    private void openChat(JSONObject peer) {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra(ChatActivity.EXTRA_PEER_ID, peer.optInt("id"));
        i.putExtra(ChatActivity.EXTRA_NAME, peer.optString("name", ""));
        i.putExtra(ChatActivity.EXTRA_USERNAME, peer.optString("username", ""));
        i.putExtra(ChatActivity.EXTRA_PHOTO, peer.optString("photo_url", ""));
        startActivity(i);
    }

    // ---------- choose / change my username ----------

    private void showSetup(boolean firstTime) {
        setupMode = true;
        setupIsFirstTime = firstTime;
        loadingBox.setVisibility(View.GONE);
        messageBox.setVisibility(View.GONE);
        scroll.setVisibility(View.GONE);
        meCard.setVisibility(View.GONE);
        btnNewChat.setVisibility(View.GONE);
        setupBox.setVisibility(View.VISIBLE);
        tvSetupError.setVisibility(View.GONE);

        if (firstTime) {
            tvSetupTitle.setText("Choose your username");
            tvSetupText.setText("Your friends type this username to find you and start a chat. "
                    + "Use letters, digits or _ (3 to 20 characters). Example: mary_k");
            etUsername.setText("");
            btnCancelSetup.setVisibility(View.GONE);
        } else {
            tvSetupTitle.setText("Change your username");
            tvSetupText.setText("Your old chats stay as they are. Tell your friends your new username "
                    + "so they can find you again.");
            etUsername.setText(session.username());
            etUsername.setSelection(etUsername.getText().length());
            btnCancelSetup.setVisibility(View.VISIBLE);
        }
        etUsername.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private void hideSetup() {
        setupMode = false;
        setupBox.setVisibility(View.GONE);
        hideKeyboard(etUsername);
        // Show the list again right away, then refresh it.
        meCard.setVisibility(session.username().length() > 0 ? View.VISIBLE : View.GONE);
        tvMe.setText("Your username:  @" + session.username());
        btnNewChat.setVisibility(session.username().length() > 0 ? View.VISIBLE : View.GONE);
        scroll.setVisibility(View.VISIBLE);
        load();
    }

    private void saveUsername() {
        if (savingUsername) return;
        final String username = ChatUtil.cleanUsername(etUsername.getText().toString());
        String problem = ChatUtil.usernameProblem(username);
        if (problem != null) {
            showSetupError(problem);
            return;
        }
        savingUsername = true;
        btnSaveUsername.setEnabled(false);
        tvSetupError.setVisibility(View.GONE);

        final String token = session.token();
        final HashMap<String, String> fields = new HashMap<String, String>();
        fields.put("username", username);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                String saved = null;
                try {
                    JSONObject r = ApiClient.post("set_username.php", token, fields);
                    saved = r.optString("username", username);
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final String err = error;
                final String ok = saved;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        savingUsername = false;
                        btnSaveUsername.setEnabled(true);
                        if (isFinishing()) return;
                        if (err != null) {
                            showSetupError(err);
                            return;
                        }
                        boolean wasFirst = setupIsFirstTime;
                        session.setUsername(ok);
                        hideSetup();
                        // First time: go straight to "who do you want to chat with?"
                        if (wasFirst) showFriendDialog();
                    }
                });
            }
        }).start();
    }

    private void showSetupError(String text) {
        tvSetupError.setText(text);
        tvSetupError.setVisibility(View.VISIBLE);
    }

    // ---------- start a chat with a friend's username ----------

    private void showFriendDialog() {
        if (friendDialog != null && friendDialog.isShowing()) return;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(8), dp(22), dp(0));

        TextView hint = new TextView(this);
        hint.setText("Type the username of the friend you want to chat with.");
        hint.setTextSize(14);
        hint.setTextColor(getResources().getColor(R.color.text_muted));
        box.addView(hint);

        final EditText et = new EditText(this);
        et.setHint("Friend's username");
        et.setSingleLine(true);
        et.setMaxLines(1);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        et.setImeOptions(EditorInfo.IME_ACTION_GO);
        box.addView(et);

        final TextView err = new TextView(this);
        err.setTextColor(getResources().getColor(R.color.accent));
        err.setTextSize(13);
        err.setVisibility(View.GONE);
        err.setPadding(0, dp(6), 0, dp(6));
        box.addView(err);

        friendDialog = new AlertDialog.Builder(this)
                .setTitle("New chat")
                .setView(box)
                .setPositiveButton("Start chat", null)
                .setNegativeButton("Cancel", null)
                .create();
        friendDialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        friendDialog.show();

        // Our own click handler, so the dialog stays open when the username is wrong.
        friendDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                findFriend(et, err);
            }
        });
        et.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    findFriend(et, err);
                    return true;
                }
                return false;
            }
        });
    }

    private void findFriend(EditText et, final TextView err) {
        if (finding) return;
        final String username = ChatUtil.cleanUsername(et.getText().toString());
        if (username.length() == 0) {
            err.setText("Please type your friend's username.");
            err.setVisibility(View.VISIBLE);
            return;
        }
        if (username.equals(session.username())) {
            err.setText("That is your own username. Type a friend's username.");
            err.setVisibility(View.VISIBLE);
            return;
        }
        String problem = ChatUtil.usernameProblem(username);
        if (problem != null) {
            err.setText(problem);
            err.setVisibility(View.VISIBLE);
            return;
        }
        finding = true;
        err.setText("Searching...");
        err.setTextColor(getResources().getColor(R.color.text_muted));
        err.setVisibility(View.VISIBLE);

        final String token = session.token();
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONObject found = null;
                String error = null;
                try {
                    JSONObject r = ApiClient.get(
                            "chat_user.php?username=" + URLEncoder.encode(username, "UTF-8"), token);
                    found = r.optJSONObject("peer");
                    if (found == null) error = "Unexpected reply from the server.";
                } catch (ApiClient.ApiException e) {
                    error = e.getMessage();
                } catch (Exception e) {
                    error = "Unexpected reply from the server.";
                }
                final JSONObject peer = found;
                final String message = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        finding = false;
                        if (isFinishing()) return;
                        if (peer == null) {
                            err.setTextColor(getResources().getColor(R.color.accent));
                            err.setText(message);
                            err.setVisibility(View.VISIBLE);
                            return;
                        }
                        if (friendDialog != null) friendDialog.dismiss();
                        openChat(peer);
                    }
                });
            }
        }).start();
    }

    private void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
