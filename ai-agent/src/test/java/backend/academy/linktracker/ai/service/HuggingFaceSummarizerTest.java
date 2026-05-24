package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import backend.academy.linktracker.ai.configuration.properties.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HuggingFaceSummarizerTest {

    @Test
    void summarizesLongTextThroughChatCompletionApi() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://router.huggingface.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        HuggingFaceSummarizer summarizer = new HuggingFaceSummarizer(properties(), builder.build());
        String text = "A".repeat(80);
        server.expect(requestTo("https://router.huggingface.test/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                                {
                                  "model": "test-model",
                                  "messages": [
                                    {
                                      "role": "user",
                                      "content": "Summarize the following update in 2-3 sentences:\\n\\n%s"
                                    }
                                  ],
                                  "max_tokens": 120,
                                  "temperature": 0.2
                                }
                                """.formatted(text)))
                .andRespond(withSuccess("""
                        {
                          "choices": [
                            {
                              "message": {
                                "role": "assistant",
                                "content": "Short AI summary."
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));
        assertThat(summarizer.summarize(text)).isEqualTo("Short AI summary.");
        server.verify();
    }

    @Test
    void keepsShortTextWithoutCallingApi() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://router.huggingface.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        HuggingFaceSummarizer summarizer = new HuggingFaceSummarizer(properties(), builder.build());
        assertThat(summarizer.summarize("Short update")).isEqualTo("Short update");
        server.verify();
    }

    private AiAgentProperties properties() {
        return new AiAgentProperties(
                new AiAgentProperties.Kafka("raw", "processed", "dlq", 1, (short) 1),
                new AiAgentProperties.Filtering(List.of(), List.of(), 1),
                new AiAgentProperties.Summarization(
                        50,
                        "huggingface",
                        new AiAgentProperties.HuggingFace(
                                "https://router.huggingface.test", "test-token", "test-model", 120, 0.2)),
                new AiAgentProperties.Prioritization(List.of(), List.of()),
                new AiAgentProperties.Grouping(30000));
    }
}
