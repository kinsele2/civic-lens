package ie.civiclens.batch.etenders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TedApiClient {

    public static final String SEARCH_URL = "https://api.ted.europa.eu/v3/notices/search";

    private static final List<String> FIELDS = List.of(
        "publication-number", "publication-date", "title-lot", "title-proc",
        "buyer-name", "classification-cpv", "total-value", "total-value-cur",
        "winner-name", "winner-decision-date",
        "contract-duration-start-date-lot", "contract-duration-end-date-lot"
    );

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<TedNotice> fetchAwardNotices(String buyerName) {
        List<TedNotice> results = new ArrayList<>();
        int page = 1;
        int limit = 50;

        while (true) {
            JsonNode response = postSearch(buyerName, page, limit);
            if (response == null) break;

            JsonNode notices = response.path("notices");
            if (!notices.isArray() || notices.isEmpty()) break;

            for (JsonNode node : notices) {
                TedNotice notice = parseNotice(node);
                if (notice != null && notice.hasContractor()) {
                    results.add(notice);
                }
            }

            int total = response.path("totalNoticeCount").asInt(0);
            if (page * limit >= total) break;
            page++;
        }

        log.info("TED API returned {} award notices for '{}'", results.size(), buyerName);
        return results;
    }

    private JsonNode postSearch(String buyerName, int page, int limit) {
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("query", "buyer-name ~ \"" + buyerName + "\"");
            body.put("page", page);
            body.put("limit", limit);
            ArrayNode fields = body.putArray("fields");
            FIELDS.forEach(fields::add);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));

            String raw = restTemplate.postForObject(
                SEARCH_URL,
                new HttpEntity<>(body.toString(), headers),
                String.class
            );
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            log.error("TED API request failed: {}", e.getMessage());
            return null;
        }
    }

    private TedNotice parseNotice(JsonNode node) {
        try {
            String publicationNumber = node.path("publication-number").asText(null);
            if (publicationNumber == null) return null;

            String contractorName = extractFirstString(node.path("winner-name"));
            String title = extractTitle(node);
            BigDecimal totalValue = node.path("total-value").isMissingNode() ? null
                : new BigDecimal(node.path("total-value").asText("0"));
            List<String> cpvCodes = extractStringList(node.path("classification-cpv"));
            String publicationDate = node.path("publication-date").asText(null);
            String startDate = extractFirstString(node.path("contract-duration-start-date-lot"));
            String endDate = extractFirstString(node.path("contract-duration-end-date-lot"));

            return new TedNotice(publicationNumber, title, contractorName, totalValue,
                cpvCodes, publicationDate, startDate, endDate);
        } catch (Exception e) {
            log.warn("Failed to parse TED notice: {}", e.getMessage());
            return null;
        }
    }

    private String extractTitle(JsonNode node) {
        // title-proc is a plain string wrapped in lang object: {"eng": "title"}
        JsonNode titleProc = node.path("title-proc");
        if (!titleProc.isMissingNode()) {
            if (titleProc.isTextual()) return titleProc.asText();
            JsonNode eng = titleProc.path("eng");
            if (eng.isTextual()) return eng.asText();
            if (eng.isArray() && !eng.isEmpty()) return eng.get(0).asText();
        }
        // title-lot: {"eng": ["title"]}
        JsonNode titleLot = node.path("title-lot");
        if (!titleLot.isMissingNode()) {
            return extractFirstString(titleLot);
        }
        return "";
    }

    private String extractFirstString(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) return null;
        if (node.isTextual()) return node.asText();
        // Object with language keys: {"eng": ["value1"]} or {"eng": "value"}
        JsonNode eng = node.path("eng");
        if (eng.isArray() && !eng.isEmpty()) return eng.get(0).asText();
        if (eng.isTextual()) return eng.asText();
        // Fallback: first field
        if (node.isArray() && !node.isEmpty()) return node.get(0).asText();
        return null;
    }

    private List<String> extractStringList(JsonNode node) {
        List<String> result = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (item.isTextual()) result.add(item.asText());
            }
        }
        return result;
    }
}
