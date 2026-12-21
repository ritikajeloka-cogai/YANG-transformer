package com.vzw.yang.rest;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.vzw.yang.data.JsonToYangJsonRequest;
import com.vzw.yang.transformer.YangTransformer;
import com.vzw.yang.util.YangTransformerService;

@SpringBootTest
@AutoConfigureMockMvc
class YangApiServiceTest {

    private static final String MAPPINGS_JSON = "["
            + "{"
            + "  \"topic\": \"MSE_ALARMS_JUNIPER\","
            + "  \"isEquipmentTopic\": \"false\","
            + "  \"mappingObj\": {"
            + "    \"rootNode\": \"openconfig-alarms:alarms\","
            + "    \"basetransformer\": \"juniper.TransformJuniperAlarm.transform\","
            + "    \"alarm\": {"
            + "      \"type\": \"grouping\","
            + "      \"tag\": \"data->data\","
            + "      \"grouping\": {"
            + "        \"resource\": {\"type\": \"string\", \"tag\": \"hostname\"},"
            + "        \"text\": {\"type\": \"string\", \"tag\": \"message\"},"
            + "        \"priority\": {\"type\": \"string\", \"tag\": \"priority\"}"
            + "      }"
            + "    }"
            + "  }"
            + "}"
            + "]";

    private static final String README_TRANSFORM_REQUEST =
            "{\"topic\": \"MSE_ALARMS_JUNIPER\", \"jsonStr\": { "
                    + "\"systemId\": \"MIAM2K01-BSYS-RE0\", \"componentId\": 65535, "
                    + "\"path\": \"sensor_1004:/junos/events/:/junos/events/:eventd\", "
                    + "\"sequenceNumber\": \"69910\", \"timestamp\": \"1564417305297\", "
                    + "\"kv\": [ "
                    + "{ \"key\": \"priority\", \"uintValue\": \"6\" }, "
                    + "{ \"key\": \"message\", \"strValue\": \"fpc11 tx lo pkt 0 : tx lo bytes 0 \" }, "
                    + "{ \"key\": \"hostname\", \"strValue\": \"MIAM2K01-BSYS-RE0\" }, "
                    + "{ \"key\": \"logoptions\", \"intValue\": \"0\" } "
                    + "] }, \"validate\": false}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private YangTransformer yangTransformer;

    @MockBean(name = "yangTransformerService")
    private YangTransformerService transService;

    @BeforeEach
    void resetMappings() {
        yangTransformer.setMappingDetails("[]");
    }

    @Test
    void jsonToYangJsonReturnsSuccessResponseWithUtf8JsonContentType() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        mockMvc.perform(post("/yangApiService/jsonToYangJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(README_TRANSFORM_REQUEST))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.response['openconfig-alarms:alarms'].alarm.resource")
                        .value("MIAM2K01-BSYS-RE0"))
                .andExpect(jsonPath("$.response['openconfig-alarms:alarms'].alarm.text")
                        .value("fpc11 tx lo pkt 0 : tx lo bytes 0 "))
                .andExpect(jsonPath("$.response['openconfig-alarms:alarms'].alarm.priority")
                        .value("6"));
    }

    @Test
    void jsonToYangJsonReturnsErrorForUnknownTopic() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        String requestBody = "{\"topic\": \"UNKNOWN_TOPIC\", \"jsonStr\": {\"a\": 1}, \"validate\": false}";

        mockMvc.perform(post("/yangApiService/jsonToYangJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Unable to find topic: UNKNOWN_TOPIC"));
    }

    @Test
    void jsonToYangJsonReturnsErrorForInvalidJson() throws Exception {
        mockMvc.perform(post("/yangApiService/jsonToYangJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not-valid-json"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void validateDelegatesToServiceAndReturnsResult() throws Exception {
        when(transService.validateYang(any(JsonToYangJsonRequest.class))).thenReturn("Validation Passed");

        String requestBody = "{\"topic\": \"ENMV_SAMSUNG5G_CPEDATA\", \"jsonStr\": {\"perfdata\": {\"neId\": \"100\"}}}";

        mockMvc.perform(post("/yangApiService/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(jsonPath("$.Result").value("Validation Passed"));

        verify(transService, times(1)).validateYang(any(JsonToYangJsonRequest.class));
    }

    @Test
    void validateReturnsErrorJsonWhenServiceThrowsException() throws Exception {
        when(transService.validateYang(any(JsonToYangJsonRequest.class)))
                .thenThrow(new Exception("Validator unreachable"));

        String requestBody = "{\"topic\": \"ENMV_SAMSUNG5G_CPEDATA\", \"jsonStr\": {\"perfdata\": {\"neId\": \"100\"}}}";

        mockMvc.perform(post("/yangApiService/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(jsonPath("$.Error").value("Validator unreachable"));
    }

    @Test
    void getMappingDetailsReturnsMappingsFromService() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        mockMvc.perform(get("/yangApiService/getMappingDetails"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MSE_ALARMS_JUNIPER")));

        verify(transService, times(1)).getMappingDetails();
    }

    @Test
    void getMappingDetailsReturnsErrorJsonWhenServiceThrowsException() throws Exception {
        when(transService.getMappingDetails()).thenThrow(new Exception("Unable to fetch mappings"));

        mockMvc.perform(get("/yangApiService/getMappingDetails"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Unable to fetch mappings"));
    }

    @Test
    void reloadMappingsReloadsTransformerAndReturnsUpdatedMappings() throws Exception {
        String updatedMappings = "[{\"topic\":\"RELOADED_TOPIC\",\"isEquipmentTopic\":\"false\",\"mappingObj\":{\"rootNode\":\"reloaded\"}}]";
        when(transService.getMappingDetails()).thenReturn(updatedMappings);

        mockMvc.perform(get("/yangApiService/reloadMappings"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RELOADED_TOPIC")));

        // Called once by transformer.reloadMappings() and once by YangApiService.reloadMappings()
        verify(transService, times(2)).getMappingDetails();
    }

    @Test
    void endpointsAcceptTrailingSlashForSpringBoot2Parity() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        mockMvc.perform(get("/yangApiService/getMappingDetails/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MSE_ALARMS_JUNIPER")));

        mockMvc.perform(post("/yangApiService/jsonToYangJson/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\": \"MSE_ALARMS_JUNIPER\", \"jsonStr\": {\"systemId\": \"MIAM2K01-BSYS-RE0\", \"kv\": []}, \"validate\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
