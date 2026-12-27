package app.chachi.companero;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.zip.*;

/** The immutable asset is pinned; extracted files are private to this app. */
final class ModelFiles {
    static final String NAME="vosk-model-small-es-0.42";
    static final String SHA="09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f";
    static final long MODEL_BYTES=60_286_598L;
    static final Set<String> FILES=Set.of("README","am/final.mdl","conf/model.conf","conf/mfcc.conf",
            "graph/Gr.fst","graph/HCLr.fst","graph/disambig_tid.int","graph/phones/word_boundary.int",
            "ivector/final.dubm","ivector/global_cmvn.stats","ivector/final.ie","ivector/final.mat",
            "ivector/splice.conf","ivector/online_cmvn.conf");
    interface Open { InputStream open() throws IOException; }
    static void active(BooleanSupplier cancelled) throws InterruptedIOException {
        if(cancelled.getAsBoolean())throw new InterruptedIOException("Preparación cancelada");
    }
    static boolean ready(Path p) {
        try {
            if(!new String(Files.readAllBytes(p.resolve(".verified")),StandardCharsets.UTF_8).equals(SHA))return false;
            long total=0;
            for(String f:FILES){Path file=p.resolve(f);if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))return false;long n=Files.size(file);if(n<=0)return false;total+=n;}
            return total==MODEL_BYTES;
        }catch(IOException e){return false;}
    }
    static Path prepare(Path root, Open asset, BooleanSupplier cancelled) throws IOException {
        active(cancelled);Files.createDirectories(root);
        Path dest=root.resolve(NAME);if(ready(dest))return dest;
        Path temp=root.resolve(NAME+".preparando");
        delete(temp);
        if(root.toFile().getUsableSpace()<MODEL_BYTES+4_000_000L)throw new IOException("No hay espacio para preparar el modelo");
        try (InputStream in=asset.open()) { if(!sha256(in,cancelled).equals(SHA))throw new IOException("La huella del modelo no coincide"); }
        try {
            Files.createDirectory(temp);
            try(InputStream in=asset.open()){extract(in,temp,FILES,MODEL_BYTES,cancelled);}
            active(cancelled);Files.write(temp.resolve(".verified"),SHA.getBytes(StandardCharsets.UTF_8));
            delete(dest);Files.move(temp,dest,StandardCopyOption.ATOMIC_MOVE);return dest;
        } finally {delete(temp);}
    }
    static String sha256(InputStream in,BooleanSupplier cancelled) throws IOException {
        try {
            MessageDigest hash=MessageDigest.getInstance("SHA-256");byte[] b=new byte[32*1024];int n;
            while((n=in.read(b))!=-1){active(cancelled);hash.update(b,0,n);}
            StringBuilder out=new StringBuilder(64);
            for(byte v:hash.digest()){out.append(Character.forDigit((v>>>4)&15,16));out.append(Character.forDigit(v&15,16));}
            return out.toString();
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    static void extract(InputStream in, Path dest, Set<String> approved,long exact,BooleanSupplier cancelled) throws IOException {
        Set<String> seen=new HashSet<>();long total=0;String prefix=NAME+"/";byte[] bytes=new byte[32*1024];
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(in))) {
            for(ZipEntry e;(e=zip.getNextEntry())!=null;zip.closeEntry()) {
                active(cancelled);String n=e.getName();
                if(!n.startsWith(prefix))throw new IOException("Ruta inesperada en el modelo");
                String relative=n.substring(prefix.length());
                if(e.isDirectory()) {
                    if(!relative.isEmpty()&&approved.stream().noneMatch(f->f.startsWith(relative)))throw new IOException("Directorio de modelo inesperado");
                    continue;
                }
                if(!approved.contains(relative)||!seen.add(relative))throw new IOException("Contenido de modelo inesperado");
                Path out=dest.resolve(relative).normalize();
                if(!out.startsWith(dest))throw new IOException("Ruta fuera del modelo");
                Files.createDirectories(out.getParent());
                try(OutputStream file=Files.newOutputStream(out,StandardOpenOption.CREATE_NEW)) {
                    int count;long added=0;while((count=zip.read(bytes))!=-1){active(cancelled);total+=count;added+=count;
                        if(total>exact)throw new IOException("Modelo demasiado grande");file.write(bytes,0,count);}
                    if(added==0)throw new IOException("Archivo de modelo vacío");
                }
            }
        }
        if(!seen.equals(approved)||total!=exact)throw new IOException("Modelo incompleto");
    }
    static void delete(Path root)throws IOException {
        if(!Files.exists(root,LinkOption.NOFOLLOW_LINKS))return;
        try(java.util.stream.Stream<Path> files=Files.walk(root)){for(Iterator<Path> it=files.sorted(Comparator.reverseOrder()).iterator();it.hasNext();)Files.deleteIfExists(it.next());}
    }
}
