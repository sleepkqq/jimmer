package io.quarkiverse.jimmer.it.config.jsonmapping;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.node.MissingNode;

class AuthUserDeserializer extends ValueDeserializer<AuthUser> {
    @Override
    public AuthUser deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
        JsonNode jsonNode = deserializationContext.readTree(jsonParser);
        String authorities = readJsonNode(jsonNode, "authorities").asText();
        JsonNode passwordNode = readJsonNode(jsonNode, "password");
        String username = readJsonNode(jsonNode, "username").asText();
        String id = readJsonNode(jsonNode, "id").asText();
        String password = passwordNode.asText("");
        boolean enabled = readJsonNode(jsonNode, "enabled").asBoolean();
        boolean accountNonExpired = readJsonNode(jsonNode, "accountNonExpired").asBoolean();
        boolean credentialsNonExpired = readJsonNode(jsonNode, "credentialsNonExpired").asBoolean();
        boolean accountNonLocked = readJsonNode(jsonNode, "accountNonLocked").asBoolean();
        String tenantId = readJsonNode(jsonNode, "tenantId").asText();
        boolean deleteFlag = readJsonNode(jsonNode, "deleteFlag").asBoolean();
        return new AuthUser(id, username, password, authorities, accountNonExpired, accountNonLocked, credentialsNonExpired,
                enabled, tenantId, deleteFlag);
    }

    private JsonNode readJsonNode(JsonNode jsonNode, String field) {
        return jsonNode.has(field) ? jsonNode.get(field) : MissingNode.getInstance();
    }
}
