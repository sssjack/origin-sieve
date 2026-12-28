package dev.bootorigin;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.logging.*;
import com.google.gson.*;

public final class Main {
    static final Gson JSON=new GsonBuilder().serializeNulls().disableHtmlEscaping().setPrettyPrinting().create();
    static final String ENGINE="spring-boot/4.2.1";
    public static void main(String[] args) {
        Logger.getLogger("").setLevel(Level.OFF);
        System.exit(run(args,System.out));
    }
    static int run(String[] args,PrintStream output) {
        if(args.length==1 && args[0].equals("--version")){
            output.println("origin-sieve 0.1.0 (Spring Boot 4.2.1)"); return 0;
        }
        if(args.length==1 && (args[0].equals("--help") || args[0].equals("-h"))){
            output.println("Usage: java -jar origin-sieve.jar compare BEFORE.json AFTER.json\nExit 0: compared/rules pass; 1: target source rule failed; 2: unknown or invalid input."); return 0;
        }
        var out=new LinkedHashMap<String,Object>();
        out.put("schemaVersion",1); out.put("engine",ENGINE);
        String side="input"; int exit=2;
        try{
            if(args.length!=3 || !args[0].equals("compare")) throw new Problem("USAGE");
            side="before"; var a=Scenario.read(Path.of(args[1])); var first=Engine.evaluate(a);
            side="after"; var b=Scenario.read(Path.of(args[2])); var second=Engine.evaluate(b);
            side="comparison"; var report=Engine.compare(first,second,b.expect());
            out.put("result",report.failed()?"RULE_FAILED":"OK");
            out.put("rows",report.rows()); exit=report.failed()?1:0;
        } catch(Exception e){
            out.put("result","UNKNOWN"); out.put("side",side);
            out.put("code",e instanceof Problem p?p.code : e instanceof IOException?"INPUT_IO":"CONFIG_INVALID");
        }
        output.println(JSON.toJson(out)); return exit;
    }
    private Main(){}
}
