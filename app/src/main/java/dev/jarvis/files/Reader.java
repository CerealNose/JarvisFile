package dev.jarvis.files;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.*;
import java.util.Locale;

public class Reader extends ContentProvider {
    static String mime(File f){
        String n=f.getName();
        int i=n.lastIndexOf('.');
        String t=i<0?null:MimeTypeMap.getSingleton().getMimeTypeFromExtension(n.substring(i+1).toLowerCase(Locale.ROOT));
        return t==null?"application/octet-stream":t;
    }
    static Uri uri(File f){
        return new Uri.Builder().scheme("content").authority("dev.jarvis.files.read").path(f.getAbsolutePath()).build();
    }
    private File file(Uri u){
        File f=new File(u.getPath());
        try {
            if(f.isFile() && f.getCanonicalPath().equals(f.getPath()) && f.getPath().startsWith("/storage/")) return f;
        }catch(IOException ignored){}
        throw new SecurityException("Unavailable file");
    }
    public boolean onCreate(){return true;}
    public String getType(Uri u){return mime(file(u));}
    public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        if(!"r".equals(mode)) throw new SecurityException();
        return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri u,String[] fields,String s,String[] args,String sort){
        File f=file(u);
        if(fields==null)fields=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor c=new MatrixCursor(fields);
        MatrixCursor.RowBuilder row=c.newRow();
        for(String k:fields)row.add(OpenableColumns.DISPLAY_NAME.equals(k)?f.getName():OpenableColumns.SIZE.equals(k)?Long.valueOf(f.length()):null);
        return c;
    }
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}

