package app.chachi.companero;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public final class ModelFilesTest {
    interface Work {void run() throws Exception;}
    static void bad(Work w)throws Exception {try{w.run();}catch(IOException ok){return;}throw new AssertionError("expected IOException");}
    static void yes(boolean ok){if(!ok)throw new AssertionError();}
    static byte[] zip(String path, byte[] content)throws Exception {
        ByteArrayOutputStream b=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(b)){z.putNextEntry(new ZipEntry(path));z.write(content);z.closeEntry();}return b.toByteArray();
    }
    public static void main(String[]args)throws Exception {
        Path model=Path.of(args[0]),root=Files.createTempDirectory("vosk-model-test");int[] checks={0};
        try {
            Path dest=ModelFiles.prepare(root,()->Files.newInputStream(model),()->false);
            yes(ModelFiles.ready(dest));checks[0]++;
            yes(dest.equals(ModelFiles.prepare(root,()->{throw new AssertionError("should reuse");},()->false)));checks[0]++;
            Files.delete(dest.resolve("conf/mfcc.conf"));yes(!ModelFiles.ready(dest));checks[0]++;
            yes(ModelFiles.ready(ModelFiles.prepare(root,()->Files.newInputStream(model),()->false)));checks[0]++;
            bad(()->ModelFiles.prepare(root,()->Files.newInputStream(model),()->true));checks[0]++;
            bad(()->ModelFiles.prepare(root.resolve("bad"),()->new ByteArrayInputStream(new byte[]{1}),()->false));checks[0]++;
            bad(()->ModelFiles.extract(new ByteArrayInputStream(zip(ModelFiles.NAME+"/../fuera",new byte[]{1})),root.resolve("safe"),Set.of("permitido"),1,()->false));checks[0]++;
            bad(()->ModelFiles.extract(new ByteArrayInputStream(zip(ModelFiles.NAME+"/permitido",new byte[]{1,2})),root.resolve("limit"),Set.of("permitido"),1,()->false));checks[0]++;
            bad(()->ModelFiles.extract(new ByteArrayInputStream(zip(ModelFiles.NAME+"/permitido",new byte[]{1})),root.resolve("missing"),Set.of("permitido","falta"),1,()->false));checks[0]++;
        } finally {ModelFiles.delete(root);}
        System.out.println(checks[0]+" pruebas JVM de almacenamiento y validación del modelo aprobadas.");
    }
}
