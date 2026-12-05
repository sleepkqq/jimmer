package io.quarkiverse.jimmer.runtime.cloud;

import java.nio.charset.StandardCharsets;

import jakarta.enterprise.inject.Default;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.ws.rs.core.MediaType;

import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.runtime.MicroServiceExporter;
import org.jboss.logging.Logger;

import io.vertx.core.Handler;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.ext.web.RoutingContext;
import tools.jackson.databind.json.JsonMapper;

public abstract class AbstractMicroServiceExporterHandler implements Handler<RoutingContext> {

    private static final Logger log = Logger.getLogger(AbstractMicroServiceExporterHandler.class);

    protected JsonMapper objectMapper;

    protected MicroServiceExporter exporter;

    protected boolean setup = false;

    @Override
    public abstract void handle(RoutingContext routingContext);

    protected void setup() {
        Instance<JSqlClient> jSqlClientInstance = CDI.current().select(JSqlClient.class,
                Default.Literal.INSTANCE);

        JSqlClient jSqlClient;
        if (jSqlClientInstance.isUnsatisfied()) {
            jSqlClient = null;
        } else if (jSqlClientInstance.isAmbiguous()) {
            jSqlClient = jSqlClientInstance.iterator().next();
            log.warnf("Multiple JimmerBuildTimeConfig registries present. Using %s with the built in scrape endpoint",
                    jSqlClientInstance);
        } else {
            jSqlClient = jSqlClientInstance.get();
        }

        Instance<JsonMapper> objectMapperInstance = CDI.current().select(JsonMapper.class,
                Default.Literal.INSTANCE);

        if (objectMapperInstance.isUnsatisfied()) {
            objectMapper = null;
        } else if (objectMapperInstance.isAmbiguous()) {
            objectMapper = objectMapperInstance.iterator().next();
            log.warnf("Multiple JimmerBuildTimeConfig registries present. Using %s with the built in scrape endpoint",
                    jSqlClientInstance);
        } else {
            objectMapper = objectMapperInstance.get();
        }

        assert jSqlClient != null;
        exporter = new MicroServiceExporter(jSqlClient);

        setup = true;
    }

    protected void doHandle(HttpServerResponse response, String stringResult) {
        response.putHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON)
                .end(Buffer.buffer(stringResult.getBytes(StandardCharsets.UTF_8)));
    }
}
