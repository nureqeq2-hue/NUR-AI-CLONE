package com.nmai.nuraiclone;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(0, 18, 8);
    private static final int PANEL = Color.rgb(3, 39, 18);
    private static final int GREEN = Color.rgb(30, 238, 65);
    private LinearLayout root;
    private boolean chatOpen = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(0, 18, 8));
        getWindow().setNavigationBarColor(Color.BLACK);
        showHome();
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(2, stroke);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(color); t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(10, 8, 10, 8); return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(16, 12, 16, 18); l.setBackgroundColor(BG); return l;
    }

    private void base(String title) {
        root = column();
        TextView header = text("☰     " + title + "     ♛", 23, GREEN, true);
        root.addView(header, new LinearLayout.LayoutParams(-1, 58));
        root.addView(text("Powered by N.M.AI", 13, Color.WHITE, false));
        setContentView(root);
    }

    private void showHome() {
        chatOpen = false; base("NUR AI CLONE");
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = column();
        TextView robot = text("♛\n\n🤖\n\nNUR AI CLONE\nতোমার ব্যক্তিগত AI সহকারী", 28, Color.WHITE, true);
        robot.setBackground(shape(PANEL, GREEN, 30));
        body.addView(robot, new LinearLayout.LayoutParams(-1, 250));
        body.addView(text("বাংলা • English • সহজ কথোপকথন", 14, GREEN, true));
        String[][] actions = {
            {"💬  নতুন চ্যাট", "🖼  ছবি পাঠান ও বিশ্লেষণ"},
            {"🎙  ভয়েস চ্যাট", "🔎  ওয়েব সার্চ"},
            {"🧠  AI ব্যক্তিত্ব বদলান", "◷  চ্যাট হিস্ট্রি"}
        };
        for (String[] pair : actions) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            for (String label : pair) {
                Button b = button(label); b.setOnClickListener(v -> showChat());
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 92, 1); p.setMargins(4, 6, 4, 6);
                row.addView(b, p);
            }
            body.addView(row);
        }
        TextView founder = text("👑  N.M.AI\nনূর মোহাম্মদ ai\nFounder & CEO : NUR", 17, Color.WHITE, true);
        founder.setBackground(shape(PANEL, GREEN, 24));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, 100); fp.setMargins(0, 18, 0, 10);
        body.addView(founder, fp);
        body.addView(text("স্মার্ট থাকুন, আরও স্মার্ট হোন... 💚", 16, GREEN, true));
        scroll.addView(body); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        nav();
    }

    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE);
        b.setAllCaps(false); b.setTextSize(14); b.setBackground(shape(PANEL, GREEN, 22)); return b;
    }

    private void nav() {
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER);
        String[] labels = {"⌂\nহোম", "☏\nচ্যাট", "◷\nহিস্ট্রি", "⚙\nসেটিংস"};
        for (int i=0;i<labels.length;i++) {
            final int index=i; TextView item=text(labels[i],13, i==0&&!chatOpen?GREEN:Color.LTGRAY,true);
            item.setOnClickListener(v -> { if(index==0) showHome(); else showChat(); });
            bar.addView(item,new LinearLayout.LayoutParams(0,62,1));
        }
        root.addView(bar);
    }

    private void showChat() {
        chatOpen = true; base("🤖   NUR AI");
        LinearLayout messages = column();
        messages.addView(text("অনলাইন চ্যাট প্রিভিউ", 16, GREEN, true));
        TextView intro=text("আসসালামু আলাইকুম! আমি NUR AI CLONE-এর ডেমো চ্যাট।\n\nএই APK-তে এখনো লাইভ AI সার্ভার যুক্ত হয়নি।",16,Color.WHITE,false);
        intro.setGravity(Gravity.START); intro.setBackground(shape(PANEL,GREEN,22));
        messages.addView(intro);
        TextView note=text("AI উত্তর পেতে নিরাপদ HTTPS API সার্ভার, API key এবং ব্যাকএন্ড সংযোগ সম্পন্ন করতে হবে।",14,Color.LTGRAY,false);
        note.setBackground(shape(Color.rgb(15,35,22),0,18)); messages.addView(note);
        root.addView(messages,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout composer=new LinearLayout(this); composer.setGravity(Gravity.CENTER_VERTICAL);
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("মেসেজ লিখুন...");
        input.setHintTextColor(Color.GRAY); input.setTextColor(Color.WHITE); input.setBackground(shape(PANEL,GREEN,30));
        composer.addView(input,new LinearLayout.LayoutParams(0,54,1));
        Button send=button("➤"); send.setOnClickListener(v -> input.setText(""));
        composer.addView(send,new LinearLayout.LayoutParams(64,54));
        root.addView(composer); nav();
    }
}
