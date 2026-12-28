package dev.bootorigin;

import com.google.gson.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** Independent oracle: fresh JVM, real OS env and --arguments, real application startup.
 * Compares not only values but every physical winning and shadowed location. */
class ReferenceBootTest {
    @ParameterizedTest @ValueSource(strings={"before","after","drift"})
    void matchesIndependentSpringLaunch(String variant) throws Exception {
        Path dir=Path.of("examples").toAbsolutePath();
        var spec=Scenario.read(dir.resolve(variant+".json"));
        var actual=Engine.evaluate(spec);
        String exe=System.getProperty("os.name").startsWith("Windows")?"java.exe":"java";
        var cmd=new ArrayList<>(List.of(Path.of(System.getProperty("java.home"),"bin",exe).toString(),
            "-cp",System.getProperty("surefire.test.class.path",System.getProperty("java.class.path")),
            ReferenceBoot.class.getName(),"--spring.config.location="+dir.resolve("application.properties").toUri(),
            "--spring.profiles.active=prod"));
        spec.cli().forEach((k,v)->cmd.add("--"+k+"="+v));
        var builder=new ProcessBuilder(cmd).redirectErrorStream(true);
        String systemRoot=System.getenv("SystemRoot");
        builder.environment().clear();
        if(systemRoot!=null) builder.environment().put("SystemRoot",systemRoot);
        builder.environment().putAll(spec.env());
        var proc=builder.start();
        try {
            assertTrue(proc.waitFor(30,TimeUnit.SECONDS),"reference JVM timed out");
            String output=new String(proc.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
            assertEquals(0,proc.exitValue(),output);
            var oracle=JsonParser.parseString(output.lines().filter(l->l.startsWith("REFERENCE=")).findFirst().orElseThrow().substring(10)).getAsJsonObject();
            for(String k:spec.watch()) {
                var cell=actual.get(k); var row=oracle.getAsJsonObject(k);
                assertEquals(row.get("value").getAsString(),cell.value());
                var sites=Stream.concat(Stream.of(cell.evidence().winner()),cell.evidence().shadowed().stream())
                    .map(s->s.source()+(s.line()==null?"":":"+s.line())).toList();
                assertEquals(row.getAsJsonArray("sources").asList().stream().map(JsonElement::getAsString).toList(),sites);
            }
        } finally {proc.destroyForcibly();}
    }
}
