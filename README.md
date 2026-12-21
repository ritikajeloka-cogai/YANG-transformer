JSON to OpenConfig YANG JSON Transformer
========================================

This directory contains the Java 21 / Spring Boot 3 JSON to OpenConfig YANG JSON transformer (`jtransformer`). This software is used to help onboard equipment that is not yet fully OpenConfig compliant. Using this software enables companies that want to talk OpenConfig JSON to utilize this equipment without having to change their code as new devices are added, enabling quick deployment of equipment without complex coding logic for handling telemetry, alarms, and configurations.

The `jtransformer` service requires `yang-validator` to be running for access to data mappings. `yang-validator` can be found here: https://github.com/Verizon/YANG-validator. When running `jtransformer`, first start `yang-validator` following its instructions, then follow the `jtransformer` instructions below. Should `yang-validator` need to be started on a separate host or port, configure its IP and port in `src/main/resources/pyang.properties`.

Prerequisites
-------------
- Java 21 (JDK 21, e.g. Eclipse Temurin 21)
- Maven 3.9+
- Docker (optional, for containerized builds and execution)

Build
-----
```bash
mvn package
```

The packaged Spring Boot executable JAR is produced at `target/jtransformer-1.0.jar`.

Run
---
```bash
mvn spring-boot:run
```

Or run the packaged JAR directly:

```bash
java -jar target/jtransformer-1.0.jar
```

The application listens on port `8082`.

Build and Run with Docker
-------------------------
The `Dockerfile` uses a multi-stage Java 21 build (`maven:3.9.9-eclipse-temurin-21-alpine` builder and `eclipse-temurin:21-jre-alpine` runtime) running as the non-root `torrera` user with a built-in Actuator health check.

```bash
docker build -t jtransformer .
docker run --rm -it -p 8082:8082 jtransformer
```

To map to a different host port (for example `8088`):

```bash
docker run --rm -it -p 8088:8082 jtransformer
```

Access Docker Logs
------------------
```bash
docker ps
docker logs -f <container_id>
docker exec -it <container_id> sh
```

Application logs inside the container are written to `/app/logs/app.log`.

Health Check
------------
Spring Boot Actuator exposes the health endpoint at:

- http://localhost:8082/actuator/health

OpenAPI / Swagger UI
--------------------
Interactive API documentation (Swagger UI) and the OpenAPI 3 specification are available at:

- Swagger UI: http://localhost:8082/swagger-ui.html
- OpenAPI JSON: http://localhost:8082/v3/api-docs

Test Transformations
--------------------
```json
{"topic": "MSE_ALARMS_JUNIPER", "jsonStr": { "systemId": "MIAM2K01-BSYS-RE0", "componentId": 65535, "path": "sensor_1004:/junos/events/:/junos/events/:eventd", "sequenceNumber": "69910", "timestamp": "1564417305297", "kv": [ { "key": "__timestamp__", "uintValue": "1564420471913" }, { "key": "__junos_re_stream_creation_timestamp__", "uintValue": "1564417305297" }, { "key": "__junos_re_payload_get_timestamp__", "uintValue": "1564417305297" }, { "key": "__junos_re_event_timestamp__", "uintValue": "1564417305297" }, { "key": "__prefix__", "strValue": "/junos/events/event[id='PIC' and type='3' and facility='20']/" }, { "key": "timestamp/seconds", "uintValue": "1564417305" }, { "key": "timestamp/microseconds", "uintValue": "243533" }, { "key": "priority", "uintValue": "6" }, { "key": "pid", "uintValue": "0" }, { "key": "message", "strValue": "fpc11 tx lo pkt 0 : tx lo bytes 0 " }, { "key": "hostname", "strValue": "MIAM2K01-BSYS-RE0" }, { "key": "__prefix__", "strValue": "/junos/events/event[id='PIC' and type='3' and facility='20']/attributes[key='message']/" }, { "key": "value", "strValue": "fpc11 tx lo pkt 0 : tx lo bytes 0 " }, { "key": "__prefix__", "strValue": "/junos/events/event[id='PIC' and type='3' and facility='20']/" }, { "key": "logoptions", "intValue": "0" } ] }, "validate": false}
```

Test Validation
---------------
```json
{"topic": "ENMV_SAMSUNG5G_CPEDATA", "jsonStr": {"perfdata": {"eventTime": "2019-03-23T02:50:00+00:00", "annotatedFamilyId": "CPE_RESOURCE", "neId": "100", "neType": "cpefama", "familyId": 601, "neVersion": "v_0_2_3_28", "indexData": {"0": {"indexId": 0, "indexName": "CPE ID", "indexValue": "20dbab03f5ec"}}, "payloadData": {"0": {"typeId": 0, "valueUnit": "%", "typeValue": "2.066667", "valueType": "float", "typeName": "ControlCpuUsage"}, "1": {"typeId": 1, "valueUnit": "%", "typeValue": "26.000000", "valueType": "float", "typeName": "MemoryUsage"}, "2": {"typeId": 2, "valueUnit": "%", "typeValue": "10.000000", "valueType": "float", "typeName": "DiskUsage"}, "3": {"typeId": 3, "valueUnit": "u00b0C", "typeValue": "27.000000", "valueType": "float", "typeName": "Temperature"}}}}}
```
