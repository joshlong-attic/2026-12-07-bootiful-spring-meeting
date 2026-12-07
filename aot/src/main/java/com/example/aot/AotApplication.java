package com.example.aot;

import org.jspecify.annotations.Nullable;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.TypeReference;
import org.springframework.beans.factory.aot.BeanFactoryInitializationAotContribution;
import org.springframework.beans.factory.aot.BeanFactoryInitializationAotProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestClient;

import java.nio.charset.Charset;
import java.util.HashSet;

@ImportRuntimeHints(AotApplication.MyRuntimeHints.class)
@SpringBootApplication
public class AotApplication {

    private static final Resource FILE = new ClassPathResource("/hello");

    @Bean
    static BFIAP bfiap() {
        return new BFIAP();
    }

    static class BFIAP implements BeanFactoryInitializationAotProcessor {

        @Override
        public @Nullable BeanFactoryInitializationAotContribution processAheadOfTime(
                ConfigurableListableBeanFactory beanFactory) {
            var set = new HashSet<TypeReference>();
            for (var name : beanFactory.getBeanDefinitionNames()) {
                var clazz = beanFactory.getType(name);
//                IO.println("class " + name + " " + clazz.getName());
                if (clazz.equals(Client.class)) {
                    set.add(TypeReference.of(clazz.getName()));
                    IO.println("adding " + clazz.getName());
                }
            }
            return (generationContext, beanFactoryInitializationCode) -> {
                var runtimeHints = generationContext.getRuntimeHints();
                for (var c : set)
                    runtimeHints.reflection().registerType(c);
            };
        }
    }

    static class MyRuntimeHints implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(RuntimeHints hints, @Nullable ClassLoader classLoader) {
            hints.resources().registerResource(FILE);
            IO.println("registering " + FILE.getFilename());
        }
    }

    @Bean
    ApplicationRunner runner() {
        return args -> {
            var content = FILE.getContentAsString(Charset.defaultCharset());
            IO.println(content);
        };
    }

    public static void main(String[] args) {
        SpringApplication.run(AotApplication.class, args);
    }
}


// reflection
// jni
// serialization
// jdk proxies
// resources

@Component
class Client {

    private final RestClient http;

    Client(RestClient.Builder http) {
        this.http = http.build();
    }

    String call() {
        return this.http.get()
                .uri("http://localhost:9000/delay/5")
                .retrieve()
                .body(String.class);
    }
}


@Controller
@ResponseBody
class HelloController {

    private final Client client;

    HelloController(Client client) {
        this.client = client;
    }

    @GetMapping("/")
    String hello() {
        IO.println("making a request!");
        var notes = Thread.currentThread() + ":";
        var call = client.call(); // blocks for 5 seconds
        notes += Thread.currentThread();
        IO.println(notes);
        return call;
    }
}