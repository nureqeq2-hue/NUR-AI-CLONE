package com.nmai.nuraiclone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG=Color.rgb(0,18,8), PANEL=Color.rgb(3,39,18), GREEN=Color.rgb(30,238,65);
    private static final int PICK_IMAGE=21, SPEECH=22;
    private SharedPreferences prefs;
    private LinearLayout root, messageList;
    private ScrollView messageScroll;
    private EditText composer;
    private JSONArray messages;
    private String personality="বন্ধুসুলভ";
    private String selectedImage="";
    private TextView personalityLabel;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("nur_ai_clone",MODE_PRIVATE);
        personality=prefs.getString("personality","বন্ধুসুলভ");
        messages=readArray("active_messages");
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(Color.BLACK);
        showHome();
    }

    private JSONArray readArray(String key) {
        try { return new JSONArray(prefs.getString(key,"[]")); } catch(Exception e) { return new JSONArray(); }
    }
    private void saveMessages() { prefs.edit().putString("active_messages",messages.toString()).apply(); }
    private GradientDrawable shape(int color,int stroke,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        if(stroke!=0)d.setStroke(2,stroke); return d;
    }
    private TextView text(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setPadding(10,8,10,8); return t;
    }
    private LinearLayout column() {
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(16,12,16,18); l.setBackgroundColor(BG); return l;
    }
    private void base(String title) {
        root=column(); root.addView(text("☰     "+title+"     ♛",22,GREEN,true),new LinearLayout.LayoutParams(-1,56));
        root.addView(text("Powered by N.M.AI",13,Color.WHITE,false)); setContentView(root);
    }
    private Button button(String label) {
        Button b=new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setTextSize(14); b.setBackground(shape(PANEL,GREEN,22)); return b;
    }
    private void feature(LinearLayout body,String label,Runnable action) {
        Button b=button(label); b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,94,1); p.setMargins(4,6,4,6);
        body.addView(b,p);
    }
    private void showHome() {
        base("NUR AI CLONE"); ScrollView scroll=new ScrollView(this); LinearLayout body=column();
        TextView hero=text("♛\n\n🤖\n\nNUR AI CLONE\nতোমার ব্যক্তিগত AI সহকারী",27,Color.WHITE,true);
        hero.setBackground(shape(PANEL,GREEN,30)); body.addView(hero,new LinearLayout.LayoutParams(-1,235));
        body.addView(text("বাংলা • English • সহজ কথোপকথন",14,GREEN,true));
        LinearLayout row1=new LinearLayout(this); row1.setOrientation(LinearLayout.HORIZONTAL);
        feature(row1,"💬 নতুন চ্যাট",this::newChat); feature(row1,"🖼 ছবি পাঠান",this::pickImage); body.addView(row1);
        LinearLayout row2=new LinearLayout(this); row2.setOrientation(LinearLayout.HORIZONTAL);
        feature(row2,"🎙 ভয়েস ইনপুট",this::startVoice); feature(row2,"🔎 ওয়েব সার্চ",this::webSearch); body.addView(row2);
        LinearLayout row3=new LinearLayout(this); row3.setOrientation(LinearLayout.HORIZONTAL);
        feature(row3,"🧠 ব্যক্তিত্ব বদলান",this::choosePersonality); feature(row3,"◷ চ্যাট হিস্ট্রি",this::showHistory); body.addView(row3);
        TextView founder=text("👑  N.M.AI\nনূর মোহাম্মদ ai\nFounder & CEO : NUR",17,Color.WHITE,true);
        founder.setBackground(shape(PANEL,GREEN,24)); LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,100);
        fp.setMargins(0,18,0,10); body.addView(founder,fp);
        body.addView(text("স্মার্ট থাকুন, আরও স্মার্ট হোন... 💚",16,GREEN,true));
        scroll.addView(body); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1)); nav(0);
    }
    private void nav(int selected) {
        LinearLayout bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER);
        String[] labels={"⌂\nহোম","☏\nচ্যাট","◷\nহিস্ট্রি","⚙\nসেটিংস"};
        for(int i=0;i<labels.length;i++){ final int n=i; TextView item=text(labels[i],13,i==selected?GREEN:Color.LTGRAY,true);
            item.setOnClickListener(v->{if(n==0)showHome();else if(n==1)showChat();else if(n==2)showHistory();else choosePersonality();});
            bar.addView(item,new LinearLayout.LayoutParams(0,60,1)); }
        root.addView(bar);
    }

    // Feature 1: start a fresh conversation and archive the previous one locally.
    private void newChat() {
        if(messages.length()>0) {
            JSONArray history=readArray("chat_history");
            try { JSONObject item=new JSONObject(); item.put("savedAt",System.currentTimeMillis()); item.put("messages",messages); history.put(item); }
            catch(Exception ignored) {}
            prefs.edit().putString("chat_history",history.toString()).apply();
        }
        messages=new JSONArray(); saveMessages(); selectedImage=""; showChat();
    }

    // Feature 2: use Android's document picker. Actual AI image interpretation requires a connected vision service.
    private void pickImage() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(i,PICK_IMAGE); } catch(Exception e) { Toast.makeText(this,"ছবি বাছাই করার অ্যাপ পাওয়া যায়নি",Toast.LENGTH_SHORT).show(); }
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null)return;
        if(requestCode==PICK_IMAGE&&data.getData()!=null) {
            Uri uri=data.getData(); selectedImage=uri.toString();
            try { getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch(Exception ignored) {}
            addMessage("ছবি নির্বাচন করেছি: "+uri.getLastPathSegment()+"\n(এই সংস্করণে AI ছবি বিশ্লেষণ সার্ভার এখনো সংযুক্ত নয়।)",true);
        } else if(requestCode==SPEECH) {
            ArrayList<String> results=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(results!=null&&!results.isEmpty()&&composer!=null)composer.setText(results.get(0));
        }
    }

    // Feature 3: Android speech recognizer fills the message composer.
    private void startVoice() {
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault().toLanguageTag());
        i.putExtra(RecognizerIntent.EXTRA_PROMPT,"আপনার কথা বলুন");
        try { startActivityForResult(i,SPEECH); }
        catch(Exception e) { Toast.makeText(this,"এই ডিভাইসে ভয়েস ইনপুট সেবা পাওয়া যায়নি",Toast.LENGTH_LONG).show(); }
    }

    // Feature 4: hand off the query to the device browser/search app.
    private void webSearch() {
        EditText q=new EditText(this); q.setSingleLine(true); q.setHint("কী খুঁজতে চান?");
        new AlertDialog.Builder(this).setTitle("ওয়েব সার্চ").setView(q)
            .setNegativeButton("বাতিল",null).setPositiveButton("সার্চ", (d,w)->{
                String query=q.getText().toString().trim(); if(query.isEmpty())return;
                try { Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+URLEncoder.encode(query,"UTF-8")));
                    startActivity(i); } catch(Exception e) { Toast.makeText(this,"ব্রাউজার খোলা যায়নি",Toast.LENGTH_SHORT).show(); }
            }).show();
    }

    // Feature 5: user-selectable assistant tone, saved on this device.
    private void choosePersonality() {
        String[] choices={"বন্ধুসুলভ","সংক্ষিপ্ত ও সরাসরি","আনুষ্ঠানিক","মজার","ঢাকাইয়া কথার ধরন"};
        new AlertDialog.Builder(this).setTitle("AI-এর ব্যক্তিত্ব").setSingleChoiceItems(choices,java.util.Arrays.asList(choices).indexOf(personality),(d,which)->{
            personality=choices[which]; prefs.edit().putString("personality",personality).apply(); d.dismiss();
            Toast.makeText(this,"ব্যক্তিত্ব: "+personality+" (এই ডেমোতে স্থানীয়ভাবে সংরক্ষিত)",Toast.LENGTH_SHORT).show();
            if(root!=null)showHome();
        }).setNegativeButton("বন্ধ",null).show();
    }

    // Feature 6: locally saved conversation archive.
    private void showHistory() {
        JSONArray history=readArray("chat_history"); ArrayList<String> titles=new ArrayList<>();
        for(int i=history.length()-1;i>=0;i--) {
            try { JSONObject item=history.getJSONObject(i); JSONArray m=item.getJSONArray("messages");
                String title=m.length()>0?m.getJSONObject(0).optString("text","চ্যাট"): "চ্যাট";
                titles.add(title.length()>42?title.substring(0,42)+"…":title);
            } catch(Exception e) { titles.add("সংরক্ষিত চ্যাট"); }
        }
        if(titles.isEmpty())titles.add("এখনো কোনো পুরোনো চ্যাট নেই");
        String[] entries=titles.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("চ্যাট হিস্ট্রি").setItems(entries,(d,which)->{
            if(history.length()==0)return;
            int index=history.length()-1-which;
            try { messages=history.getJSONObject(index).getJSONArray("messages"); saveMessages(); showChat(); }
            catch(Exception ignored) {}
        }).setPositiveButton("ঠিক আছে",null).show();
    }

    private void addMessage(String value,boolean user) {
        try { JSONObject item=new JSONObject(); item.put("text",value); item.put("user",user); messages.put(item); saveMessages(); }
        catch(Exception ignored) {}
        if(messageList!=null)renderMessages();
    }
    private void renderMessages() {
        messageList.removeAllViews();
        for(int i=0;i<messages.length();i++)try {
            JSONObject m=messages.getJSONObject(i); boolean user=m.optBoolean("user");
            TextView bubble=text(m.optString("text"),16,Color.WHITE,false);
            bubble.setGravity(Gravity.START); bubble.setBackground(shape(user?Color.rgb(0,105,42):PANEL,user?GREEN:0,20));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(user?42:0,5,user?0:42,5);
            messageList.addView(bubble,p);
        } catch(Exception ignored) {}
        if(messageScroll!=null)messageScroll.post(()->messageScroll.fullScroll(View.FOCUS_DOWN));
    }
    private void showChat() {
        base("🤖 NUR AI"); messageList=column(); messageScroll=new ScrollView(this);
        renderMessages();
        TextView disclaimer=text("এটি স্থানীয় UI ডেমো। লাইভ AI উত্তর পেতে সুরক্ষিত সার্ভার সংযোগ প্রয়োজন।",13,Color.LTGRAY,false);
        disclaimer.setBackground(shape(Color.rgb(15,35,22),0,18)); messageList.addView(disclaimer);
        messageScroll.addView(messageList); root.addView(messageScroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout composerRow=new LinearLayout(this); composerRow.setGravity(Gravity.CENTER_VERTICAL);
        composer=new EditText(this); composer.setSingleLine(true); composer.setHint("মেসেজ লিখুন…");
        composer.setHintTextColor(Color.GRAY); composer.setTextColor(Color.WHITE); composer.setBackground(shape(PANEL,GREEN,28));
        composerRow.addView(composer,new LinearLayout.LayoutParams(0,54,1));
        Button send=button("➤"); send.setOnClickListener(v->{String value=composer.getText().toString().trim(); if(value.isEmpty())return;
            addMessage(value,true); addMessage("তোমার বার্তাটি এই ডেমোতে সংরক্ষিত হয়েছে। লাইভ AI উত্তর এখনো সংযুক্ত নয়।",false); composer.setText("");});
        composerRow.addView(send,new LinearLayout.LayoutParams(64,54)); root.addView(composerRow); nav(1);
    }
}
