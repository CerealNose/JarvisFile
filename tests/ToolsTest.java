package dev.jarvis.files;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.CancellationException;

public class ToolsTest {
    static void require(boolean ok){if(!ok)throw new AssertionError();}
    static File put(File dir,String name,int... values)throws IOException{
        File f=new File(dir,name);
        byte[] bytes=new byte[values.length];
        for(int i=0;i<values.length;i++)bytes[i]=(byte)values[i];
        Files.write(f.toPath(),bytes);return f;
    }
    public static void main(String[] args)throws Exception{
        File base=Files.createTempDirectory("jarvis-tools").toFile();
        try{
            File docs=new File(base,"docs"),more=new File(docs,"more"),bin=new File(base,Ops.BIN);
            require(more.mkdirs()&&bin.mkdir());
            File first=put(base,"first.txt",65,66,67);
            put(more,"second",65,66,67);put(docs,"different",65,66,68);
            put(bin,"trash",65,66,67);put(base,"empty");put(more,"empty2");
            File secret=put(docs,".hidden",65,66,67);
            if(!secret.isHidden())Files.setAttribute(secret.toPath(),"dos:hidden",true);
            FileTools.Report r=FileTools.scan(base,false,true,s->{});
            require(r.matches.size()==1&&r.extra==3&&r.matches.get(0).files.size()==2);
            require(FileTools.scan(base,true,true,s->{}).extra==6);
            r=FileTools.scan(base,false,false,s->{});
            require(r.count==5&&r.total==9&&r.folders.get(docs)==6&&r.largest.size()==5);
            String text="Café\r\n☀";
            FileTools.save(first,"ABC",text);
            require(text.equals(FileTools.read(first)));
            OpsTest.rejects(()->FileTools.save(first,"ABC","lost update"));
            require(text.equals(FileTools.read(first)));
            OpsTest.rejects(()->FileTools.read(put(base,"binary",0)));
            OpsTest.rejects(()->FileTools.read(put(base,"bad",255)));
            OpsTest.rejects(()->FileTools.save(first,text,new String(new char[FileTools.LIMIT+1]).replace((char)0,'a')));
            require(text.equals(FileTools.read(first)));
            Thread.currentThread().interrupt();
            try{FileTools.scan(base,false,true,s->{});throw new AssertionError();}
            catch(CancellationException expected){Thread.interrupted();}
            System.out.println("Analysis, duplicate, cancellation and text checks passed");
        }finally{Ops.remove(base);}
    }
}
