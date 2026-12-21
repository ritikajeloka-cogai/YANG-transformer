package com.vzw.yang.rest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.StringWriter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.StringLayout;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vzw.yang.transformer.ucs.TransformJuniperPerf;

public class Log4ShellRegressionTest {

    private static final String LOOKUP = "${java:version}";
    private static final String PAYLOAD_MARKER = "payload-marker-7f3a";

    private final StringWriter captured = new StringWriter();
    private WriterAppender appender;
    private LoggerConfig loggerConfig;
    private LoggerContext context;

    @Before
    public void captureLogsWithConfiguredLayout() {
        context = (LoggerContext) LogManager.getContext(false);
        Configuration config = context.getConfiguration();
        StringLayout layout = (StringLayout) config.getAppender("LogToConsole").getLayout();
        appender = WriterAppender.createAppender(layout, null, captured, "regression-capture", false, true);
        appender.start();
        loggerConfig = config.getLoggerConfig("com.vzw");
        loggerConfig.addAppender(appender, null, null);
        context.updateLoggers();
    }

    @After
    public void removeCapture() {
        loggerConfig.removeAppender(appender.getName());
        appender.stop();
        context.updateLoggers();
    }

    @Test
    public void lookupInLoggedMessageIsNotExpanded() {
        LogManager.getLogger(YangApiService.class).info("probe " + LOOKUP);

        String logs = captured.toString();
        assertTrue(logs, logs.contains("probe " + LOOKUP));
        assertFalse(logs, logs.contains("Java version"));
    }

    @Test
    public void jsonToYangJsonDoesNotLogRequestBody() throws Exception {
        String body = "{\"topic\":\"" + LOOKUP + "\",\"jsonStr\":{\"note\":\"" + PAYLOAD_MARKER + " " + LOOKUP + "\"}}";

        new YangApiService().jsonToYangJson(null, body);

        String logs = captured.toString();
        assertFalse(logs, logs.contains(PAYLOAD_MARKER));
        assertFalse(logs, logs.contains("Java version"));
        assertTrue(logs, logs.contains("length = " + body.length()));
    }

    @Test
    public void validateDoesNotLogRequestBody() throws Exception {
        String body = "{\"topic\":\"t\",\"jsonStr\":{\"note\":\"" + PAYLOAD_MARKER + " " + LOOKUP + "\"}}";

        new YangApiService().validate(body);

        String logs = captured.toString();
        assertFalse(logs, logs.contains(PAYLOAD_MARKER));
        assertFalse(logs, logs.contains("Java version"));
        assertTrue(logs, logs.contains("length = " + body.length()));
    }

    @Test
    public void juniperPerfDoesNotLogPrefixValue() throws Exception {
        ObjectNode input = (ObjectNode) new ObjectMapper().readTree(
                "{\"kv\":[{\"key\":\"__prefix__\",\"str_value\":\"/" + PAYLOAD_MARKER + LOOKUP + "\"}]}");

        TransformJuniperPerf.transform(input);

        String logs = captured.toString();
        assertFalse(logs, logs.contains(PAYLOAD_MARKER));
        assertEquals(logs, -1, logs.indexOf("Java version"));
    }
}
