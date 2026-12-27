package dev.jarvis.files;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;
public class OpsTest {
    interface Task {void run()throws IOException;}
    static void rejects(Task t)throws IOException{
        try{t.run();throw new AssertionError("Expected rejection");}catch(IOException expected){}
    }
    public static void main(String[] args)throws IOException{
        File base=Files.createTempDirectory("jarvis-test").toFile();
        try{
            File folder=Ops.child(base,"photos");
            Files.createDirectory(folder.toPath());
            File note=Ops.child(folder,"hello.txt");
            byte[] data={7,0,5};
            Files.write(note.toPath(),data);
            rejects(()->Ops.child(folder,"hello.txt"));
            rejects(()->Ops.child(folder,"../bad"));
            rejects(()->Ops.copy(folder,new File(folder,"nested")));
            File dup=Ops.child(base,"duplicate");
            Ops.copy(folder,dup);
            File moved=Ops.child(base,"moved");
            Ops.move(dup,moved);
            if(dup.exists()||!new File(moved,"hello.txt").exists())throw new AssertionError();
            File archive=Ops.child(base,"data.zip");
            Ops.zip(Arrays.asList(folder,moved),archive);
            File output=Ops.child(base,"extracted");
            Ops.extract(archive,output);
            if(!Arrays.equals(data,Files.readAllBytes(new File(output,"photos/hello.txt").toPath())))throw new AssertionError();
            File unsafe=Ops.child(base,"unsafe.zip");
            try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(unsafe))){
                z.putNextEntry(new ZipEntry("../escape"));
                z.write(data);
            }
            File target=Ops.child(base,"target");
            rejects(()->Ops.extract(unsafe,target));
            if(target.exists()||new File(base,"escape").exists())throw new AssertionError();
        }finally{Ops.remove(base);}
        if(base.exists())throw new AssertionError();
        System.out.println("File operation checks passed");
    }
}
