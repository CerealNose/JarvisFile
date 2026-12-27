package dev.jarvis.files;

import android.app.*;
import android.os.*;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

public class Editor extends Activity {
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    EditText field;
    Button save;
    TextView notice;
    String original;
    File file;
    boolean saving;

    protected void onCreate(Bundle state){
        super.onCreate(state);
        file=new File(getIntent().getStringExtra("path"));
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
            v.setPadding(a.left+24,a.top+12,a.right+24,a.bottom);return i;
        });
        getWindow().setDecorFitsSystemWindows(false);
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button close=new Button(this);close.setText("Close");close.setOnClickListener(v->onBackPressed());
        header.addView(close);
        TextView name=new TextView(this);name.setText(file.getName());name.setTextSize(17);name.setMaxLines(2);
        header.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        save=new Button(this);save.setText("Save");save.setEnabled(false);
        save.setOnClickListener(v->write());header.addView(save);page.addView(header);
        notice=new TextView(this);notice.setText("Opening…");notice.setTextColor(Main.MINT);page.addView(notice);
        field=new EditText(this);field.setGravity(Gravity.TOP|Gravity.START);
        field.setTypeface(Typeface.MONOSPACE);field.setTextSize(16);field.setSaveEnabled(false);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setEnabled(false);page.addView(field,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(page);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::onBackPressed);
        worker.submit(()->{
            try{
                String text=FileTools.read(file);
                runOnUiThread(()->{
                    original=text;field.setText(text);field.setEnabled(true);save.setEnabled(true);
                    notice.setText("UTF-8  ·  512 KiB maximum");
                });
            }catch(IOException e){runOnUiThread(()->notice.setText(e.getMessage()));}
        });
    }
    void write(){
        String next=field.getText().toString();
        if(original==null||saving)return;
        if(next.equals(original)){finish();return;}
        saving=true;save.setEnabled(false);field.setEnabled(false);notice.setText("Saving…");
        worker.submit(()->{
            try{
                FileTools.save(file,original,next);
                runOnUiThread(()->{Toast.makeText(this,"Saved",Toast.LENGTH_SHORT).show();finish();});
            }catch(Exception e){
                runOnUiThread(()->{saving=false;save.setEnabled(true);field.setEnabled(true);notice.setText(e.getMessage());});
            }
        });
    }
    public void onBackPressed(){
        if(saving)return;
        if(original==null||original.contentEquals(field.getText()))finish();
        else new AlertDialog.Builder(this).setMessage("Discard unsaved edits?")
            .setNegativeButton("Keep editing",null).setPositiveButton("Discard",(d,i)->finish()).show();
    }
    protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
