package klu;

import org.junit.jupiter.api.Test;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class HealthRecordsBackendApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @DynamicPropertySource
    static void config(DynamicPropertyRegistry r) {
        r.add("ADMIN_BCRYPT", () -> new BCryptPasswordEncoder().encode("sample-test"));
    }
    String token(MockHttpSession session) throws Exception {
        var response=mvc.perform(get("/api/csrf").session(session)).andExpect(status().isOk()).andReturn();
        return json.readTree(response.getResponse().getContentAsString()).get("token").asText();
    }

    @Test void sessionAndRecords() throws Exception {
        var session=new MockHttpSession();
        String api="/api/patients";
        mvc.perform(get(api)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").session(session).header("X-CSRF-TOKEN",token(session))
            .param("email","sample@example.org").param("password","sample-test")).andExpect(status().isNoContent());
        String csrf=token(session);
        mvc.perform(post(api).session(session)).andExpect(status().isForbidden());
        var record=Map.of("name","Sample","age",30,"condition","Example","notes","Test");
        var result=mvc.perform(post(api).session(session).header("X-CSRF-TOKEN",csrf)
            .contentType("application/json").content(json.writeValueAsBytes(record)))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(get(api).session(session)).andExpect(jsonPath("$[0].age").value(30));
        String url=api+"/"+json.readTree(result).get("id").asLong();
        mvc.perform(put(url).session(session).header("X-CSRF-TOKEN",csrf).contentType("application/json").content(result))
            .andExpect(jsonPath("$.revision").value(1));
        mvc.perform(delete(url+"?revision=0").session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isConflict());
        mvc.perform(delete(url+"?revision=1").session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/logout").session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        mvc.perform(get(api)).andExpect(status().isUnauthorized());
    }
}
