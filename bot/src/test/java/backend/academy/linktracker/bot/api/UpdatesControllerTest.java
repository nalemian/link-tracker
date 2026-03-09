package backend.academy.linktracker.bot.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.EnableWireMock;

/**
 * Интеграционные тесты для /updates.
 * Проверяют обработку уведомлений от Scrapper.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnableWireMock
@AutoConfigureMockMvc
class UpdatesControllerTest {

    @Autowired
    MockMvc mockMvc;

    /**
     * Корректный запрос боту.
     */
    @Test
    void handleValidRequest() throws Exception {
        mockMvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content("""
            {
              "id":1,
              "url":"https://github.com/test/repo",
              "description":"update",
              "tgChatIds":[1]
            }
            """))
                .andExpect(status().isOk());
    }

    /**
     * Некорректный запрос боту.
     */
    @Test
    void handleInvalidRequest() throws Exception {
        mockMvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
