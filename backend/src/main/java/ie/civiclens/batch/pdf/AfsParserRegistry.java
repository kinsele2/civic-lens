package ie.civiclens.batch.pdf;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class AfsParserRegistry {

    private final Map<String, AfsParser> registry = new HashMap<>();
    private final AfsParser defaultParser;

    public AfsParserRegistry(StandardAfsParser defaultParser) {
        this.defaultParser = defaultParser;
    }

    public void register(String councilSlug, int year, AfsParser parser) {
        registry.put(key(councilSlug, year), parser);
    }

    public AfsParser resolve(String councilSlug, int year) {
        return registry.getOrDefault(key(councilSlug, year), defaultParser);
    }

    private static String key(String councilSlug, int year) {
        return councilSlug + ":" + year;
    }
}
