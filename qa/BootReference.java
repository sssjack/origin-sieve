import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.properties.source.*;
import org.springframework.boot.origin.TextResourceOrigin;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.*;

/** Standalone reference: launches a fresh SpringApplication, not OriginSieve's evaluator. */
public class BootReference {
    @Configuration(proxyBeanMethods=false) static class EmptyApplication {}
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]).toAbsolutePath();
        String key=args[1];
        String[] launch=Arrays.copyOfRange(args,2,args.length);
        SpringApplication app=new SpringApplication(EmptyApplication.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.setBannerMode(Banner.Mode.OFF); app.setLogStartupInfo(false);
        app.setRegisterShutdownHook(false);
        try(var ctx=app.run(launch)) {
            var env=ctx.getEnvironment(); var name=ConfigurationPropertyName.of(key);
            var sites=new ArrayList<Map<String,Object>>();
            var docPat=Pattern.compile("\\(document #(\\d+)\\)\\s*$");
            for(var src: env.getPropertySources()) {
                if(ConfigurationPropertySources.isAttachedConfigurationPropertySource(src)) continue;
                var cps=ConfigurationPropertySource.from(src); if(cps==null) continue;
                var property=cps.getConfigurationProperty(name); if(property==null) continue;
                var site=new LinkedHashMap<String,Object>();
                var location=property.getOrigin();
                if(location instanceof org.springframework.boot.origin.PropertySourceOrigin wrapped) location=wrapped.getOrigin();
                if(location instanceof TextResourceOrigin origin) {
                    Path file=origin.getResource().getFile().toPath().toAbsolutePath();
                    site.put("source","file:"+root.relativize(file).toString().replace('\\','/'));
                    site.put("line",origin.getLocation().getLine()+1);
                    var match=docPat.matcher(src.getName()); site.put("document",match.find()?Integer.valueOf(match.group(1)):null);
                } else {
                    String label=switch(src.getName()){case "commandLineArgs"->"cli"; case "systemEnvironment"->"env"; default->src.getName();};
                    site.put("source",label);site.put("line",null);site.put("document",null);
                }
                sites.add(site);
            }
            var row=new LinkedHashMap<String,Object>(); row.put("value",env.getProperty(key)); row.put("sites",sites);
            System.out.println("ORACLE="+new com.google.gson.GsonBuilder().serializeNulls().create().toJson(row));
        }
    }
}
