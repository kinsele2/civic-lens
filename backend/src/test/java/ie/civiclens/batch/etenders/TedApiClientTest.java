package ie.civiclens.batch.etenders;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TedApiClientTest {

    private final RestTemplate restTemplate = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
    private final TedApiClient client = new TedApiClient(restTemplate);

    @Test
    void parsesNoticesWithWinnerInfo() throws Exception {
        String json = """
            {
              "notices": [
                {
                  "publication-number": "191209-2025",
                  "publication-date": "2025-03-25+01:00",
                  "title-proc": {"eng": "R-774 Greystones road repair"},
                  "classification-cpv": ["45233222"],
                  "total-value": 31968.0,
                  "winner-name": {"eng": ["COLAS CONTRACTING LTD"]}
                }
              ],
              "totalNoticeCount": 1
            }
            """;

        server.expect(requestTo(TedApiClient.SEARCH_URL))
              .andExpect(method(HttpMethod.POST))
              .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        List<TedNotice> notices = client.fetchAwardNotices("Wicklow County Council");

        assertThat(notices).hasSize(1);
        TedNotice notice = notices.get(0);
        assertThat(notice.publicationNumber()).isEqualTo("191209-2025");
        assertThat(notice.title()).isEqualTo("R-774 Greystones road repair");
        assertThat(notice.contractorName()).isEqualTo("COLAS CONTRACTING LTD");
        assertThat(notice.cpvCodes()).containsExactly("45233222");
        assertThat(notice.publicationDate()).isEqualTo("2025-03-25+01:00");
    }

    @Test
    void skipsNoticesWithoutWinnerInfo() throws Exception {
        String json = """
            {
              "notices": [
                {
                  "publication-number": "111111-2025",
                  "publication-date": "2025-01-01",
                  "title-proc": {"eng": "Some tender"},
                  "classification-cpv": ["45233222"],
                  "total-value": 5000000.0
                }
              ],
              "totalNoticeCount": 1
            }
            """;

        server.expect(requestTo(TedApiClient.SEARCH_URL))
              .andExpect(method(HttpMethod.POST))
              .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        List<TedNotice> notices = client.fetchAwardNotices("Wicklow County Council");

        assertThat(notices).isEmpty();
    }

    @Test
    void usesTitleLotWhenTitleProcAbsent() throws Exception {
        String json = """
            {
              "notices": [
                {
                  "publication-number": "222222-2025",
                  "publication-date": "2025-01-01",
                  "title-lot": {"eng": ["Framework Agreement for Roads"]},
                  "classification-cpv": ["45233222"],
                  "total-value": 1000000.0,
                  "winner-name": {"eng": ["Some Contractor"]}
                }
              ],
              "totalNoticeCount": 1
            }
            """;

        server.expect(requestTo(TedApiClient.SEARCH_URL))
              .andExpect(method(HttpMethod.POST))
              .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        List<TedNotice> notices = client.fetchAwardNotices("Wicklow County Council");

        assertThat(notices).hasSize(1);
        assertThat(notices.get(0).title()).isEqualTo("Framework Agreement for Roads");
    }

    @Test
    void returnsEmptyListWhenNoNotices() throws Exception {
        String json = """
            {"notices": [], "totalNoticeCount": 0}
            """;

        server.expect(requestTo(TedApiClient.SEARCH_URL))
              .andExpect(method(HttpMethod.POST))
              .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        List<TedNotice> notices = client.fetchAwardNotices("Wicklow County Council");

        assertThat(notices).isEmpty();
    }
}
