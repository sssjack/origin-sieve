package dev.bootorigin;

import org.springframework.boot.env.*;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.io.FileSystemResource;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.events.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Inspect exactly the bytes passed to Spring, to constrain discovery to explicit local inputs. */
final class Snapshot implements AutoCloseable {
    final Path dir;
    private final Scenario spec;
    private final Set<String> families=new HashSet<>(), inspected=new HashSet<>();
    private long bytes;
    Snapshot(Scenario spec) throws IOException {
        this.spec=spec;
        dir=Files.createTempDirectory("boot-origin-");
    }
    String locations() throws IOException {
        List<String> locations=new ArrayList<>();
        for(String arg:spec.files()){
            String name=Scenario.unoptional(arg);
            family(name);
            boolean optional=!arg.equals(name);
            if (!optional && !Files.exists(dir.resolve(name))) throw new Problem("MISSING_REQUIRED_FILE");
            locations.add((optional?"optional:":"")+dir.resolve(name).toUri());
        }
        return String.join(",",locations);
    }
    private void family(String name) throws IOException {
        if(!families.add(name)) return;
        if(families.size()>128) throw new Problem("INPUT_LIMIT");
        scan(name);
        int dot=name.lastIndexOf('.');
        List<String> active=spec.profiles().isEmpty()?List.of("default"):spec.profiles();
        for(String p:active) scan(name.substring(0,dot)+"-"+p+name.substring(dot));
    }
    private void scan(String name) throws IOException {
        if(!inspected.add(name)) return;
        if(inspected.size()>4096) throw new Problem("INPUT_LIMIT");
        Path source=spec.root().resolve(name);
        for(Path ancestor=source; !ancestor.equals(spec.root()); ancestor=ancestor.getParent())
            if(Files.isSymbolicLink(ancestor)) throw new Problem("SYMLINK_NOT_SUPPORTED");
        if(Files.notExists(source)) return;
        if(!Files.isRegularFile(source,LinkOption.NOFOLLOW_LINKS) || !source.toRealPath().startsWith(spec.root())) throw new Problem("INVALID_FILE");
        byte[] data=Scenario.readLimited(source);
        if((bytes+=data.length)>8L*Scenario.MAX_BYTES) throw new Problem("INPUT_LIMIT");
        boolean yaml=!name.endsWith(".properties");
        if(yaml) validateYaml(data);
        Path dst=dir.resolve(name);
        Files.createDirectories(dst.getParent()); Files.write(dst,data,StandardOpenOption.CREATE_NEW);
        PropertySourceLoader reader=yaml?new YamlPropertySourceLoader():new PropertiesPropertySourceLoader();
        for(var sourceDoc:reader.load("inspection",new FileSystemResource(dst))){
            if(!(sourceDoc instanceof EnumerablePropertySource<?> doc)) throw new Problem("UNKNOWN_DOCUMENT");
            for(String k:doc.getPropertyNames()){
                String v=Objects.toString(doc.getProperty(k),"");
                if(k.contains("${") || v.contains("${") || v.contains("#{")) throw new Problem("UNSUPPORTED_EXPRESSION");
                if(k.equals("spring.config.import") || k.matches("spring\\.config\\.import\\[[0-9]+\\]")){
                    for(String elem:v.split(",",-1)){
                        String local=Scenario.unoptional(elem.trim());
                        Scenario.fileName(local);
                        Path parent=Path.of(name).getParent();
                        family(parent==null?local:parent.resolve(local).toString().replace('\\','/'));
                    }
                } else if(k.equals("spring.config.activate.on-profile")) {
                    // Boot evaluates the real profile expression.
                } else if(Scenario.reserved(k)) throw new Problem("UNSUPPORTED_SETTING");
            }
        }
    }
    private static void validateYaml(byte[] data) {
        // Event traversal is non-expanding. This small-input tool does not support anchors/aliases or tagged types.
        int depth=0, events=0;
        for(Event e:new Yaml().parse(new StringReader(new String(data, StandardCharsets.UTF_8)))){
            if(++events>50000) throw new Problem("INPUT_LIMIT");
            if(e instanceof AliasEvent || (e instanceof NodeEvent n && n.getAnchor()!=null) ||
               (e instanceof ScalarEvent s && s.getTag()!=null) || (e instanceof CollectionStartEvent c && c.getTag()!=null))
                throw new Problem("UNSUPPORTED_YAML");
            if(e instanceof CollectionStartEvent && ++depth>50) throw new Problem("INPUT_LIMIT");
            if(e instanceof CollectionEndEvent) depth--;
        }
    }
    @Override public void close() throws IOException {
        try(var paths=Files.walk(dir)){
            for(Path p:paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        }
    }
}
