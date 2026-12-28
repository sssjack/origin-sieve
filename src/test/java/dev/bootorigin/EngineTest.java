package dev.bootorigin;

import com.google.gson.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EngineTest {
    @TempDir Path home;
    Path put(String path,String s) throws Exception { Path p=home.resolve(path);Files.createDirectories(p.getParent());return Files.writeString(p,s);}
    Path spec(String name,List<String> files,List<String> profiles,Map<String,String> env,Map<String,String> cli,List<String> watch,Map<String,String> expect) throws Exception {
        return put(name,Main.JSON.toJson(Map.of("files",files,"profiles",profiles,"env",env,"cli",cli,"watch",watch,"expect",expect)));
    }
    Path simple(String file) throws Exception {
        return spec("s.json",List.of(file),List.of(),Map.of(),Map.of(),List.of("app.mode"),Map.of());
    }
    JsonObject compare(Path before,Path after,int expected) {
        var buf=new ByteArrayOutputStream();
        var stream=new PrintStream(buf,true,StandardCharsets.UTF_8);
        assertEquals(expected,Main.run(new String[]{"compare",before.toString(),after.toString()},stream),buf.toString(StandardCharsets.UTF_8));
        String json=buf.toString(StandardCharsets.UTF_8);
        assertFalse(json.contains(home.toString())); assertFalse(json.contains("synthetic-private"));
        return JsonParser.parseString(json).getAsJsonObject();
    }
    @Test void sameValueWrongOwnerFailsWithoutValueOrPath() throws Exception {
        put("app.properties","app.mode=synthetic-private\n");
        var a=simple("app.properties");
        var b=spec("b.json",List.of("app.properties"),List.of(),Map.of("APP_MODE","synthetic-private"),Map.of(),List.of("app.mode"),Map.of("app.mode","file:app.properties"));
        var row=compare(a,b,1).getAsJsonArray("rows").get(0).getAsJsonObject();
        assertEquals("SOURCE_CHANGED",row.get("status").getAsString()); assertFalse(row.get("valueChanged").getAsBoolean());
        assertEquals("env",row.getAsJsonObject("after").getAsJsonObject("winner").get("source").getAsString());
        assertEquals("FAIL",row.getAsJsonObject("rule").get("result").getAsString());
    }
    @Test void unchangedFileNameDifferentLiteralIsValueDriftOnly() throws Exception {
        put("a/app.properties","app.mode=synthetic-private-A");put("b/app.properties","app.mode=synthetic-private-B");
        Path a=spec("a/scenario.json",List.of("app.properties"),List.of(),Map.of(),Map.of(),List.of("app.mode"),Map.of());
        Path b=spec("b/scenario.json",List.of("app.properties"),List.of(),Map.of(),Map.of(),List.of("app.mode"),Map.of());
        var row=compare(a,b,0).getAsJsonArray("rows").get(0).getAsJsonObject();
        assertEquals("VALUE_CHANGED",row.get("status").getAsString()); assertFalse(row.get("winnerChanged").getAsBoolean());
    }
    @Test void repeatedRunsDeterministicAndHostDataNotInherited() throws Exception {
        put("app.properties","app.mode=x\n");
        var a=spec("a.json",List.of("app.properties"),List.of(),Map.of(),Map.of(),List.of("user.home","path","app.mode"),Map.of());
        var r=compare(a,a,0);
        assertEquals(r,compare(a,a,0));
        assertEquals(List.of("UNCHANGED","ABSENT","ABSENT"),r.getAsJsonArray("rows").asList().stream().map(v->v.getAsJsonObject().get("status").getAsString()).toList());
    }
    @Test void mandatoryFileAndOptionalFileAreDistinct() throws Exception {
        var a=simple("optional:absent.properties"); var b=spec("b.json",List.of("absent.properties"),List.of(),Map.of(),Map.of(),List.of("app.mode"),Map.of());
        assertEquals("ABSENT",compare(a,a,0).getAsJsonArray("rows").get(0).getAsJsonObject().get("status").getAsString());
        var r=compare(a,b,2);assertEquals("MISSING_REQUIRED_FILE",r.get("code").getAsString());assertEquals("after",r.get("side").getAsString());
    }
    @Test void missingRelativeImportIsNotSilentlyIgnored() throws Exception {
        put("app.properties","spring.config.import=absent.yaml"); var a=simple("app.properties");
        assertEquals("MISSING_REQUIRED_FILE",compare(a,a,2).get("code").getAsString());
    }
    @Test void supportsNestedImportProfileVariantAndProfileDocument() throws Exception {
        put("app.properties","spring.config.import=conf/layer.yaml");
        put("conf/layer.yaml","app:\n  mode: base\n");
        put("conf/layer-prod.yaml","app:\n  mode: prod\n---\nspring.config.activate.on-profile: prod\napp:\n  mode: special\n");
        var a=spec("s.json",List.of("app.properties"),List.of("prod"),Map.of(),Map.of(),List.of("app.mode"),Map.of());
        var c=Engine.evaluate(Scenario.read(a)).get("app.mode");
        assertEquals("special",c.value());assertEquals("file:conf/layer-prod.yaml",c.evidence().winner().source());
        assertEquals(1,c.evidence().winner().document());assertEquals(6,c.evidence().winner().line());
    }
    @Test void checksOptionalFileUnderDefaultProfile() throws Exception {
        put("app.properties","app.mode=plain");put("app-default.properties","app.mode=default");
        var a=simple("app.properties"); assertEquals("default",Engine.evaluate(Scenario.read(a)).get("app.mode").value());
    }
    @ParameterizedTest @ValueSource(strings={"spring.config.import=https://example.invalid/config.yaml",
      "spring.config.import=configtree:/etc/config", "spring.config.import=classpath:app.properties",
      "spring.profiles.include=debug","spring.config.import=../outside.properties",
      "spring.config.on-not-found=ignore","app.mode=${HOST_VALUE:synthetic-private}","spring.config.import[0]=optional:https://example.invalid/app.properties"})
    void unsupportedInputsReturnUnknownWithoutPrintingValues(String text) throws Exception {
        put("app.properties",text); Path a=simple("app.properties"); assertEquals("UNKNOWN",compare(a,a,2).get("result").getAsString());
    }
    @Test void literalInputLocationsAreOrdered() throws Exception {
        put("first.properties","app.mode=1");put("second.properties","app.mode=2");
        var a=spec("s.json",List.of("first.properties","second.properties"),List.of(),Map.of(),Map.of(),List.of("app.mode"),Map.of());
        var c=Engine.evaluate(Scenario.read(a)).get("app.mode");
        assertEquals("2",c.value());assertEquals("file:first.properties",c.evidence().shadowed().get(0).source());
    }
    @Test void unsupportedManifestFieldAndDuplicateFailClosed() throws Exception {
        var a=put("s.json","{\"files\":[\"a.yaml\"],\"watch\":[\"app.mode\"],\"customClasspath\":\"synthetic-private\"}");
        assertEquals("UNKNOWN_MANIFEST_FIELD",compare(a,a,2).get("code").getAsString());
        var b=put("s2.json","{\"files\":[],\"files\":[\"a.yaml\"],\"watch\":[\"app.mode\"]}");
        assertEquals("DUPLICATE_FIELD",compare(b,b,2).get("code").getAsString());
    }
    @Test void yamlListImportsWork() throws Exception {
        put("a.yml","spring:\n  config:\n    import:\n      - b.yml\n      - optional:nothing.yml\n");
        put("b.yml","app.mode: ok\n"); var a=simple("a.yml");
        assertEquals("ok",Engine.evaluate(Scenario.read(a)).get("app.mode").value());
    }
    @Test void aggregateWatchIsUnknownRatherThanAFalseAbsence() throws Exception {
        put("app.yml","app:\n  mode:\n    blue: on\n");
        Path a=simple("app.yml");
        assertEquals("UNSUPPORTED_NONSCALAR",compare(a,a,2).get("code").getAsString());
    }
    @ParameterizedTest @ValueSource(strings={"CON.yaml","conf./file.properties","dir/NUL.properties"})
    void nonPortablePathsAreRejectedOnEveryOs(String name) throws Exception {
        Path a=simple(name); assertEquals("UNSUPPORTED_LOCATION",compare(a,a,2).get("code").getAsString());
    }
    @Test void explicitManifestLinkIsRejected() throws Exception {
        var original=simple("optional:absent.yaml");
        var link=home.resolve("linked.json");
        try { Files.createSymbolicLink(link, original); }
        catch(UnsupportedOperationException | IOException denied){ Assumptions.abort("symlinks unavailable on this platform"); }
        assertEquals("SYMLINK_NOT_SUPPORTED",compare(link,link,2).get("code").getAsString());
    }
}
