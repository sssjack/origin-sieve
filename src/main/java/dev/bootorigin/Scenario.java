package dev.bootorigin;

import com.google.gson.Strictness;
import com.google.gson.stream.*;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Strict, closed manifest schema. Never include raw values/path arguments in diagnostic messages. */
record Scenario(Path root, List<String> files, List<String> profiles, Map<String,String> env,
                Map<String,String> cli, List<String> watch, Map<String,String> expect) {
    static final int MAX_BYTES = 1024 * 1024;

    static Scenario read(Path manifest) throws IOException {
        if (Files.isSymbolicLink(manifest)) throw new Problem("SYMLINK_NOT_SUPPORTED");
        if (!Files.isRegularFile(manifest)) throw new Problem("MANIFEST_NOT_FOUND");
        byte[] bytes = readLimited(manifest);
        try (JsonReader in = new JsonReader(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
            in.setStrictness(Strictness.STRICT);
            var fields = new HashSet<String>();
            List<String> files = List.of(), profiles = List.of(), watch = List.of();
            Map<String,String> env = Map.of(), cli = Map.of(), expect = Map.of();
            in.beginObject();
            while (in.hasNext()) {
                String n = in.nextName();
                if (!fields.add(n)) throw new Problem("DUPLICATE_FIELD");
                switch (n) {
                    case "files" -> files = strings(in);
                    case "profiles" -> profiles = strings(in);
                    case "watch" -> watch = strings(in);
                    case "env" -> env = stringMap(in);
                    case "cli" -> cli = stringMap(in);
                    case "expect" -> expect = stringMap(in);
                    default -> throw new Problem("UNKNOWN_MANIFEST_FIELD");
                }
            }
            in.endObject();
            if (in.peek()!=JsonToken.END_DOCUMENT || files.isEmpty() || watch.isEmpty()) throw new Problem("INVALID_MANIFEST");
            files.forEach(s -> fileName(unoptional(s)));
            profiles.forEach(p -> { if (!p.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,50}")) throw new Problem("UNSUPPORTED_PROFILE"); });
            cli.forEach((k,v) -> { key(k); guardOverride(k,v); });
            env.forEach((k,v) -> {
                if (!k.matches("[A-Z_][A-Z0-9_]{0,160}")) throw new Problem("INVALID_ENV_NAME");
                if (Set.of("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS","VCAP_APPLICATION","VCAP_SERVICES").contains(k))
                    throw new Problem("UNSUPPORTED_SETTING");
                guardOverride(k,v);
            });
            watch.forEach(Scenario::key);
            for (var e : expect.entrySet()) {
                if (!watch.contains(e.getKey())) throw new Problem("UNWATCHED_RULE");
                String source=e.getValue();
                if (source.startsWith("file:")) fileName(source.substring(5));
                else if (!Set.of("env","cli").contains(source)) throw new Problem("INVALID_EXPECTED_SOURCE");
            }
            return new Scenario(manifest.toAbsolutePath().normalize().getParent().toRealPath(), files, profiles, env, cli, watch, expect);
        } catch (Problem e) { throw e; }
          catch (RuntimeException | com.google.gson.stream.MalformedJsonException e) { throw new Problem("INVALID_MANIFEST"); }
    }
    static byte[] readLimited(Path file) throws IOException {
        try (var in=Files.newInputStream(file)) {
            byte[] bytes=in.readNBytes(MAX_BYTES+1);
            if(bytes.length>MAX_BYTES) throw new Problem("INPUT_LIMIT");
            return bytes;
        }
    }
    private static void guardOverride(String k,String v) {
        if (reserved(k) || v.contains("${") || v.contains("#{")) throw new Problem("UNSUPPORTED_SETTING");
    }
    static boolean reserved(String k) {
        String folded=k.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
        return folded.startsWith("springconfig") || folded.startsWith("springprofiles") ||
               folded.startsWith("springapplicationjson") || folded.startsWith("springcloud") ||
               folded.startsWith("springmain") || folded.startsWith("springbootenv") ||
               folded.startsWith("springdockercompose") || folded.startsWith("springdevtools");
    }
    static void key(String key) {
        if (key.length()>160 || !key.matches("[a-z][a-z0-9-]*(\\.[a-z][a-z0-9-]*)*") ||
            !ConfigurationPropertyName.isValid(key) || reserved(key) || key.startsWith("random."))
            throw new Problem("UNSUPPORTED_KEY");
    }
    static void fileName(String s) {
        if (s.length()>240 || !s.matches("([A-Za-z0-9_-][A-Za-z0-9_.-]*/)*[A-Za-z0-9_-][A-Za-z0-9_.-]*\\.(properties|ya?ml)"))
            throw new Problem("UNSUPPORTED_LOCATION");
        for(String part:s.split("/")){
            if(part.endsWith(".") || part.matches("(?i)(CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9])(\\..*)?"))
                throw new Problem("UNSUPPORTED_LOCATION");
        }
    }
    static String unoptional(String s) { return s.startsWith("optional:") ? s.substring(9) : s; }
    private static List<String> strings(JsonReader in) throws IOException {
        List<String> out=new ArrayList<>();
        in.beginArray();
        while(in.hasNext()){
            if(in.peek()!=JsonToken.STRING || out.size()>=256) throw new Problem("INVALID_MANIFEST");
            String s=in.nextString();
            if(out.contains(s)) throw new Problem("DUPLICATE_ENTRY");
            out.add(s);
        }
        in.endArray(); return List.copyOf(out);
    }
    private static Map<String,String> stringMap(JsonReader in) throws IOException {
        Map<String,String> out=new LinkedHashMap<>();
        in.beginObject();
        while(in.hasNext()){
            String k=in.nextName();
            if(in.peek()!=JsonToken.STRING || out.containsKey(k) || out.size()>=512) throw new Problem("INVALID_MANIFEST");
            out.put(k,in.nextString());
        }
        in.endObject();return Collections.unmodifiableMap(out);
    }
}
final class Problem extends RuntimeException {
    final String code;
    Problem(String code) { super(code); this.code=code; }
}
