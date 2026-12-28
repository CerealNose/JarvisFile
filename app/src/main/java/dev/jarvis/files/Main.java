package dev.jarvis.files;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.os.storage.*;
import android.provider.Settings;
import android.text.*;
import android.text.format.Formatter;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;

public class Main extends Activity {
    static final int BG=0xff10151e,PANEL=0xff1b2432,INK=0xfff2f6ff,SOFT=0xffa3b3ca,MINT=0xff60e1c5,GOLD=0xffffc470;
    String[] tabs={"Browse","Recent","Starred","Trash"};
    String[] types={"Images","Videos","Audio","Docs","ZIP","Large"};
    String[] sorts={"Name A–Z","Newest first","Largest first"};
    SharedPreferences prefs,trash;
    ArrayList<File> roots=new ArrayList<>(),items=new ArrayList<>(),clip=new ArrayList<>();
    LinkedHashSet<File> selected=new LinkedHashSet<>();
    File root,dir;
    int tab,category=-1,sort,version;
    boolean tv;
    Drawable focusStyle(int base){
        StateListDrawable d=new StateListDrawable();
        GradientDrawable focus=shape(0xff244956,10);
        focus.setStroke(dp(3),MINT);
        d.addState(new int[]{android.R.attr.state_focused},focus);
        d.addState(new int[]{android.R.attr.state_pressed},shape(0xff386456,10));
        d.addState(new int[]{},shape(base,10));return d;
    }
    void storageSettings(){
        Intent[] pages={
            new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())),
            new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
            new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())),
            new Intent(Settings.ACTION_SETTINGS)
        };
        for(Intent page:pages)try{startActivity(page);return;}
        catch(ActivityNotFoundException|SecurityException ignored){}
        toast("In Settings, allow All files access for Jarvis Files.");
    }
    boolean hidden,grid,cut,busy;
    String query="";
    LinearLayout screen,body;
    GridView list;
    TextView status;
    ExecutorService io=Executors.newSingleThreadExecutor(),photos=Executors.newFixedThreadPool(2);
    Future<?> scan;
    android.util.LruCache<String,Bitmap> thumbs=new android.util.LruCache<>(48);
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    String size(long n){return Formatter.formatFileSize(this,n);}
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    LinearLayout box(boolean vertical){
        LinearLayout b=new LinearLayout(this); b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);return b;
    }
    void flex(LinearLayout p,View v){
        boolean vertical=p.getOrientation()==1;
        p.addView(v,new LinearLayout.LayoutParams(vertical?-1:0,vertical?0:-2,1));
    }
    TextView label(String s,int sp,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(sp);
        t.setPadding(dp(8),dp(6),dp(8),dp(6));t.setGravity(Gravity.CENTER_VERTICAL);
        t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
        if(sp>=18)t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    TextView action(String s,Runnable r){
        TextView t=label(s,14,MINT);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(46));
        t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x405ee5ce),null,shape(-1,12)));
        if(tv){t.setFocusable(true);t.setBackground(focusStyle(0));}
        t.setOnClickListener(v->{if(!busy)r.run();});return t;
    }
    void bar(LinearLayout b){b.setBackground(shape(PANEL,16));body.addView(b);}
    protected void onCreate(Bundle state){
        super.onCreate(state);
        tv=(getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_TYPE_MASK)
            ==android.content.res.Configuration.UI_MODE_TYPE_TELEVISION || getPackageManager().hasSystemFeature("android.software.leanback");
        prefs=getSharedPreferences("settings",0);trash=getSharedPreferences("trash",0);
        hidden=prefs.getBoolean("hidden",false);grid=prefs.getBoolean("grid",tv);sort=prefs.getInt("sort",0);
        screen=box(true);screen.setBackgroundColor(BG);
        getWindow().setDecorFitsSystemWindows(false);
        screen.setOnApplyWindowInsetsListener((v,i)->{
            Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            if(tv){v.setPadding(a.left+dp(32),a.top+dp(20),a.right+dp(32),a.bottom+dp(20));return i;}
            v.setPadding(a.left+dp(12),a.top+dp(6),a.right+dp(12),a.bottom+dp(6));return i;
        });
        setContentView(screen);
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::onBackPressed);
    }
    protected void onResume(){
        super.onResume();
        if(busy)return;
        roots.clear();
        for(StorageVolume v:getSystemService(StorageManager.class).getStorageVolumes()){
            File f=v.getDirectory();if(f!=null && Environment.MEDIA_MOUNTED.equals(v.getState()))roots.add(f);
        }
        if(roots.isEmpty())roots.add(Environment.getExternalStorageDirectory());
        if(!roots.contains(root)){root=roots.get(0);dir=root;}
        render();
    }
    protected void onDestroy(){version++;if(analysis!=null)analysis.cancel(true);if(scan!=null)scan.cancel(true);io.shutdown();photos.shutdownNow();super.onDestroy();}
    boolean home(){return tab==0 && category<0 && query.isEmpty() && dir.equals(root);}
    void go(int t){
        tab=t;dir=root;query="";category=-1;selected.clear();render();
    }
    void folder(File f){
        for(File r:roots)if(f.equals(r)||f.getPath().startsWith(r+"/"))root=r;
        dir=f;tab=0;category=-1;query="";selected.clear();render();
    }
    public void onBackPressed(){
        if(busy){toast("Operation in progress");return;}
        if(!selected.isEmpty()){selected.clear();render();}
        else if(!query.isEmpty()||category>=0)folder(dir);
        else if(tab!=0)go(0);
        else if(!dir.equals(root))folder(dir.getParentFile());
        else moveTaskToBack(true);
    }
    void render(){
        if(isDestroyed())return;
        int token=++version;
        if(scan!=null)scan.cancel(true);
        screen.removeAllViews();body=box(true);flex(screen,body);
        LinearLayout top=box(false);body.addView(top);
        if(!home()||!selected.isEmpty())top.addView(action(selected.isEmpty()?"‹ Back":"Clear",this::onBackPressed));
        String title=home()?"Jarvis Files":tab!=0?tabs[tab]:category>=0?types[category]:!query.isEmpty()?query:dir.getName();
        if(selected.isEmpty())flex(top,label(title,home()?25:19,INK));
        if(!Environment.isExternalStorageManager()){
            TextView info=label("Manage your shared storage\n\nAllow All files access to browse, organize and restore files on this device. Android still protects private app folders. Opening or sharing a file lets another app read it.",17,SOFT);
            info.setSingleLine(false);body.addView(info);
            body.addView(action("Privacy policy",this::privacy));
            TextView settings=action("Open storage settings",this::storageSettings);
            body.addView(settings);if(tv)settings.requestFocus();return;
        }
        if(selected.isEmpty()){
            top.addView(action("Search",()->input("Search this folder and subfolders",query,s->{query=s;category=-1;tab=0;render();})));
            top.addView(action("More",this::options));
        }else{
            top.addView(action("All",()->{selected.addAll(items);render();}));
            top.addView(action(selected.size()+" selected - Actions",()->actions(new ArrayList<>(selected))));
        }
        if(tv && home() && selected.isEmpty()){
            LinearLayout shortcuts=box(false);bar(shortcuts);
            flex(shortcuts,action("Storage  /  "+size(root.getUsableSpace())+" free",this::volumes));
            for(String n:new String[]{"Download","Movies","Music","Pictures"}){
                File f=new File(root,n);
                flex(shortcuts,action(n.equals("Download")?"Downloads":n,()->{
                    if(f.isDirectory())folder(f);else toast("Folder unavailable");
                }));
            }
            flex(shortcuts,action("Filter",()->new AlertDialog.Builder(this).setTitle("File type")
                .setItems(types,(d,i)->{category=i;render();}).show()));
        }else if(home() && selected.isEmpty()){
            LinearLayout card=box(true);bar(card);card.setPadding(dp(8),dp(6),dp(8),dp(8));
            long total=root.getTotalSpace(),free=root.getUsableSpace();
            LinearLayout line=box(false);card.addView(line);
            flex(line,label(root.equals(Environment.getExternalStorageDirectory())?"Internal storage":root.getName(),17,INK));
            line.addView(action(size(free)+" free ▾",this::volumes));
            ProgressBar meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            meter.setProgress((int)(100*(total-free)/Math.max(1,total)));card.addView(meter,-1,dp(12));
            LinearLayout quick=box(false);card.addView(quick);
            for(String name:new String[]{"Download","DCIM","Documents"}){
                File f=new File(root,name);
                flex(quick,action(name.equals("Download")?"Downloads":name,()->{if(f.isDirectory())folder(f);else toast("Folder unavailable");}));
            }
            LinearLayout tools=box(false);body.addView(tools);
            flex(tools,action("Storage analysis",()->analyze(false)));
            flex(tools,action("Find duplicates",()->analyze(true)));
            HorizontalScrollView hs=new HorizontalScrollView(this);LinearLayout cats=box(false);hs.addView(cats);body.addView(hs);
            for(int i=0;i<types.length;i++){
                int k=i; TextView t=action(types[i],()->{category=k;render();});t.setTextColor(GOLD);cats.addView(t);
            }
        }
        LinearLayout row=box(false);body.addView(row);
        status=label("Loading…",13,SOFT);flex(row,status);
        row.addView(action(grid?"List":"Grid",()->{grid=!grid;prefs.edit().putBoolean("grid",grid).apply();render();}));
        if(tab==0 && category<0 && query.isEmpty())row.addView(action("+ New",this::create));
        list=new GridView(this);list.setNumColumns(grid?GridView.AUTO_FIT:1);list.setColumnWidth(dp(tv?176:138));
        if(tv){
            GradientDrawable border=shape(0x155efadd,13);border.setStroke(dp(3),MINT);
            list.setSelector(border);list.setDrawSelectorOnTop(true);
            list.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            list.setOnFocusChangeListener((v,focused)->((GridView)v).setDrawSelectorOnTop(focused));
        }
        list.setVerticalSpacing(dp(5));list.setHorizontalSpacing(dp(5));flex(body,list);
        list.setOnItemClickListener((p,v,i,id)->{
            if(busy)return;
            File f=items.get(i);
            if(!selected.isEmpty())toggle(f);
            else if(tv || tab==3)actions(Collections.singletonList(f));
            else if(f.isDirectory())folder(f);
            else if(f.getName().toLowerCase(Locale.ROOT).endsWith(".zip"))actions(Collections.singletonList(f));
            else open(f,false);
        });
        list.setOnItemLongClickListener((p,v,i,id)->{if(!busy)toggle(items.get(i));return true;});
        if(!clip.isEmpty()){
            LinearLayout paste=box(false);bar(paste);flex(paste,action((cut?"Move ":"Copy ")+clip.size()+" here",this::paste));
            paste.addView(action("Cancel",()->{clip.clear();render();}));
        }
        LinearLayout nav=box(false);screen.addView(nav);
        for(int i=0;i<tabs.length;i++){
            int k=i;TextView t=action(tabs[i],()->go(k));t.setTextColor(i==tab?MINT:SOFT);
            if(i==tab)t.setBackground(tv?focusStyle(0xff203b3f):shape(0xff203b3f,14));flex(nav,t);
        }
        if(tv)row.addView(label("OK for options",13,SOFT));
        View initialFocus=screen.findFocus();
        load(token,initialFocus);
    }
    Set<String> stars(){return new HashSet<>(prefs.getStringSet("stars",Collections.emptySet()));}
    void load(int token,View initialFocus){
        File start=dir;int mode=tab,filter=category,order=sort;boolean dots=hidden;
        String term=query.toLowerCase(Locale.ROOT);
        scan=io.submit(()->{
            ArrayList<File> found=new ArrayList<>();
            boolean recursive=mode==1||filter>=0||!term.isEmpty();
            String error=null;
            if(mode>=2){
                for(String path:mode==2?stars():trash.getAll().keySet()){
                    File f=new File(path);if(f.exists())found.add(f);
                }
            }else{
                ArrayDeque<File> queue=new ArrayDeque<>();queue.add(start);
                while(!queue.isEmpty()){
                    File current=queue.remove();File[] files=current.listFiles();
                    if(files==null){if(current.equals(start))error="Access restricted or unavailable";continue;}
                    for(File f:files){
                        if(Thread.currentThread().isInterrupted())return;
                        if(f.getName().equalsIgnoreCase(Ops.BIN)||(!dots&&f.isHidden())||Files.isSymbolicLink(f.toPath()))continue;
                        if(f.isDirectory()){
                            if(recursive)queue.add(f);
                            if(mode==1||filter>=0)continue;
                        }
                        if(!term.isEmpty()&&!f.getName().toLowerCase(Locale.ROOT).contains(term))continue;
                        if(filter>=0){
                            String m=Reader.mime(f);
                            if(!(filter==0&&m.startsWith("image/")||filter==1&&m.startsWith("video/")||
                              filter==2&&m.startsWith("audio/")||filter==3&&(m.startsWith("text/")||m.matches(".*(pdf|office|msword|excel|powerpoint|opendocument).*"))||
                              filter==4&&f.getName().toLowerCase(Locale.ROOT).endsWith(".zip")||filter==5&&f.length()>=104857600))continue;
                        }
                        found.add(f);
                    }
                }
            }
            Map<File,Long> keys=new HashMap<>();
            for(File f:found){
                if(Thread.currentThread().isInterrupted())return;
                keys.put(f,f.isDirectory()?Long.MIN_VALUE:mode==1||order==1?-f.lastModified():order==2?-f.length():0L);
            }
            found.sort(Comparator.comparingLong((File f)->keys.get(f)).thenComparing(File::getName,String.CASE_INSENSITIVE_ORDER));
            if(mode==1&&found.size()>150)found.subList(150,found.size()).clear();
            String problem=error;
            runOnUiThread(()->{
                if(token!=version)return;
                items=found;status.setText(problem!=null?problem:items.isEmpty()?"Nothing here":items.size()+(items.size()==1?" item  ·  ":" items  ·  ")+(mode==1?"Latest":filter==5?"100 MiB+":sorts[order]));
                list.setAdapter(new Rows());
                if(tv && !items.isEmpty() && screen.findFocus()==initialFocus)list.requestFocus();
                list.setSelection(Math.min(restorePosition,Math.max(0,items.size()-1)));restorePosition=0;
            });
        });
    }
    class Rows extends BaseAdapter{
        Set<String> fav=stars();
        public int getCount(){return items.size();}
        public File getItem(int i){return items.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View old,ViewGroup p){
            File f=getItem(i); boolean folder=f.isDirectory(),marked=selected.contains(f);
            LinearLayout row=box(grid);row.setPadding(dp(8),dp(7),dp(8),dp(7));
            row.setBackground(shape(marked?0xff214842:PANEL,13));if(grid)row.setGravity(Gravity.CENTER);
            String mime=Reader.mime(f),name=f.getName();
            int j=name.lastIndexOf('.');
            String ext=j<0||j==name.length()-1?"FILE":name.substring(j+1,Math.min(j+5,name.length())).toUpperCase(Locale.ROOT);
            FrameLayout tile=new FrameLayout(Main.this);
            TextView icon=label(marked?"✓":folder?"DIR":ext,12,folder?GOLD:MINT);
            icon.setPadding(0,0,0,0);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(folder?0xff40352b:0xff223d43,11));
            if(folder&&!marked){icon.setText("");icon.setBackgroundResource(R.drawable.folder);} tile.addView(icon);row.addView(tile,dp(grid?62:46),dp(grid?62:46));
            if(!marked&&!folder&&mime.startsWith("image/")){
                ImageView img=new ImageView(Main.this);tile.addView(img);img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                String key=f.getPath()+":"+f.lastModified();Bitmap cached=thumbs.get(key);
                if(cached!=null)img.setImageBitmap(cached);
                else photos.submit(()->{
                    try{
                        Bitmap b=android.media.ThumbnailUtils.createImageThumbnail(f,new android.util.Size(180,180),null);
                        thumbs.put(key,b);img.post(()->img.setImageBitmap(b));
                    }catch(Exception ignored){}
                });
            }
            LinearLayout words=box(true);
            TextView title=label((fav.contains(f.getPath())?"★  ":"")+name,15,INK);
            TextView meta=label((folder?"Folder":size(f.length()))+"  ·  "+android.text.format.DateFormat.format("dd MMM yy",f.lastModified()),12,SOFT);
            title.setPadding(dp(9),dp(3),0,0);meta.setPadding(dp(9),dp(3),0,dp(3));words.addView(title);words.addView(meta);
            if(grid){row.addView(words,-1,-2);title.setGravity(Gravity.CENTER);meta.setGravity(Gravity.CENTER);}
            else flex(row,words);
            if(tv)return row;
            TextView more=action("•••",()->actions(Collections.singletonList(f)));more.setFocusable(false);more.setMinHeight(dp(grid?30:44));row.addView(more);
            return row;
        }
    }
    int restorePosition;
    void toggle(File f){
        int pos=tv?Math.max(0,items.indexOf(f)):list.getFirstVisiblePosition();
        if(!selected.add(f))selected.remove(f);
        render();restorePosition=pos;
    }
    void menu(String title,LinkedHashMap<String,Runnable> map){
        new AlertDialog.Builder(this).setTitle(title).setItems(map.keySet().toArray(new String[0]),
            (d,i)->new ArrayList<>(map.values()).get(i).run()).show();
    }
    void volumes(){
        LinkedHashMap<String,Runnable> map=new LinkedHashMap<>();
        for(File f:roots)map.put(f.getPath(),()->folder(f));
        menu("Storage",map);
    }
    void support(){
        String email="jarvisapps.uk@gmail.com";
        new AlertDialog.Builder(this).setTitle("Support Jarvis Files")
            .setMessage("Jarvis Files is free and ad-free. If you’d like to leave a voluntary tip, email Jarvis Pocket Works to ask how. Tips do not unlock features.\n\n"+email)
            .setNegativeButton("Close",null).setPositiveButton("Ask about tipping",(dialog,which)->{
                Intent mail=new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:"+email+
                    "?subject="+Uri.encode("Supporting Jarvis Files")+"&body="+Uri.encode("How can I leave a one-time tip for Jarvis Files?")));
                try{startActivity(mail);}catch(ActivityNotFoundException e){toast("Email "+email);}
            }).show();
    }
    void privacy(){
        new AlertDialog.Builder(this).setTitle("Jarvis Files privacy policy")
            .setMessage(R.string.privacy).setPositiveButton("Close",null).show();
    }
    Future<?> analysis;
    void analyze(boolean duplicates){
        final File start=dir;
        boolean dots=hidden;
        String heading=duplicates?"Duplicate files":"Storage analysis";
        AlertDialog wait=new AlertDialog.Builder(this).setTitle(heading).setMessage("Scanning "+start)
            .setNegativeButton("Cancel",(d,i)->d.cancel()).create();
        wait.setOnCancelListener(d->{if(analysis!=null)analysis.cancel(true);});
        wait.show();
        analysis=io.submit(()->{
            try{
                FileTools.Report report=FileTools.scan(start,dots,duplicates,msg->runOnUiThread(()->{
                    if(wait.isShowing())wait.setMessage(msg);
                }));
                runOnUiThread(()->{
                    if(isDestroyed()||!wait.isShowing())return;
                    wait.dismiss();
                    showReport(start,report,duplicates,dots);
                });
            }catch(CancellationException ignored){}
            catch(Exception e){runOnUiThread(()->{if(!isDestroyed()){wait.dismiss();toast("Scan failed · "+e.getMessage());}});}
        });
    }
    void showReport(File start,FileTools.Report r,boolean duplicates,boolean dots){
        ArrayList<String> labels=new ArrayList<>();
        ArrayList<Runnable> links=new ArrayList<>();
        String summary=r.count+" files  ·  "+size(r.total)+" scanned";
        if(duplicates){
            summary=r.matches.size()+" groups  ·  "+size(r.extra)+" extra copies";
            for(FileTools.Group group:r.matches){
                labels.add(group.files.size()+" × "+size(group.bytes)+"   ·   "+size(group.extra())+" extra\n"+group.files.get(0).getName());
                links.add(()->{
                    String[] paths=new String[group.files.size()];
                    for(int i=0;i<paths.length;i++)paths[i]=group.files.get(i).getPath();
                    new AlertDialog.Builder(this).setTitle("Matching files · choose one to review")
                        .setItems(paths,(dialog,i)->review(group.files.get(i)))
                        .setNegativeButton("Back",(d,i)->showReport(start,r,true,dots)).show();
                });
            }
        }else{
            List<Map.Entry<File,Long>> folders=new ArrayList<>(r.folders.entrySet());
            folders.sort((a,b)->Long.compare(b.getValue(),a.getValue()));
            for(Map.Entry<File,Long> pair:folders){
                File f=pair.getKey();
                labels.add((f.equals(start)?"Files in this folder":f.getName()+"/")+"\n"+size(pair.getValue())+"   ·   "+
                    Math.round(100.0*pair.getValue()/Math.max(1,r.total))+"%");
                links.add(()->folder(f));
            }
            List<File> big=new ArrayList<>(r.largest);
            big.sort(Comparator.comparingLong(File::length).reversed());
            for(File f:big){
                labels.add(size(f.length())+"  ·  "+f.getName()+"\n"+f.getParent());
                links.add(()->review(f));
            }
        }
        LinearLayout content=box(true);
        TextView sub=label(start+"\n"+(duplicates?"Non-empty files with matching contents. Review before deleting.":"Folder totals followed by the 10 largest files.")+
            "\n"+(dots?"Includes hidden files":"Excludes hidden files")+" · excludes Trash · "+r.skipped+" skipped",13,SOFT);
        sub.setSingleLine(false);content.addView(sub);
        ListView results=new ListView(this);
        results.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,labels){
            public View getView(int pos,View recycled,ViewGroup parent){
                TextView t=label(getItem(pos),15,INK);t.setSingleLine(false);t.setMinHeight(dp(60));return t;
            }
        });
        content.addView(results,-1,dp(320));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(summary).setView(content).setNegativeButton("Close",null).create();
        results.setOnItemClickListener((p,v,i,id)->{dialog.dismiss();links.get(i).run();});
        dialog.show();
    }
    void review(File f){
        if(!f.isFile()){toast("File no longer available");return;}
        LinkedHashMap<String,Runnable> choices=new LinkedHashMap<>();
        choices.put("Show folder",()->folder(f.getParentFile()));
        choices.put("File actions",()->actions(Collections.singletonList(f)));
        menu(f.getPath(),choices);
    }
    void edit(File f){
        startActivity(new Intent(this,Editor.class).putExtra("path",f.getPath()));
    }

    void options(){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        if(tab==0){
            m.put("Analyze this folder",()->analyze(false));
            m.put("Find duplicates here",()->analyze(true));
        }
        m.put("Choose storage",this::volumes);
        m.put("Sort by",()->new AlertDialog.Builder(this).setItems(sorts,(d,i)->{sort=i;prefs.edit().putInt("sort",i).apply();render();}).show());
        m.put(hidden?"Hide hidden files":"Show hidden files",()->{hidden=!hidden;prefs.edit().putBoolean("hidden",hidden).apply();render();});
        m.put("Select all",()->{selected.addAll(items);render();});
        m.put("Refresh",this::render);
        m.put("Support Jarvis Files",this::support);
        m.put("Privacy policy",this::privacy);
        menu("View options",m);
    }
    void input(String title,String initial,java.util.function.Consumer<String> callback){
        EditText e=new EditText(this);e.setSingleLine();e.setText(initial);e.selectAll();
        new AlertDialog.Builder(this).setTitle(title).setView(e).setNegativeButton("Cancel",null)
            .setPositiveButton("OK",(d,i)->callback.accept(e.getText().toString().trim())).show();
    }
    void confirm(String msg,Runnable done){
        new AlertDialog.Builder(this).setMessage(msg).setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,i)->done.run()).show();
    }
    interface Job{void run()throws Exception;}
    void work(Job job){
        busy=true;if(scan!=null)scan.cancel(true);
        status.setText("Working…");
        io.submit(()->{
            String result="Done";
            try{job.run();}catch(Exception e){result="Stopped · "+e.getMessage();}
            String msg=result;
            runOnUiThread(()->{busy=false;selected.clear();if(!isDestroyed()){toast(msg);render();}});
        });
    }
    void create(){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        m.put("Folder",()->input("Folder name","",n->work(()->Files.createDirectory(Ops.child(dir,n).toPath()))));
        m.put("Text document",()->input("New text document","note.txt",n->{
            try{File f=Ops.child(dir,n);Files.createFile(f.toPath());edit(f);}
            catch(IOException e){toast(e.getMessage());}
        }));
        m.put("Empty file",()->input("File name","note.txt",n->work(()->Files.createFile(Ops.child(dir,n).toPath()))));
        menu("Create",m);
    }
    void open(File f,boolean share){
        try{
            Uri uri=Reader.uri(f);Intent intent=new Intent(share?Intent.ACTION_SEND:Intent.ACTION_VIEW);
            if(share){intent.setType(Reader.mime(f));intent.putExtra(Intent.EXTRA_STREAM,uri);}
            else intent.setDataAndType(uri,Reader.mime(f));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri(f.getName(),uri));
            startActivity(share?Intent.createChooser(intent,"Share"):intent);
        }catch(Exception e){toast("No compatible app available");}
    }
    void paste(){
        if(tab!=0||category>=0||!query.isEmpty()){toast("Browse to a destination folder first");return;}
        work(()->{
            for(File f:new ArrayList<>(clip)){
                File dst=Ops.child(dir,f.getName());
                if(cut)Ops.move(f,dst);else Ops.copy(f,dst);
                clip.remove(f);
            }
        });
    }
    void discard(File f)throws IOException{
        for(File r:roots)if(f.getPath().startsWith(r+"/")){
            File bin=new File(r,Ops.BIN);
            if(Files.isSymbolicLink(bin.toPath()))throw new IOException("Invalid trash folder");
            File slot=new File(bin,UUID.randomUUID().toString());
            if(!slot.mkdirs())throw new IOException("Cannot create trash folder");
            File dst=new File(slot,f.getName());
            if(!trash.edit().putString(dst.getPath(),f.getPath()).commit())throw new IOException("Cannot record original path");
            Ops.move(f,dst);return;
        }
        throw new IOException("Storage unavailable");
    }
    void finishTrash(File f,boolean restore)throws IOException{
        String path=trash.getString(f.getPath(),null);
        if(path==null)throw new IOException("Missing original path");
        if(restore){
            File old=new File(path);
            if(!old.getParentFile().isDirectory())throw new IOException("Recreate original folder: "+old.getParent());
            Ops.move(f,Ops.child(old.getParentFile(),old.getName()));
        }else Ops.remove(f);
        trash.edit().remove(f.getPath()).commit();f.getParentFile().delete();
    }
    void actions(List<File> a){
        File f=a.get(0);boolean one=a.size()==1;
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        if(tv && one && selected.isEmpty()){
            if(tab!=3 && f.isDirectory())m.put("Open folder",()->folder(f));

            m.put("Select for multiple actions",()->toggle(f));
        }
        if(tab==3){
            m.put("Restore",()->work(()->{for(File x:a)finishTrash(x,true);}));
            m.put("Delete permanently",()->confirm("Permanently delete "+a.size()+" item(s) and their contents? This cannot be undone.",()->work(()->{for(File x:a)finishTrash(x,false);})));
        }else{
            if(one&&!f.isDirectory()){
                if(Reader.mime(f).startsWith("text/")||f.getName().toLowerCase(Locale.ROOT).matches(".*[.](txt|md|csv|json|xml|log|ini|yaml|yml|java|kt|js|py|css|html|conf|properties)"))
                    m.put("Edit text",()->edit(f));
                m.put("Open with",()->open(f,false));
                m.put("Share",()->open(f,true));
                if(f.getName().toLowerCase(Locale.ROOT).endsWith(".zip"))
                    m.put("Extract beside ZIP",()->input("New folder",f.getName().substring(0,f.getName().length()-4),n->work(()->Ops.extract(f,Ops.child(f.getParentFile(),n)))));
            }
            for(boolean move:new boolean[]{false,true})m.put(move?"Move to…":"Copy to…",()->{
                clip=new ArrayList<>(a);cut=move;selected.clear();folder(f.getParentFile());
            });
            if(one)m.put("Rename",()->input("Rename",f.getName(),n->work(()->Ops.move(f,Ops.child(f.getParentFile(),n)))));
            Set<String> s=stars();boolean remove=s.contains(f.getPath());
            m.put(remove?"Remove from starred":"Add to starred",()->{
                for(File x:a)if(remove)s.remove(x.getPath());else s.add(x.getPath());
                prefs.edit().putStringSet("stars",s).apply();selected.clear();render();
            });
            m.put("Compress to ZIP",()->input("ZIP in "+f.getParent(),"Archive.zip",n->work(()->Ops.zip(a,Ops.child(f.getParentFile(),n.endsWith(".zip")?n:n+".zip")))));
            m.put("Move to trash",()->confirm("Move "+a.size()+" item(s) to trash? They will still occupy storage until permanently deleted.",()->work(()->{for(File x:a)discard(x);})));
        }
        if(one)m.put("Details",()->new AlertDialog.Builder(this).setTitle(f.getName()).setMessage(
            (tab==3?"Original location\n"+trash.getString(f.getPath(),""):f.getPath())+"\n\n"+(f.isDirectory()?"Folder":Reader.mime(f)+" · "+size(f.length()))+"\nModified "+new Date(f.lastModified())).setPositiveButton("Close",null).show());
        menu(one?f.getName():a.size()+" items",m);
    }
}
