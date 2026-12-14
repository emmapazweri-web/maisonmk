package com.maisonmk.emmanuel;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;


import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** "My notes": every saved PDF page and video moment. Tap one to jump straight back to it. */
public class NotesActivity extends MkActivity {

    private Session session;
    private LinearLayout list;
    private TextView chipAll;
    private TextView chipPdf;
    private TextView chipVideo;
    private String filter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.isLoggedIn()) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.background));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_header_modern);
        header.setPadding(dp(16), dp(34), dp(16), dp(20));
        TextView back = new TextView(this);
        back.setText("\u2039 Back");
        back.setTextColor(Color.WHITE);
        back.setTextSize(16);
        back.setPadding(dp(6), dp(6), dp(6), dp(6));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(back);
        TextView title = new TextView(this);
        title.setText("My notes");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ghost = new TextView(this);
        ghost.setText("\u2039 Back");
        ghost.setTextSize(16);
        ghost.setPadding(dp(6), dp(6), dp(6), dp(6));
        ghost.setVisibility(View.INVISIBLE);
        header.addView(ghost);
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(16), dp(14), dp(16), dp(2));
        chipAll = chip("All", "all");
        chipPdf = chip("Documents", Notes.PDF);
        chipVideo = chip("Videos", Notes.VIDEO);
        chips.addView(chipAll);
        chips.addView(chipPdf);
        chips.addView(chipVideo);
        root.addView(chips, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(8), dp(16), dp(24));
        scroll.addView(list, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) render();
    }

    private TextView chip(String text, final String value) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13.5f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(8), dp(16), dp(8));
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                filter = value;
                render();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private void paintChip(TextView t, boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(20));
        g.setColor(on ? 0xFF173B8F : 0xFFE9EDF7);
        t.setBackgroundDrawable(g);
        t.setTextColor(on ? Color.WHITE : 0xFF4A5470);
    }

    private void render() {
        paintChip(chipAll, "all".equals(filter));
        paintChip(chipPdf, Notes.PDF.equals(filter));
        paintChip(chipVideo, Notes.VIDEO.equals(filter));

        list.removeAllViews();
        JSONArray all = Notes.all(this);
        int shown = 0;
        for (int i = 0; i < all.length(); i++) {
            JSONObject n = all.optJSONObject(i);
            if (n == null) continue;
            if (!"all".equals(filter) && !filter.equals(n.optString("type"))) continue;
            list.addView(buildCard(n));
            shown++;
        }
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("No saved notes yet.\n\nWhile you read a document or watch a video, tap the \uD83D\uDD16 button to save the spot. You will find it here.");
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setTextSize(15);
            empty.setGravity(Gravity.CENTER);
            empty.setLineSpacing(dp(3), 1f);
            empty.setPadding(dp(24), dp(60), dp(24), 0);
            list.addView(empty);
        }
    }

    private View buildCard(final JSONObject n) {
        final long id = n.optLong("id");
        final boolean isPdf = Notes.PDF.equals(n.optString("type"));
        final String url = n.optString("url");
        final String name = n.optString("title");
        final int page = n.optInt("page");
        final int pos = n.optInt("pos_ms");
        final String text = n.optString("text");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_course_card);
        card.setElevation(dp(3));
        card.setPadding(dp(14), dp(14), dp(14), dp(10));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(12);
        card.setLayoutParams(clp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(top);

        TextView icon = new TextView(this);
        icon.setText(isPdf ? "\uD83D\uDCC4" : "\u25B6");
        icon.setGravity(Gravity.CENTER);
        icon.setTextSize(19);
        icon.setTextColor(Color.WHITE);
        GradientDrawable chip = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                isPdf ? new int[]{0xFFC52B43, 0xFFF0707F} : new int[]{0xFF173B8F, 0xFF4D74E0});
        chip.setCornerRadius(dp(14));
        icon.setBackgroundDrawable(chip);
        top.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = dp(12);
        top.addView(col, colLp);

        TextView tvName = new TextView(this);
        tvName.setText(name.length() > 0 ? name : (isPdf ? "Document" : "Video"));
        tvName.setTextSize(15.5f);
        tvName.setSingleLine(true);
        tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvName.setTextColor(getResources().getColor(R.color.text_dark));
        tvName.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        col.addView(tvName);

        TextView tvWhere = new TextView(this);
        String when = new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(new Date(id));
        tvWhere.setText((isPdf ? "Page " + (page + 1) : "At " + Resume.clock(pos)) + "  \u00B7  " + when);
        tvWhere.setTextSize(12.5f);
        tvWhere.setTextColor(getResources().getColor(R.color.text_muted));
        col.addView(tvWhere);

        TextView go = new TextView(this);
        go.setText("Open");
        go.setTextSize(13);
        go.setGravity(Gravity.CENTER);
        go.setTextColor(Color.WHITE);
        go.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(20));
        pill.setColor(0xFF173B8F);
        go.setBackgroundDrawable(pill);
        go.setPadding(dp(16), dp(8), dp(16), dp(8));
        top.addView(go);

        if (text.length() > 0) {
            TextView tvText = new TextView(this);
            tvText.setText(text);
            tvText.setTextSize(14);
            tvText.setLineSpacing(dp(2), 1f);
            tvText.setTextColor(getResources().getColor(R.color.text_dark));
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(dp(14));
            box.setColor(0xFFF5F8FF);
            tvText.setBackgroundDrawable(box);
            tvText.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = dp(10);
            card.addView(tvText, tlp);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.RIGHT);
        TextView edit = new TextView(this);
        edit.setText(text.length() > 0 ? "Edit note" : "Add note");
        edit.setTextSize(13);
        edit.setTextColor(getResources().getColor(R.color.primary));
        edit.setPadding(dp(10), dp(10), dp(10), dp(4));
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Notes.prompt(NotesActivity.this, "Your note", text, new Notes.OnText() {
                    @Override
                    public void done(String t) {
                        Notes.update(NotesActivity.this, id, t);
                        render();
                    }
                });
            }
        });
        actions.addView(edit);
        TextView del = new TextView(this);
        del.setText("Delete");
        del.setTextSize(13);
        del.setTextColor(getResources().getColor(R.color.accent));
        del.setPadding(dp(10), dp(10), dp(4), dp(4));
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new LanguageManager.Builder(NotesActivity.this)
                        .setMessage("Delete this saved note?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                Notes.delete(NotesActivity.this, id);
                                render();
                            }
                        })
                        .show();
            }
        });
        actions.addView(del);
        card.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View.OnClickListener open = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openNote(isPdf, url, name, page, pos, n.optInt("course_id"));
            }
        };
        top.setOnClickListener(open);
        go.setOnClickListener(open);
        return card;
    }

    private void openNote(boolean isPdf, String url, String name, int page, int pos, int courseId) {
        if (url.length() == 0) {
            Toast.makeText(this, LanguageManager.tr(this, "This note has no link."), Toast.LENGTH_SHORT).show();
            return;
        }
        if (isPdf) {
            Resume.savePdfPage(this, url, page);              // the viewer opens on the saved page
            Intent i = new Intent(this, PdfViewerActivity.class);
            i.putExtra(PdfViewerActivity.EXTRA_URL, url);
            i.putExtra(PdfViewerActivity.EXTRA_TITLE, name);
            startActivity(i);
        } else {
            Resume.setVideo(this, url, pos);                  // the player starts at the saved moment
            Intent i = new Intent(this, PlayerActivity.class);
            i.putExtra(PlayerActivity.EXTRA_URL, url);
            i.putExtra(PlayerActivity.EXTRA_TITLE, name);
            if (courseId > 0) i.putExtra(PlayerActivity.EXTRA_COURSE_ID, courseId);
            startActivity(i);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
