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
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
    private final ExecutorService network=Executors.newSingleThreadExecutor();
    private Button sendButton;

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
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size + 2); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setPadding(12,10,12,10); t.setIncludeFontPadding(true); t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY); t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NORMAL); return t;
    }
    private LinearLayout column() {
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(16,12,16,18); l.setBackgroundColor(BG); return l;
    }
    private void base(String title) {
        root=column(); root.addView(text("☰     "+title+"     ♛",22,GREEN,true),new LinearLayout.LayoutParams(-1,66));
        root.addView(text("Powered by N.M.AI",13,Color.WHITE,false)); setContentView(root);
    }
    private Button button(String label) {
        Button b=new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setTextSize(17); b.setMinHeight(56); b.setBackground(shape(PANEL,GREEN,22)); return b;
    }
    private void feature(LinearLayout body,String label,Runnable action) {
        Button b=button(label); b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,112,1); p.setMargins(4,6,4,6);
        body.addView(b,p);
    }
    private void showHome() {
        base("NUR AI CLONE"); ScrollView scroll=new ScrollView(this); LinearLayout body=column();
        TextView hero=text("♛\n\n🤖\n\nNUR AI CLONE\nতোমার ব্যক্তিগত AI সহকারী",27,Color.WHITE,true);
        hero.setBackground(shape(PANEL,GREEN,30)); body.addView(hero,new LinearLayout.LayoutParams(-1,260));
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
            item.setOnClickListener(v->{if(n==0)showHome();else if(n==1)showChat();else if(n==2)showHistory();else configureServer();});
            bar.addView(item,new LinearLayout.LayoutParams(0,72,1)); }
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
    // Full-page, readable server settings. No modal popup on app launch.
    private void configureServer() {
        base("⚙ সেটিংস");
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=column();
        TextView heading=text("AI সার্ভার সংযোগ",22,Color.WHITE,true);
        heading.setGravity(Gravity.START); body.addView(heading);
        TextView help=text("AI উত্তর পেতে তোমার HTTPS সার্ভারের ঠিকানা এখানে সংরক্ষণ করো। API key কখনো অ্যাপে লিখবে না।",17,Color.LTGRAY,false);
        help.setGravity(Gravity.START); body.addView(help,new LinearLayout.LayoutParams(-1,-2));
        String saved=prefs.getString("server_url","");
        TextView status=text(saved.isEmpty()?"সংযোগ: সেটআপ করা হয়নি":"সংরক্ষিত সার্ভার: "+saved,16,saved.isEmpty()?Color.YELLOW:GREEN,false);
        status.setGravity(Gravity.START); body.addView(status);
        EditText field=new EditText(this);
        field.setSingleLine(false); field.setMinLines(2); field.setTextSize(18);
        field.setTextColor(Color.WHITE); field.setHintTextColor(Color.LTGRAY);
        field.setHint("https://your-ai-server.example");
        field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        field.setText(saved); field.setPadding(16,14,16,14); field.setBackground(shape(PANEL,GREEN,20));
        LinearLayout.LayoutParams fieldParams=new LinearLayout.LayoutParams(-1,-2);
        fieldParams.setMargins(0,14,0,14); body.addView(field,fieldParams);
        Button save=button("সার্ভার ঠিকানা সংরক্ষণ");
        save.setOnClickListener(v->{
            String value=field.getText().toString().trim().replaceAll("/+$","");
            if(!value.isEmpty()&&!value.startsWith("https://")){
                Toast.makeText(this,"নিরাপত্তার জন্য https:// দিয়ে শুরু হওয়া ঠিকানা দাও",Toast.LENGTH_LONG).show(); return;
            }
            prefs.edit().putString("server_url",value).apply();
            Toast.makeText(this,value.isEmpty()?"সার্ভার ঠিকানা মুছে ফেলা হয়েছে":"সার্ভার ঠিকানা সংরক্ষিত হয়েছে",Toast.LENGTH_SHORT).show();
            configureServer();
        });
        body.addView(save,new LinearLayout.LayoutParams(-1,64));
        Button clear=button("সার্ভার ঠিকানা মুছে ফেলুন");
        clear.setOnClickListener(v->{prefs.edit().remove("server_url").apply(); configureServer();});
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,60); cp.setMargins(0,10,0,0); body.addView(clear,cp);
        TextView note=text("শুধু ঠিকানা সংরক্ষণ করলেই AI চালু হবে না। সার্ভারটি অনলাইনে চালু থাকতে হবে এবং সার্ভারে AI provider key সেট করতে হবে।",15,Color.LTGRAY,false);
        note.setGravity(Gravity.START); note.setBackground(shape(PANEL,0,18));
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2); np.setMargins(0,18,0,12); body.addView(note,np);
        scroll.addView(body); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1)); nav(3);
    }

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
            bubble.setGravity(Gravity.START|Gravity.CENTER_VERTICAL); bubble.setTextSize(19); bubble.setPadding(14,12,14,12); bubble.setBackground(shape(user?Color.rgb(0,105,42):PANEL,user?GREEN:0,20));
            bubble.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels*0.88f));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2); p.setMargins(user?36:0,6,user?0:36,6);
            messageList.addView(bubble,p);
        } catch(Exception ignored) {}
        if(messageScroll!=null)messageScroll.post(()->messageScroll.fullScroll(View.FOCUS_DOWN));
    }
    private void sendToAI(String value) {
        String baseUrl=prefs.getString("server_url","").trim();
        if(baseUrl.isEmpty()) { Toast.makeText(this,"সেটিংস থেকে আগে AI সার্ভার সংযুক্ত করো",Toast.LENGTH_LONG).show(); return; }
        if(!baseUrl.startsWith("https://")) { Toast.makeText(this,"নিরাপত্তার জন্য HTTPS সার্ভার প্রয়োজন",Toast.LENGTH_LONG).show(); return; }
        addMessage(value,true); composer.setText(""); sendButton.setEnabled(false); sendButton.setText("…");
        network.execute(()->{
            HttpURLConnection connection=null;
            try {
                URL url=new URL(baseUrl.replaceAll("/+$","")+"/api/chat");
                connection=(HttpURLConnection)url.openConnection(); connection.setRequestMethod("POST");
                connection.setConnectTimeout(12000); connection.setReadTimeout(25000); connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
                JSONObject payload=new JSONObject(); payload.put("message",value);
                JSONArray history=new JSONArray();
                int start=Math.max(0,messages.length()-13);
                for(int i=start;i<messages.length()-1;i++) {
                    JSONObject item=messages.getJSONObject(i); JSONObject h=new JSONObject();
                    h.put("role",item.optBoolean("user")?"user":"model"); h.put("text",item.optString("text")); history.put(h);
                }
                payload.put("history",history);
                try(OutputStream out=connection.getOutputStream()) { out.write(payload.toString().getBytes(StandardCharsets.UTF_8)); }
                int code=connection.getResponseCode();
                InputStream stream=code>=200&&code<300?connection.getInputStream():connection.getErrorStream();
                StringBuilder responseText=new StringBuilder();
                try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))) {
                    String line; while((line=reader.readLine())!=null)responseText.append(line);
                }
                if(code<200||code>=300)throw new Exception("সার্ভার HTTP "+code);
                JSONObject result=new JSONObject(responseText.toString());
                String answer=result.optString("answer","").trim();
                if(answer.isEmpty())throw new Exception("AI থেকে খালি উত্তর এসেছে");
                runOnUiThread(()->{addMessage(answer,false); sendButton.setEnabled(true); sendButton.setText("➤");});
            } catch(Exception e) {
                runOnUiThread(()->{addMessage("AI সার্ভারে সংযোগ হয়নি। সার্ভারের ঠিকানা ও সার্ভার চালু আছে কি না পরীক্ষা করো।",false); sendButton.setEnabled(true); sendButton.setText("➤");});
            } finally { if(connection!=null)connection.disconnect(); }
        });
    }

    private void showChat() {
        base("🤖 NUR AI"); messageList=column(); messageScroll=new ScrollView(this); messageScroll.setFillViewport(true); messageScroll.setClipToPadding(false);
        renderMessages();
        TextView disclaimer=text("AI উত্তর পেতে সেটিংস থেকে নিরাপদ HTTPS সার্ভার সংযুক্ত করো। সার্ভার ছাড়া অ্যাপ কোনো বানানো উত্তর দেখাবে না।",14,Color.LTGRAY,false); disclaimer.setGravity(Gravity.START);
        disclaimer.setBackground(shape(Color.rgb(15,35,22),0,18)); messageList.addView(disclaimer);
        messageScroll.addView(messageList); root.addView(messageScroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout composerRow=new LinearLayout(this); composerRow.setGravity(Gravity.CENTER_VERTICAL); composerRow.setPadding(0,8,0,8);
        composer=new EditText(this); composer.setSingleLine(false); composer.setMinLines(1); composer.setMaxLines(5); composer.setTextSize(19); composer.setPadding(16,12,16,12); composer.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); composer.setImeOptions(EditorInfo.IME_ACTION_SEND); composer.setHint("মেসেজ লিখুন…");
        composer.setHintTextColor(Color.LTGRAY); composer.setTextColor(Color.WHITE); composer.setIncludeFontPadding(true); composer.setBackground(shape(PANEL,GREEN,28));
        composerRow.addView(composer,new LinearLayout.LayoutParams(0,-2,1));
        sendButton=button("➤"); sendButton.setTextSize(20); sendButton.setMinHeight(60); sendButton.setOnClickListener(v->{String value=composer.getText().toString().trim(); if(!value.isEmpty())sendToAI(value);});
        LinearLayout.LayoutParams sendParams=new LinearLayout.LayoutParams(64,60); sendParams.setMargins(8,0,0,0); composerRow.addView(sendButton,sendParams); root.addView(composerRow); nav(1);
    }
}
