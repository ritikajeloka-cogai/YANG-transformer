package com.vzw.yang.transformer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vzw.yang.data.JsonToYangJsonRequest;
import com.vzw.yang.util.YangTransformerService;

@ExtendWith(MockitoExtension.class)
class YangTransformerTest {

    private static final String JUNIPER_ALARM_INPUT =
            "{ \"systemId\": \"MIAM2K01-BSYS-RE0\", \"componentId\": 65535, "
                    + "\"path\": \"sensor_1004:/junos/events/:/junos/events/:eventd\", "
                    + "\"sequenceNumber\": \"69910\", \"timestamp\": \"1564417305297\", "
                    + "\"kv\": [ "
                    + "{ \"key\": \"__timestamp__\", \"uintValue\": \"1564420471913\" }, "
                    + "{ \"key\": \"timestamp/seconds\", \"uintValue\": \"1564417305\" }, "
                    + "{ \"key\": \"priority\", \"uintValue\": \"6\" }, "
                    + "{ \"key\": \"message\", \"strValue\": \"fpc11 tx lo pkt 0 : tx lo bytes 0 \" }, "
                    + "{ \"key\": \"hostname\", \"strValue\": \"MIAM2K01-BSYS-RE0\" }, "
                    + "{ \"key\": \"logoptions\", \"intValue\": \"0\" } "
                    + "] }";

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
            + "},"
            + "{"
            + "  \"topic\": \"UTS_EQUIPMENT_API\","
            + "  \"isEquipmentTopic\": \"true\","
            + "  \"mappingObj\": {\"rootNode\": \"equipment\"}"
            + "}"
            + "]";

    @Mock
    private YangTransformerService transService;

    @InjectMocks
    private YangTransformer yangTransformer;

    @BeforeEach
    void resetStaticMappingsBefore() {
        yangTransformer.setMappingDetails("[]");
    }

    @AfterEach
    void resetStaticMappingsAfter() {
        yangTransformer.setMappingDetails("[]");
    }

    @Test
    void jsonToYangJsonTransformsConfiguredTopicWithoutValidation() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        JSONObject result = yangTransformer.jsonToYangJson("MSE_ALARMS_JUNIPER", JUNIPER_ALARM_INPUT, false);

        assertNotNull(result);
        JSONObject alarm = result.getJSONObject("openconfig-alarms:alarms").getJSONObject("alarm");
        assertEquals("MIAM2K01-BSYS-RE0", alarm.getString("resource"));
        assertEquals("fpc11 tx lo pkt 0 : tx lo bytes 0 ", alarm.getString("text"));
        assertEquals("6", alarm.getString("priority"));

        verify(transService, times(1)).getMappingDetails();
        verify(transService, never()).validateYang(any());
    }

    @Test
    void jsonToYangJsonCallsValidateYangWhenValidateIsTrue() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);
        when(transService.validateYang(any(JsonToYangJsonRequest.class))).thenReturn("VALID");

        JSONObject result = yangTransformer.jsonToYangJson("MSE_ALARMS_JUNIPER", JUNIPER_ALARM_INPUT, true);

        assertNotNull(result);
        ArgumentCaptor<JsonToYangJsonRequest> captor = ArgumentCaptor.forClass(JsonToYangJsonRequest.class);
        verify(transService, times(1)).validateYang(captor.capture());
        assertEquals("MSE_ALARMS_JUNIPER", captor.getValue().getTopic());
        assertEquals(result.toString(), new JSONObject(captor.getValue().getJsonStr()).toString());
    }

    @Test
    void jsonToYangJsonThrowsOnUnknownTopic() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        Exception ex = assertThrows(Exception.class,
                () -> yangTransformer.jsonToYangJson("UNKNOWN_TOPIC", JUNIPER_ALARM_INPUT, false));

        assertEquals("Unable to find topic: UNKNOWN_TOPIC", ex.getMessage());
    }

    @Test
    void jsonToYangJsonThrowsOnEquipmentTopic() throws Exception {
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON);

        Exception ex = assertThrows(Exception.class,
                () -> yangTransformer.jsonToYangJson("UTS_EQUIPMENT_API", "{}", false));

        assertEquals("Equipment not supported yet: UTS_EQUIPMENT_API", ex.getMessage());
    }

    @Test
    void reloadMappingsClearsCacheAndFetchesUpdatedMappings() throws Exception {
        String updatedMappings = "["
                + "{"
                + "  \"topic\": \"NEW_TOPIC\","
                + "  \"isEquipmentTopic\": \"false\","
                + "  \"mappingObj\": {"
                + "    \"rootNode\": \"new-root\","
                + "    \"field\": {\"type\": \"string\", \"tag\": \"src\"}"
                + "  }"
                + "}"
                + "]";
        when(transService.getMappingDetails()).thenReturn(MAPPINGS_JSON, updatedMappings);

        // Initial load populates MSE_ALARMS_JUNIPER
        JSONObject initial = yangTransformer.jsonToYangJson("MSE_ALARMS_JUNIPER", JUNIPER_ALARM_INPUT, false);
        assertNotNull(initial.getJSONObject("openconfig-alarms:alarms"));

        // Reload replaces mappings with NEW_TOPIC only
        yangTransformer.reloadMappings();

        JSONObject reloaded = yangTransformer.jsonToYangJson("NEW_TOPIC", "{\"src\": \"updated\"}", false);
        assertEquals("updated", reloaded.getJSONObject("new-root").getString("field"));

        Exception ex = assertThrows(Exception.class,
                () -> yangTransformer.jsonToYangJson("MSE_ALARMS_JUNIPER", JUNIPER_ALARM_INPUT, false));
        assertEquals("Unable to find topic: MSE_ALARMS_JUNIPER", ex.getMessage());

        verify(transService, times(2)).getMappingDetails();
    }

    @Test
    void legacyTransformJuniperAlarmFlattensKvAndStringifiesNumericTopLevelFields() {
        JSONObject input = new JSONObject(JUNIPER_ALARM_INPUT);
        JSONObject result = TransformJuniperAlarm.transform(input);

        JSONObject inner = result.getJSONObject("data").getJSONObject("data");
        assertEquals("MIAM2K01-BSYS-RE0", inner.getString("systemId"));
        assertEquals("65535", inner.getString("componentId"));
        assertEquals("6", inner.getString("priority"));
        assertEquals("MIAM2K01-BSYS-RE0", inner.getString("hostname"));
        assertFalse(inner.has("logoptions"));
    }
}
