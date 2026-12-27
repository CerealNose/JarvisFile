package dev.jarvis.files;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.CancellationException;

final class FileTools {
    static final int LIMIT=512*1024;
    static String read(File file) throws IOException {
        if(!file.isFile() || Files.isSymbolicLink(file.toPath()))throw new IOException("Not a regular file");
        String error="Editor supports UTF-8 text up to 512 KiB";
        if(file.length()>LIMIT)throw new IOException(error);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=new FileInputStream(file)){
            byte[] block=new byte[8192];
            int n;
            while((n=in.read(block))!=-1){
                if(bytes.size()+n>LIMIT)throw new IOException(error);
                bytes.write(block,0,n);
            }
        }
        try{
            String s=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString();
            if(s.indexOf(0)>=0)throw new IOException(error);
            return s;
        }catch(java.nio.charset.CharacterCodingException invalid){throw new IOException(error);}
    }
    static void save(File file,String original,String edited)throws IOException{
        byte[] bytes=edited.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>LIMIT || edited.indexOf(0)>=0 || !new String(bytes,StandardCharsets.UTF_8).equals(edited))
            throw new IOException("Use valid UTF-8 text up to 512 KiB");
        Path tmp=Files.createTempFile(file.getParentFile().toPath(),".jf-",".tmp");
        try{
            try(FileOutputStream out=new FileOutputStream(tmp.toFile())){
                out.write(bytes);out.getFD().sync();
            }
            if(!read(file).equals(original))throw new IOException("File changed outside the editor. Copy your edits before closing.");
            Files.move(tmp,file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
    }
    static final class Group {
        final long bytes;
        final List<File> files=new ArrayList<>();
        Group(long bytes){this.bytes=bytes;}
        long extra(){return bytes*(files.size()-1);}
    }
    static final class Report {
        long total,extra;
        int count,skipped;
        final Map<File,Long> folders=new HashMap<>();
        final List<Group> matches=new ArrayList<>();
        final PriorityQueue<File> largest=new PriorityQueue<>(Comparator.comparingLong(File::length));
    }
    static void check(){if(Thread.currentThread().isInterrupted())throw new CancellationException();}
    static byte[] digest(File f)throws IOException{
        try(InputStream in=new FileInputStream(f)){
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            byte[] data=new byte[65536];
            int n;
            while((n=in.read(data))!=-1){check();hash.update(data,0,n);}
            return hash.digest();
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    static Report scan(File start,boolean dots,boolean duplicates,java.util.function.Consumer<String> progress){
        Report r=new Report();
        Map<Long,List<File>> sizes=new HashMap<>();
        ArrayDeque<File> dirs=new ArrayDeque<>();
        dirs.add(start);
        Path base=start.toPath();
        while(!dirs.isEmpty()){
            check();
            File dir=dirs.removeFirst();
            File[] children=dir.listFiles();
            if(children==null){r.skipped++;continue;}
            File bucket=dir.equals(start)?start:base.resolve(base.relativize(dir.toPath()).getName(0)).toFile();
            for(File f:children){
                check();
                if(f.getName().equalsIgnoreCase(Ops.BIN)||(!dots&&f.isHidden())||Files.isSymbolicLink(f.toPath()))continue;
                if(f.isDirectory()){dirs.add(f);continue;}
                if(!f.isFile()||!f.canRead()){r.skipped++;continue;}
                long len=f.length();
                r.total+=len;
                r.folders.merge(bucket,len,Long::sum);
                if(++r.count%250==0)progress.accept("Scanned "+r.count+" files");
                if(duplicates){
                    if(len>0)sizes.computeIfAbsent(len,k->new ArrayList<>()).add(f);
                }else{
                    r.largest.add(f);
                    if(r.largest.size()>10)r.largest.poll();
                }
            }
        }
        int done=0;
        for(Map.Entry<Long,List<File>> entry:sizes.entrySet()){
            if(entry.getValue().size()<2)continue;
            Map<ByteBuffer,Group> hashes=new HashMap<>();
            for(File f:entry.getValue()){
                check();
                if(done++%25==0)progress.accept("Comparing files · "+done);
                try{
                    long stamp=f.lastModified();
                    ByteBuffer key=ByteBuffer.wrap(digest(f));
                    if(f.length()!=entry.getKey()||f.lastModified()!=stamp){r.skipped++;continue;}
                    hashes.computeIfAbsent(key,k->new Group(entry.getKey())).files.add(f);
                }catch(IOException e){r.skipped++;}
            }
            for(Group g:hashes.values())if(g.files.size()>1){r.matches.add(g);r.extra+=g.extra();}
        }
        r.matches.sort(Comparator.comparingLong(Group::extra).reversed());
        return r;
    }
}
