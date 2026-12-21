package com.vzw.yang.transformer.ucs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

class BaseTransformersTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String README_MSE_ALARMS_JUNIPER_PAYLOAD =
            "{ \"systemId\": \"MIAM2K01-BSYS-RE0\", \"componentId\": 65535, "
                    + "\"path\": \"sensor_1004:/junos/events/:/junos/events/:eventd\", "
                    + "\"sequenceNumber\": \"69910\", \"timestamp\": \"1564417305297\", "
                    + "\"kv\": [ "
                    + "{ \"key\": \"__timestamp__\", \"uintValue\": \"1564420471913\" }, "
                    + "{ \"key\": \"__junos_re_stream_creation_timestamp__\", \"uintValue\": \"1564417305297\" }, "
                    + "{ \"key\": \"__junos_re_payload_get_timestamp__\", \"uintValue\": \"1564417305297\" }, "
                    + "{ \"key\": \"__junos_re_event_timestamp__\", \"uintValue\": \"1564417305297\" }, "
                    + "{ \"key\": \"__prefix__\", \"strValue\": \"/junos/events/event[id='PIC' and type='3' and facility='20']/\" }, "
                    + "{ \"key\": \"timestamp/seconds\", \"uintValue\": \"1564417305\" }, "
                    + "{ \"key\": \"timestamp/microseconds\", \"uintValue\": \"243533\" }, "
                    + "{ \"key\": \"priority\", \"uintValue\": \"6\" }, "
                    + "{ \"key\": \"pid\", \"uintValue\": \"0\" }, "
                    + "{ \"key\": \"message\", \"strValue\": \"fpc11 tx lo pkt 0 : tx lo bytes 0 \" }, "
                    + "{ \"key\": \"hostname\", \"strValue\": \"MIAM2K01-BSYS-RE0\" }, "
                    + "{ \"key\": \"__prefix__\", \"strValue\": \"/junos/events/event[id='PIC' and type='3' and facility='20']/attributes[key='message']/\" }, "
                    + "{ \"key\": \"value\", \"strValue\": \"fpc11 tx lo pkt 0 : tx lo bytes 0 \" }, "
                    + "{ \"key\": \"__prefix__\", \"strValue\": \"/junos/events/event[id='PIC' and type='3' and facility='20']/\" }, "
                    + "{ \"key\": \"logoptions\", \"intValue\": \"0\" } "
                    + "] }";

    @Test
    void transformJuniperAlarmFlattensKvWrapsDataAndIgnoresIntValue() throws Exception {
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(README_MSE_ALARMS_JUNIPER_PAYLOAD);

        ObjectNode result = TransformJuniperAlarm.transform(input);

        assertTrue(result.has("data"));
        assertTrue(result.get("data").has("data"));
        JsonNode inner = result.get("data").get("data");

        // Non-kv fields preserved with original types
        assertEquals("MIAM2K01-BSYS-RE0", inner.get("systemId").asText());
        assertEquals(65535, inner.get("componentId").asInt());
        assertEquals("sensor_1004:/junos/events/:/junos/events/:eventd", inner.get("path").asText());
        assertEquals("69910", inner.get("sequenceNumber").asText());
        assertEquals("1564417305297", inner.get("timestamp").asText());
        assertFalse(inner.has("kv"));

        // kv uintValue entries flattened
        assertEquals("1564420471913", inner.get("__timestamp__").asText());
        assertEquals("1564417305297", inner.get("__junos_re_stream_creation_timestamp__").asText());
        assertEquals("1564417305297", inner.get("__junos_re_payload_get_timestamp__").asText());
        assertEquals("1564417305297", inner.get("__junos_re_event_timestamp__").asText());
        assertEquals("1564417305", inner.get("timestamp/seconds").asText());
        assertEquals("243533", inner.get("timestamp/microseconds").asText());
        assertEquals("6", inner.get("priority").asText());
        assertEquals("0", inner.get("pid").asText());

        // kv strValue entries flattened (last __prefix__ wins)
        assertEquals("fpc11 tx lo pkt 0 : tx lo bytes 0 ", inner.get("message").asText());
        assertEquals("MIAM2K01-BSYS-RE0", inner.get("hostname").asText());
        assertEquals("fpc11 tx lo pkt 0 : tx lo bytes 0 ", inner.get("value").asText());
        assertEquals("/junos/events/event[id='PIC' and type='3' and facility='20']/",
                inner.get("__prefix__").asText());

        // intValue entry is ignored by TransformJuniperAlarm
        assertFalse(inner.has("logoptions"));
    }

    @Test
    void transformJuniperPerfBuildsNestedPerfHierarchyAndHandlesEncodedSlashes() throws Exception {
        String payload = "{"
                + "\"system_id\": \"ROUTER-01\","
                + "\"timestamp\": 1564417305297,"
                + "\"kv\": ["
                + "  {\"key\": \"__prefix__\", \"str_value\": \"/interfaces/interface[name='et-0/0/0']/state/\"},"
                + "  {\"key\": \"counters/in-octets\", \"uint_value\": \"123456\"},"
                + "  {\"key\": \"counters/out-octets\", \"int_value\": \"789012\"},"
                + "  {\"key\": \"ignored_no_slash\", \"str_value\": \"skip\"},"
                + "  {\"key\": \"__prefix__\", \"str_value\": \"/interfaces/interface[name='et-0/0/0']/subinterfaces/subinterface[index='0']/state/\"},"
                + "  {\"key\": \"counters/in-pkts\", \"uint_value\": \"42\"}"
                + "]"
                + "}";
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(payload);

        ObjectNode result = TransformJuniperPerf.transform(input);

        assertEquals("ROUTER-01", result.get("system_id").asText());
        assertEquals(1564417305297L, result.get("timestamp").asLong());
        assertFalse(result.has("kv"));

        JsonNode perf = result.get("perf");
        assertNotNull(perf);
        JsonNode iface = perf.path("interfaces").path("interface").path("et-0/0/0");
        assertEquals("et-0/0/0", iface.get("name").asText());
        assertEquals("123456", iface.path("state").path("counters").get("in-octets").asText());
        assertEquals("789012", iface.path("state").path("counters").get("out-octets").asText());
        assertFalse(iface.path("state").has("ignored_no_slash"));

        JsonNode subiface = iface.path("subinterfaces").path("subinterface").path("0");
        assertEquals("0", subiface.get("index").asText());
        assertEquals("42", subiface.path("state").path("counters").get("in-pkts").asText());
    }

    @Test
    void transformCiscoControlPlaneExtractsNestedFieldsAndPreservesRawPayload() throws Exception {
        String payload = "{"
                + "\"push.notification\": {"
                + "  \"push.notification-id\": 9876543210,"
                + "  \"push.time-of-update\": \"2020-01-15T12:00:00Z\","
                + "  \"push.entity\": {"
                + "    \"nd.fdn\": \"MD=CISCO_EPNM!ND=ASR9K-01\""
                + "  }"
                + "}"
                + "}";
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(payload);

        ObjectNode result = TransformCiscoControlPlane.transform(input);

        JsonNode inner = result.path("data").path("data");
        assertEquals("INFO", inner.get("severity").asText());
        assertEquals("EPNM Control Plane message", inner.get("text").asText());
        assertEquals("MD=CISCO_EPNM!ND=ASR9K-01", inner.get("resource").asText());
        assertEquals(9876543210L, inner.get("id").asLong());
        assertEquals("2020-01-15T12:00:00Z", inner.get("timestamp").asText());
        assertEquals(input.toString(), result.get("raw").asText());
    }

    @Test
    void transformCiscoControlPlaneActiveAlarmExtractsNestedFieldsAndPreservesRawPayload() throws Exception {
        String payload = "{"
                + "\"com.response-message\": {"
                + "  \"com.data\": {"
                + "    \"nd.alarm\": {"
                + "      \"nd.name\": \"BGP-SESSION-DOWN\","
                + "      \"nd.creation-time\": \"2020-02-20T08:30:00Z\""
                + "    }"
                + "  }"
                + "}"
                + "}";
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(payload);

        ObjectNode result = TransformCiscoControlPlaneActiveAlarm.transform(input);

        JsonNode inner = result.path("data").path("data");
        assertEquals("INFO", inner.get("severity").asText());
        assertEquals("EPNM Control Plane Active Alarms", inner.get("text").asText());
        assertEquals("BGP-SESSION-DOWN", inner.get("resource").asText());
        assertEquals("2020-02-20T08:30:00Z", inner.get("id").asText());
        assertEquals("2020-02-20T08:30:00Z", inner.get("timestamp").asText());
        assertEquals(input.toString(), result.get("raw").asText());
    }
}
