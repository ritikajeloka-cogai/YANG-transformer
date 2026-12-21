package com.vzw.springboot.util;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.vzw.yang.util.YangTransformerService;

@SpringBootTest
@AutoConfigureMockMvc
class SwaggerApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean(name = "yangTransformerService")
    private YangTransformerService transService;

    @Test
    void apiDocsEndpointReturnsSwaggerJsonWithYangTransformerMetadataAndEndpoints() throws Exception {
        mockMvc.perform(get("/v2/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("YANG Transformer"))
                .andExpect(jsonPath("$.info.description").value("API reference guide for developers"))
                .andExpect(jsonPath("$.paths['/yangApiService/jsonToYangJson']").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/validate']").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/getMappingDetails']").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/reloadMappings']").exists());
    }

    @Test
    void swaggerUiHtmlEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().isOk());
    }
}
