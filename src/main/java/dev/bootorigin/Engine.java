package dev.bootorigin;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import org.springframework.boot.context.config.*;
import org.springframework.boot.context.properties.source.*;
import org.springframework.boot.origin.*;
import org.springframework.core.env.*;
import org.springframework.core.io.DefaultResourceLoader;

final class Engine {
    record Site(String source, Integer line, Integer document) {
        boolean sameSource(Site other) { return other!=null && source.equals(other.source) && Objects.equals(document,other.document); }
    }
    record Side(Site winner,List<Site> shadowed) {}
    /** value never leaves this internal structure. */
    record Cell(String value,Side evidence) {}
    record Rule(String expected,String actual,String result) {}
    record Row(String key,String status,boolean valueChanged,boolean winnerChanged,Side before,Side after,Rule rule) {}
    record Report(List<Row> rows,boolean failed) {}
    private static final Pattern DOC=Pattern.compile("\\(document #(\\d+)\\)\\s*$");
    static Map<String,Cell> evaluate(Scenario spec) throws IOException {
        try(Snapshot snapshot=new Snapshot(spec)){
            String loc=snapshot.locations();
            // A real application environment normally inherits ambient sysprops/env.
            // Here all runtime inputs must come from the manifest.
            var env=new StandardEnvironment() {
                @Override protected void customizePropertySources(MutablePropertySources ignored) { }
            };
            var sources=env.getPropertySources();
            String[] args=spec.cli().entrySet().stream().map(e->"--"+e.getKey()+"="+e.getValue()).toArray(String[]::new);
            sources.addLast(new SimpleCommandLinePropertySource("commandLineArgs",args));
            sources.addLast(new SystemEnvironmentPropertySource(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,new LinkedHashMap<>(spec.env())));
            Map<String,Object> driver=new LinkedHashMap<>();
            driver.put("spring.config.location",loc);
            driver.put("spring.main.cloud-platform","none");
            if(!spec.profiles().isEmpty()) driver.put("spring.profiles.active",String.join(",",spec.profiles()));
            sources.addLast(new MapPropertySource("scenario-driver",driver));
            ConfigurationPropertySources.attach(env);
            try {
                ConfigDataEnvironmentPostProcessor.applyTo(env,new DefaultResourceLoader(Engine.class.getClassLoader()),null,List.of());
            } catch (ConfigDataNotFoundException e) { throw new Problem("MISSING_REQUIRED_FILE"); }
            Map<String,Cell> result=new TreeMap<>();
            for(String key:spec.watch()){
                List<Site> chain=new ArrayList<>();
                var name=ConfigurationPropertyName.of(key);
                for(var ps:sources){
                    if(ConfigurationPropertySources.isAttachedConfigurationPropertySource(ps) || ps.getName().equals("scenario-driver")) continue;
                    var adapted=ConfigurationPropertySource.from(ps);
                    if(adapted==null) throw new Problem("UNKNOWN_PROPERTY_SOURCE");
                    if(adapted.containsDescendantOf(name)==ConfigurationPropertyState.PRESENT)
                        throw new Problem("UNSUPPORTED_NONSCALAR");
                    var entry=adapted.getConfigurationProperty(name);
                    if(entry==null) continue;
                    Site site;
                    if(ps.getName().equals("commandLineArgs")) site=new Site("cli",null,null);
                    else if(ps.getName().equals(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)) site=new Site("env",null,null);
                    else if(entry.getOrigin() instanceof PropertySourceOrigin wrapped && wrapped.getOrigin() instanceof TextResourceOrigin text && text.getResource()!=null){
                        Path p=text.getResource().getFile().toPath().toAbsolutePath().normalize();
                        if(!p.startsWith(snapshot.dir)) throw new Problem("UNKNOWN_ORIGIN");
                        Matcher m=DOC.matcher(ps.getName());
                        site=new Site("file:"+snapshot.dir.relativize(p).toString().replace('\\','/'),
                            text.getLocation()==null?null:text.getLocation().getLine()+1,m.find()?Integer.valueOf(m.group(1)):null);
                    } else throw new Problem("UNKNOWN_ORIGIN");
                    chain.add(site);
                }
                String value=env.getProperty(key);
                if((value==null)!=chain.isEmpty()) throw new Problem("UNKNOWN_ORIGIN");
                result.put(key,new Cell(value,new Side(chain.isEmpty()?null:chain.get(0),chain.isEmpty()?List.of():List.copyOf(chain.subList(1,chain.size())))));
            }
            return result;
        }
    }
    static Report compare(Map<String,Cell> before,Map<String,Cell> after,Map<String,String> expected) {
        if(!before.keySet().equals(after.keySet())) throw new Problem("WATCH_SET_MISMATCH");
        List<Row> rows=new ArrayList<>();
        boolean failed=false;
        for(String k:before.keySet()){
            Cell a=before.get(k),b=after.get(k);
            Site aw=a.evidence().winner(),bw=b.evidence().winner();
            boolean vc=!Objects.equals(a.value(),b.value());
            boolean wc=aw==null ? bw!=null : !aw.sameSource(bw);
            String status=aw==null?(bw==null?"ABSENT":"ADDED"):(bw==null?"REMOVED":
                vc?(wc?"VALUE_AND_SOURCE_CHANGED":"VALUE_CHANGED"):(wc?"SOURCE_CHANGED":"UNCHANGED"));
            String actual=bw==null?null:bw.source();
            Rule rule=null;
            if(expected.containsKey(k)){
                String want=expected.get(k); boolean pass=want.equals(actual);
                rule=new Rule(want,actual,pass?"PASS":"FAIL");
                if(!pass) failed=true;
            }
            rows.add(new Row(k,status,vc,wc,a.evidence(),b.evidence(),rule));
        }
        return new Report(List.copyOf(rows),failed);
    }
}
