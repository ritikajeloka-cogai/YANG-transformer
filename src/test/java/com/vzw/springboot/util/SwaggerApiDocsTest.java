package com.vzw.springboot.util;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.vzw.yang.util.YangTransformerService;

@SpringBootTest
@AutoConfigureMockMvc
class SwaggerApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "yangTransformerService")
    private YangTransformerService transService;

    @Test
    void apiDocsEndpointReturnsOpenApiJsonWithYangTransformerMetadataAndEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("YANG Transformer"))
                .andExpect(jsonPath("$.info.description").value("API reference guide for developers"))
                .andExpect(jsonPath("$.paths['/yangApiService/jsonToYangJson']").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/validate']").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/getMappingDetails']").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/reloadMappings']").exists());
    }

    @Test
    void swaggerUiHtmlRedirectsToSwaggerUiIndexAndReturnsOk() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.endsWith("/swagger-ui/index.html")));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void actuatorHealthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
