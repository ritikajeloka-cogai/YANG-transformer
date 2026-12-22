/*
Copyright Verizon Inc. 
Licensed under the terms of the Apache License 2.0 license.  See LICENSE file in project root for terms.
*/
package com.vzw;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.vzw.yang.util.YangTransformerService;

@SpringBootTest
@AutoConfigureMockMvc
class StartApplicationTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean(name = "yangTransformerService")
    private YangTransformerService transService;

    @Test
    void swaggerUiIsServed() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void apiDocsDescribeTheRestApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("YANG Transformer"))
                .andExpect(jsonPath("$.paths['/yangApiService/jsonToYangJson'].post").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/validate'].post").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/getMappingDetails'].get").exists())
                .andExpect(jsonPath("$.paths['/yangApiService/reloadMappings'].get").exists());
    }

    @Test
    void jsonToYangJsonAppliesMapping() throws Exception {
        when(transService.getMappingDetails()).thenReturn("""
                [{
                  "topic": "TEST_ALARMS",
                  "isEquipmentTopic": "false",
                  "mappingObj": {
                    "rootNode": "system",
                    "alarms": {
                      "tag": "data",
                      "type": "grouping",
                      "grouping": {
                        "text": {"tag": "message", "type": "string"},
                        "count": {"tag": "count", "type": "int"},
                        "severity": {
                          "tag": "priority",
                          "type": "string",
                          "convert": "map",
                          "mapname": "sev",
                          "maplist": "5=WARNING,def=ERROR"
                        }
                      }
                    }
                  }
                }]
                """);

        mvc.perform(get("/yangApiService/reloadMappings")).andExpect(status().isOk());

        mvc.perform(post("/yangApiService/jsonToYangJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "topic": "TEST_ALARMS",
                                  "jsonStr": {"data": {"message": "link down", "count": 3, "priority": "5"}}
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "success": true,
                          "response": {
                            "system": {"alarms": {"text": "link down", "count": 3, "severity": "WARNING"}}
                          }
                        }
                        """));
    }

    @Test
    void jsonToYangJsonReportsMessageWhenListKeyIsMissing() throws Exception {
        when(transService.getMappingDetails()).thenReturn("""
                [{
                  "topic": "TEST_LIST",
                  "isEquipmentTopic": "false",
                  "mappingObj": {
                    "rootNode": "system",
                    "alarm": {
                      "tag": "data",
                      "type": "list",
                      "key": "id",
                      "keys": {"id": {"tag": "id", "type": "string"}}
                    }
                  }
                }]
                """);
        mvc.perform(get("/yangApiService/reloadMappings")).andExpect(status().isOk());

        mvc.perform(post("/yangApiService/jsonToYangJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"topic": "TEST_LIST", "jsonStr": {"data": {}}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
