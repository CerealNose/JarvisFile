package dev.jarvis.files;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.Files;

final class Ops {
    static final String BIN=".JarvisTrash";
    static File child(File dir,String name) throws IOException {
        if(name.trim().isEmpty() || name.equals(".") || name.equals("..") || name.contains("/") ||
           name.contains("\\") || name.equalsIgnoreCase(BIN) || name.indexOf(0)>=0)
            throw new IOException("Invalid or reserved name");
        File f=new File(dir,name);
        if(f.exists() || Files.isSymbolicLink(f.toPath())) throw new IOException(name+" already exists");
        return f;
    }
    static void check(File src,File dest) throws IOException {
        if(Files.isSymbolicLink(src.toPath()) || !src.exists()) throw new IOException("Unavailable: "+src);
        String from=src.getCanonicalPath().toLowerCase(Locale.ROOT);
        if(dest.getCanonicalPath().toLowerCase(Locale.ROOT).startsWith(from+File.separator))
            throw new IOException("Choose a location outside the selected folder");
    }
    static void move(File src,File dest) throws IOException {
        check(src,dest);
        Files.move(src.toPath(),dest.toPath());
    }
    static void remove(File f) throws IOException {
        if(f.isDirectory() && !Files.isSymbolicLink(f.toPath()))
            for(File c:list(f)) remove(c);
        Files.delete(f.toPath());
    }
    static File[] list(File f) throws IOException {
        File[] a=f.listFiles();
        if(a==null) throw new IOException("Can't read "+f);
        return a;
    }
    static void pump(InputStream in,OutputStream out,long[] remaining) throws IOException {
        byte[] b=new byte[65536];
        int n;
        while((n=in.read(b))!=-1){
            if(Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            if(remaining!=null && (remaining[0]-=n)<0) throw new IOException("Archive exceeds extraction limit");
            out.write(b,0,n);
        }
    }
    static void copy(File src,File dest) throws IOException {
        check(src,dest);
        if(src.isDirectory()) Files.createDirectory(dest.toPath());
        else Files.createFile(dest.toPath());
        try {
            if(src.isDirectory()){
                for(File c:list(src)) copy(c,child(dest,c.getName()));
            } else try(InputStream in=new FileInputStream(src); OutputStream out=new FileOutputStream(dest)){
                pump(in,out,null);
            }
            dest.setLastModified(src.lastModified());
        } catch(IOException e){ remove(dest); throw e; }
    }
    static void add(ZipOutputStream z,File f,String path) throws IOException {
        if(Files.isSymbolicLink(f.toPath())) throw new IOException("Link unsupported");
        z.putNextEntry(new ZipEntry(path+(f.isDirectory()?"/":"")));
        if(f.isDirectory()){
            z.closeEntry();
            for(File c:list(f)) add(z,c,path+"/"+c.getName());
        } else {
            try(InputStream in=new FileInputStream(f)){pump(in,z,null);}
            z.closeEntry();
        }
    }
    static void zip(List<File> files,File dest) throws IOException {
        for(File f:files) check(f,dest);
        Files.createFile(dest.toPath());
        try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(dest)))){
            for(File f:files) add(z,f,f.getName());
        } catch(IOException e){remove(dest);throw e;}
    }
    static void extract(File src,File dest) throws IOException {
        Files.createDirectory(dest.toPath());
        long[] limit={Math.min(4294967296L,dest.getUsableSpace()-33554432)};
        try(ZipFile zip=new ZipFile(src)){
            if(zip.size()>20000) throw new IOException("Too many entries");
            Enumeration<? extends ZipEntry> it=zip.entries();
            while(it.hasMoreElements()){
                ZipEntry entry=it.nextElement();
                String name=entry.getName();
                File f=new File(dest,name);
                if(name.startsWith("/") || name.contains("\\") || Arrays.asList(name.split("/")).contains("..") ||
                    !f.getCanonicalPath().startsWith(dest.getCanonicalPath()+File.separator))
                    throw new IOException("Unsafe archive path");
                Files.createDirectories((entry.isDirectory()?f:f.getParentFile()).toPath());
                if(!entry.isDirectory()){
                    Files.createFile(f.toPath());
                    try(InputStream in=zip.getInputStream(entry);OutputStream out=new FileOutputStream(f)){
                        pump(in,out,limit);
                    }
                }
            }
        } catch(IOException e){remove(dest);throw e;}
    }
}

