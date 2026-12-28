package dev.bootorigin;

import com.google.gson.Gson;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.origin.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.*;

/** Real, minimal SpringApplication, test classpath only. Never launches a user's application. */
public class ReferenceBoot {
    @Configuration(proxyBeanMethods=false)
    static class Fixture {}
    public static void main(String[] args) throws Exception {
        var app=new SpringApplication(Fixture.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.setBannerMode(Banner.Mode.OFF);
        app.setLogStartupInfo(false);
        app.setRegisterShutdownHook(false);
        try(var context=app.run(args)) {
            var env=context.getEnvironment();
            var oracle=new LinkedHashMap<String,Object>();
            for(String key:List.of("demo.mode","demo.batch-size","demo.shared")){
                String value=env.getRequiredProperty(key);
                ArrayList<String> sources=new ArrayList<>();
                for(PropertySource<?> ps:env.getPropertySources()){
                    if(ConfigurationPropertySources.isAttachedConfigurationPropertySource(ps) || ps.getProperty(key)==null) continue;
                    if(ps.getName().equals("commandLineArgs")) sources.add("cli");
                    else if(ps.getName().equals("systemEnvironment")) sources.add("env");
                    else if(OriginLookup.getOrigin(ps,key) instanceof TextResourceOrigin origin){
                        sources.add("file:"+origin.getResource().getFilename()+":"+(origin.getLocation().getLine()+1));
                    } else throw new AssertionError("Unexpected source in fixed reference fixture");
                }
                oracle.put(key,Map.of("value",value,"sources",sources));
            }
            System.out.println("REFERENCE="+new Gson().toJson(oracle));
        }
    }
}
