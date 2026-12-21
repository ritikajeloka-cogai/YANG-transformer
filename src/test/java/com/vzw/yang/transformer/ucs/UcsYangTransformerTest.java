package com.vzw.yang.transformer.ucs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.text.SimpleDateFormat;
import java.util.Calendar;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

class UcsYangTransformerTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    void convertToYangJsonThrowsWhenMappingObjIsNull() throws Exception {
        YangTransformer transformer = new YangTransformer();
        MappingDetail md = new MappingDetail("EMPTY_TOPIC", (JsonNode) null);
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree("{\"a\":\"b\"}");

        Exception ex = assertThrows(Exception.class,
                () -> transformer.convertToYangJson(md, input, false));
        assertEquals("No mappings loaded", ex.getMessage());
    }

    @Test
    void convertToYangJsonWrapsInputDirectlyUnderRootNodeWhenNoDictMappingsPresent() throws Exception {
        YangTransformer transformer = new YangTransformer();
        JsonNode mapping = OBJECT_MAPPER.readTree("{\"rootNode\": \"openconfig-direct\"}");
        MappingDetail md = new MappingDetail("DIRECT_TOPIC", mapping);
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree("{\"device\": \"R1\", \"count\": 3}");

        String outputStr = transformer.convertToYangJson(md, input, false);
        JsonNode output = OBJECT_MAPPER.readTree(outputStr);

        assertEquals("R1", output.path("openconfig-direct").get("device").asText());
        assertEquals(3, output.path("openconfig-direct").get("count").asInt());
    }

    @Test
    void convertToYangJsonInvokesBaseTransformerAndMapsFields() throws Exception {
        YangTransformer transformer = new YangTransformer();
        String mappingJson = "{"
                + "\"modelName\": \"openconfig-alarms\","
                + "\"rootNode\": \"openconfig-alarms:alarms\","
                + "\"basetransformer\": \"juniper.TransformJuniperAlarm.transform\","
                + "\"alarm\": {"
                + "  \"type\": \"grouping\","
                + "  \"tag\": \"data->data\","
                + "  \"grouping\": {"
                + "    \"resource\": {\"type\": \"string\", \"tag\": \"hostname\"},"
                + "    \"text\": {\"type\": \"string\", \"tag\": \"message\"},"
                + "    \"severity\": {\"type\": \"string\", \"tag\": \"priority\", \"convert\": \"map\", \"mapname\": \"juniperPrio\", \"maplist\": \"6=MINOR,3=CRITICAL,def=UNKNOWN\"},"
                + "    \"componentId\": {\"type\": \"int\", \"tag\": \"componentId\"},"
                + "    \"rootSystemId\": {\"type\": \"string\", \"tag\": \"ROOT->systemId\"},"
                + "    \"raw\": {\"type\": \"rawAlarmText\"}"
                + "  }"
                + "}"
                + "}";
        String inputJson = "{"
                + "\"systemId\": \"MIAM2K01-BSYS-RE0\","
                + "\"componentId\": 65535,"
                + "\"kv\": ["
                + "  {\"key\": \"hostname\", \"strValue\": \"MIAM2K01-BSYS-RE0\"},"
                + "  {\"key\": \"message\", \"strValue\": \"fpc11 tx lo pkt 0\"},"
                + "  {\"key\": \"priority\", \"uintValue\": \"6\"}"
                + "]"
                + "}";

        MappingDetail md = new MappingDetail("MSE_ALARMS_JUNIPER", OBJECT_MAPPER.readTree(mappingJson));
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(inputJson);

        String outputStr = transformer.convertToYangJson(md, input, false);
        JsonNode alarm = OBJECT_MAPPER.readTree(outputStr)
                .path("openconfig-alarms:alarms")
                .path("alarm");

        assertEquals("MIAM2K01-BSYS-RE0", alarm.get("resource").asText());
        assertEquals("fpc11 tx lo pkt 0", alarm.get("text").asText());
        assertEquals("MINOR", alarm.get("severity").asText());
        assertEquals(65535, alarm.get("componentId").asInt());
        assertEquals("MIAM2K01-BSYS-RE0", alarm.get("rootSystemId").asText());
        assertEquals(input.toString(), alarm.get("raw").asText());
    }

    @Test
    void convertToYangJsonHandlesConversionsStringListMetaDataAndRawField() throws Exception {
        YangTransformer transformer = new YangTransformer();
        long epochMillis = 1564417305297L;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(epochMillis);
        String expectedFormattedDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(cal.getTime());

        String mappingJson = "{"
                + "\"rootNode\": \"alarm-root\","
                + "\"sevConvert1\": {\"type\": \"string\", \"tag\": \"event->severityCode\", \"convert\": \"convert1\"},"
                + "\"timeConvert2\": {\"type\": \"string\", \"tag\": \"event->epochMs\", \"convert\": \"convert2\"},"
                + "\"mappedDefault\": {\"type\": \"string\", \"tag\": \"event->unknownCode\", \"convert\": \"map\", \"mapname\": \"testMapDefault\", \"maplist\": \"1=ONE,def=FALLBACK\"},"
                + "\"regexPassthrough\": {\"type\": \"string\", \"tag\": \"event->regexVal\", \"convert\": \"re\", \"regex\": [\"[0-9]+\"]},"
                + "\"tags\": {\"type\": \"string-list\", \"tag\": \"event->csvTags\"},"
                + "\"firstFromArray\": {\"type\": \"string\", \"tag\": \"event->items->name\"},"
                + "\"count\": {\"type\": \"int\", \"tag\": \"event->count\"},"
                + "\"missingField\": {\"type\": \"string\", \"tag\": \"event->doesNotExist\"},"
                + "\"meta\": {\"type\": \"metaData\"},"
                + "\"rawText\": {\"type\": \"rawAlarmText\"}"
                + "}";

        String inputJson = "{"
                + "\"raw\": \"explicit-raw-payload\","
                + "\"metaData\": {\"source\": \"cameo\"},"
                + "\"event\": {"
                + "  \"severityCode\": \"prefix-mid-critical\","
                + "  \"epochMs\": \"" + epochMillis + "\","
                + "  \"unknownCode\": \"999\","
                + "  \"regexVal\": \"abc123def\","
                + "  \"csvTags\": \"alpha,beta,gamma\","
                + "  \"items\": [{\"name\": \"firstItem\"}, {\"name\": \"secondItem\"}],"
                + "  \"count\": 7"
                + "}"
                + "}";

        MappingDetail md = new MappingDetail("CONV_TOPIC", OBJECT_MAPPER.readTree(mappingJson));
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(inputJson);

        String outputStr = transformer.convertToYangJson(md, input, false);
        JsonNode root = OBJECT_MAPPER.readTree(outputStr).path("alarm-root");

        assertEquals("CRITICAL", root.get("sevConvert1").asText());
        assertEquals(expectedFormattedDate, root.get("timeConvert2").asText());
        assertEquals("FALLBACK", root.get("mappedDefault").asText());
        // Legacy behavior: Matcher.group() is called without find(), so catch leaves value unchanged
        assertEquals("abc123def", root.get("regexPassthrough").asText());

        assertTrue(root.get("tags").isArray());
        assertEquals(3, root.get("tags").size());
        assertEquals("alpha", root.get("tags").get(0).asText());
        assertEquals("beta", root.get("tags").get(1).asText());
        assertEquals("gamma", root.get("tags").get(2).asText());

        assertEquals("firstItem", root.get("firstFromArray").asText());
        assertEquals(7, root.get("count").asInt());
        assertFalse(root.has("missingField"));
        assertEquals("{\"source\":\"cameo\"}", root.get("meta").asText());
        assertEquals("explicit-raw-payload", root.get("rawText").asText());
    }

    @Test
    void convertToYangJsonHandlesListArraySingleObjectAndStringX() throws Exception {
        YangTransformer transformer = new YangTransformer();
        String mappingJson = "{"
                + "\"rootNode\": \"telemetry\","
                + "\"arrayList\": {"
                + "  \"type\": \"list\","
                + "  \"tag\": \"entries\","
                + "  \"key\": \"id\","
                + "  \"keys\": {"
                + "    \"id\": {\"type\": \"string\", \"tag\": \"id\"},"
                + "    \"metric\": {\"type\": \"int\", \"tag\": \"metric\"},"
                + "    \"labels\": {\"type\": \"string-list\", \"tag\": \"labels\"},"
                + "    \"nested\": {\"type\": \"grouping\", \"tag\": \"detail\", \"grouping\": {\"note\": {\"type\": \"string\", \"tag\": \"note\"}}}"
                + "  }"
                + "},"
                + "\"singleObjList\": {"
                + "  \"type\": \"list\","
                + "  \"tag\": \"singleEntry\","
                + "  \"key\": \"id\","
                + "  \"keys\": {"
                + "    \"id\": {\"type\": \"string\", \"tag\": \"id\"},"
                + "    \"val\": {\"type\": \"string\", \"tag\": \"val\"}"
                + "  }"
                + "},"
                + "\"stringxNode\": {"
                + "  \"type\": \"stringx\","
                + "  \"tag\": \"singleEntry\","
                + "  \"key\": \"id\","
                + "  \"keys\": {"
                + "    \"id\": {\"type\": \"string\", \"tag\": \"id\"},"
                + "    \"score\": {\"type\": \"int\", \"tag\": \"score\"}"
                + "  }"
                + "}"
                + "}";

        String inputJson = "{"
                + "\"entries\": ["
                + "  {\"id\": \"e1\", \"metric\": 10, \"labels\": \"x,y\", \"detail\": {\"note\": \"first\"}},"
                + "  {\"id\": \"e2\", \"metric\": 20, \"labels\": \"z\", \"detail\": {\"note\": \"second\"}}"
                + "],"
                + "\"singleEntry\": {\"id\": \"s1\", \"val\": \"hello\", \"score\": 99}"
                + "}";

        MappingDetail md = new MappingDetail("LIST_TOPIC", OBJECT_MAPPER.readTree(mappingJson));
        ObjectNode input = (ObjectNode) OBJECT_MAPPER.readTree(inputJson);

        String outputStr = transformer.convertToYangJson(md, input, false);
        JsonNode root = OBJECT_MAPPER.readTree(outputStr).path("telemetry");

        // Array list keyed by "id"
        JsonNode e1 = root.path("arrayList").path("e1");
        assertEquals("e1", e1.get("id").asText());
        assertEquals(10, e1.get("metric").asInt());
        assertEquals(2, e1.get("labels").size());
        assertEquals("x", e1.get("labels").get(0).asText());
        assertEquals("first", e1.path("nested").get("note").asText());

        JsonNode e2 = root.path("arrayList").path("e2");
        assertEquals("e2", e2.get("id").asText());
        assertEquals(20, e2.get("metric").asInt());
        assertEquals("second", e2.path("nested").get("note").asText());

        // Single object list fallback
        JsonNode s1 = root.path("singleObjList").path("s1");
        assertEquals("s1", s1.get("id").asText());
        assertEquals("hello", s1.get("val").asText());

        // stringx node
        JsonNode sx = root.path("stringxNode").path("s1");
        assertEquals("s1", sx.get("id").asText());
        assertEquals(99, sx.get("score").asInt());
    }
}
