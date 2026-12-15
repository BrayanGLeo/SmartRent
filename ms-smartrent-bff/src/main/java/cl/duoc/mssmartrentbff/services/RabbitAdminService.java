package cl.duoc.mssmartrentbff.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class RabbitAdminService {

    private static final Pattern VALID_NAME = Pattern.compile("^[a-zA-Z0-9._-]+$");
    private static final Set<String> VALID_EXCHANGE_TYPES = Set.of("direct", "topic", "fanout", "headers");
    private static final Set<String> OFFICIAL_QUEUES = Set.of(
            "q.cmd.email", "q.cmd.prep", "q.rentals.order.created",
            "q.cmd.email.dlq", "q.cmd.prep.dlq", "q.rentals.order.created.dlq"
    );
    private static final Set<String> OFFICIAL_EXCHANGES = Set.of(
            "cmd.direct", "smartrent.exchange", "smartrent.topic", "x.notify"
    );
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_OF_MAPS =
            new ParameterizedTypeReference<>() {};

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String username;
    private final String password;
    private final String encodedVhost;

    @Autowired
    public RabbitAdminService(
            @Value("${smartrent.rabbitmq.management.url:http://localhost:15672}") String baseUrl,
            @Value("${smartrent.rabbitmq.management.username:guest}") String username,
            @Value("${smartrent.rabbitmq.management.password:guest}") String password,
            @Value("${smartrent.rabbitmq.management.vhost:/}") String vhost,
            @Value("${smartrent.rabbitmq.management.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${smartrent.rabbitmq.management.read-timeout-ms:8000}") int readTimeoutMs) {
        this(buildRestTemplate(connectTimeoutMs, readTimeoutMs), baseUrl, username, password, vhost);
    }

    RabbitAdminService(RestTemplate restTemplate, String baseUrl, String username, String password, String vhost) {
        this.restTemplate = restTemplate;
        this.baseUrl = trimTrailingSlash(baseUrl);
        this.username = username != null ? username : "guest";
        this.password = password != null ? password : "guest";
        this.encodedVhost = encodeSegment(vhost != null && !vhost.isBlank() ? vhost : "/");
    }

    private static RestTemplate buildRestTemplate(int connectTimeoutMs, int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return new RestTemplate(factory);
    }

    public List<Map<String, Object>> listQueues() {
        URI uri = URI.create(baseUrl + "/api/queues/" + encodedVhost);
        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                uri, HttpMethod.GET, new HttpEntity<>(authHeaders()), LIST_OF_MAPS
        );
        List<Map<String, Object>> rawList = response.getBody();
        if (rawList == null) {
            return List.of();
        }
        List<Map<String, Object>> mapped = new ArrayList<>(rawList.size());
        for (Map<String, Object> raw : rawList) {
            mapped.add(mapQueue(raw));
        }
        return mapped;
    }

    public Map<String, Object> createQueue(Map<String, Object> queueRequest) {
        if (queueRequest == null) {
            throw new IllegalArgumentException("El cuerpo de la cola es requerido");
        }
        String name = requireValidName(queueRequest.get("name"), "cola");
        boolean durable = booleanOrDefault(queueRequest.get("durable"), true);
        boolean autoDelete = booleanOrDefault(queueRequest.get("autoDelete"), false);

        Map<String, Object> arguments = new LinkedHashMap<>();
        Object dlqObj = queueRequest.get("dlqAssociated");
        if (dlqObj != null && !dlqObj.toString().isBlank()) {
            arguments.put("x-dead-letter-exchange", "");
            arguments.put("x-dead-letter-routing-key", dlqObj.toString().trim());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("durable", durable);
        body.put("auto_delete", autoDelete);
        body.put("arguments", arguments);

        URI uri = URI.create(baseUrl + "/api/queues/" + encodedVhost + "/" + encodeSegment(name));
        restTemplate.exchange(uri, HttpMethod.PUT, new HttpEntity<>(body, jsonAuthHeaders()), Void.class);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", name);
        result.put("type", name.endsWith(".dlq") ? "dlq" : "standard");
        result.put("durable", durable);
        result.put("autoDelete", autoDelete);
        if (dlqObj != null && !dlqObj.toString().isBlank()) {
            result.put("dlqAssociated", dlqObj.toString().trim());
        }
        result.put("isOfficial", OFFICIAL_QUEUES.contains(name));
        return result;
    }

    public void deleteQueue(String name) {
        String validName = requireValidName(name, "cola");
        URI uri = URI.create(baseUrl + "/api/queues/" + encodedVhost + "/" + encodeSegment(validName));
        restTemplate.exchange(uri, HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
    }

    public List<Map<String, Object>> listExchanges(boolean includeInternal) {
        URI uri = URI.create(baseUrl + "/api/exchanges/" + encodedVhost);
        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                uri, HttpMethod.GET, new HttpEntity<>(authHeaders()), LIST_OF_MAPS
        );
        List<Map<String, Object>> rawList = response.getBody();
        if (rawList == null) {
            return List.of();
        }
        List<Map<String, Object>> mapped = new ArrayList<>();
        for (Map<String, Object> raw : rawList) {
            String name = String.valueOf(raw.getOrDefault("name", ""));
            if (!includeInternal && (name.isBlank() || name.startsWith("amq."))) {
                continue;
            }
            mapped.add(mapExchange(raw));
        }
        return mapped;
    }

    public Map<String, Object> createExchange(Map<String, Object> exchangeRequest) {
        if (exchangeRequest == null) {
            throw new IllegalArgumentException("El cuerpo del exchange es requerido");
        }
        String name = requireValidName(exchangeRequest.get("name"), "exchange");
        String type = String.valueOf(exchangeRequest.getOrDefault("type", "direct"))
                .trim().toLowerCase(Locale.ROOT);
        if (!VALID_EXCHANGE_TYPES.contains(type)) {
            throw new IllegalArgumentException("Tipo de exchange inválido: " + type);
        }
        boolean durable = booleanOrDefault(exchangeRequest.get("durable"), true);
        boolean autoDelete = booleanOrDefault(exchangeRequest.get("autoDelete"), false);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type);
        body.put("durable", durable);
        body.put("auto_delete", autoDelete);
        body.put("internal", false);
        body.put("arguments", Map.of());

        URI uri = URI.create(baseUrl + "/api/exchanges/" + encodedVhost + "/" + encodeSegment(name));
        restTemplate.exchange(uri, HttpMethod.PUT, new HttpEntity<>(body, jsonAuthHeaders()), Void.class);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", name);
        result.put("type", type);
        result.put("durable", durable);
        result.put("autoDelete", autoDelete);
        result.put("isOfficial", OFFICIAL_EXCHANGES.contains(name));
        return result;
    }

    public void deleteExchange(String name) {
        String validName = requireValidName(name, "exchange");
        URI uri = URI.create(baseUrl + "/api/exchanges/" + encodedVhost + "/" + encodeSegment(validName));
        restTemplate.exchange(uri, HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
    }

    public List<Map<String, Object>> listBindings() {
        URI uri = URI.create(baseUrl + "/api/bindings/" + encodedVhost);
        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                uri, HttpMethod.GET, new HttpEntity<>(authHeaders()), LIST_OF_MAPS
        );
        List<Map<String, Object>> rawList = response.getBody();
        if (rawList == null) {
            return List.of();
        }
        List<Map<String, Object>> mapped = new ArrayList<>();
        for (Map<String, Object> raw : rawList) {
            String source = String.valueOf(raw.getOrDefault("source", ""));
            if (source.isBlank()) {
                continue;
            }
            mapped.add(mapBinding(raw));
        }
        return mapped;
    }

    public Map<String, Object> createBinding(Map<String, Object> bindingRequest) {
        if (bindingRequest == null) {
            throw new IllegalArgumentException("El cuerpo del binding es requerido");
        }
        String source = requireValidName(bindingRequest.get("source"), "exchange origen");
        String destination = requireValidName(bindingRequest.get("destination"), "cola destino");
        String routingKey = bindingRequest.get("routingKey") != null
                ? bindingRequest.get("routingKey").toString().trim()
                : "";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("routing_key", routingKey);
        body.put("arguments", Map.of());

        URI uri = URI.create(baseUrl + "/api/bindings/" + encodedVhost
                + "/e/" + encodeSegment(source)
                + "/q/" + encodeSegment(destination));
        restTemplate.exchange(uri, HttpMethod.POST, new HttpEntity<>(body, jsonAuthHeaders()), Void.class);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", routingKey.isEmpty() ? "~" : routingKey);
        result.put("propertiesKey", routingKey.isEmpty() ? "~" : routingKey);
        result.put("source", source);
        result.put("destination", destination);
        result.put("routingKey", routingKey);
        return result;
    }

    public void deleteBinding(Map<String, Object> bindingRequest) {
        if (bindingRequest == null) {
            throw new IllegalArgumentException("Se requieren source, destination y routingKey/propertiesKey para eliminar un binding");
        }
        String source = requireValidName(bindingRequest.get("source"), "exchange origen");
        String destination = requireValidName(bindingRequest.get("destination"), "cola destino");
        String propsKey = firstNonBlank(
                bindingRequest.get("propertiesKey"),
                bindingRequest.get("routingKey"),
                bindingRequest.get("id")
        );
        if (propsKey == null || propsKey.isBlank()) {
            propsKey = "~";
        }

        URI uri = URI.create(baseUrl + "/api/bindings/" + encodedVhost
                + "/e/" + encodeSegment(source)
                + "/q/" + encodeSegment(destination)
                + "/" + encodeSegment(propsKey));
        restTemplate.exchange(uri, HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
    }

    private Map<String, Object> mapQueue(Map<String, Object> raw) {
        String name = String.valueOf(raw.getOrDefault("name", ""));
        Map<String, Object> mapped = new LinkedHashMap<>();
        mapped.put("name", name);
        mapped.put("type", name.toLowerCase(Locale.ROOT).endsWith(".dlq") ? "dlq" : "standard");
        mapped.put("durable", booleanOrDefault(raw.get("durable"), true));
        mapped.put("autoDelete", booleanOrDefault(raw.get("auto_delete"), false));
        mapped.put("messages", numberOrZero(raw.get("messages")));
        mapped.put("messagesReady", numberOrZero(raw.get("messages_ready")));
        mapped.put("messagesUnacknowledged", numberOrZero(raw.get("messages_unacknowledged")));
        mapped.put("consumers", numberOrZero(raw.get("consumers")));
        mapped.put("state", String.valueOf(raw.getOrDefault("state", "running")));
        mapped.put("isOfficial", OFFICIAL_QUEUES.contains(name));

        Object argsObj = raw.get("arguments");
        if (argsObj instanceof Map<?, ?> argsMap) {
            Object dlq = argsMap.get("x-dead-letter-routing-key");
            if (dlq != null && !dlq.toString().isBlank()) {
                mapped.put("dlqAssociated", dlq.toString());
            }
        }
        return mapped;
    }

    private Map<String, Object> mapExchange(Map<String, Object> raw) {
        String name = String.valueOf(raw.getOrDefault("name", ""));
        Map<String, Object> mapped = new LinkedHashMap<>();
        mapped.put("name", name);
        mapped.put("type", String.valueOf(raw.getOrDefault("type", "direct")));
        mapped.put("durable", booleanOrDefault(raw.get("durable"), true));
        mapped.put("autoDelete", booleanOrDefault(raw.get("auto_delete"), false));
        mapped.put("internal", booleanOrDefault(raw.get("internal"), false));
        mapped.put("isOfficial", OFFICIAL_EXCHANGES.contains(name));
        return mapped;
    }

    private Map<String, Object> mapBinding(Map<String, Object> raw) {
        String propertiesKey = String.valueOf(raw.getOrDefault("properties_key", ""));
        String routingKey = String.valueOf(raw.getOrDefault("routing_key", ""));
        Map<String, Object> mapped = new LinkedHashMap<>();
        mapped.put("id", propertiesKey.isBlank() ? routingKey : propertiesKey);
        mapped.put("propertiesKey", propertiesKey);
        mapped.put("source", String.valueOf(raw.getOrDefault("source", "")));
        mapped.put("destination", String.valueOf(raw.getOrDefault("destination", "")));
        mapped.put("destinationType", String.valueOf(raw.getOrDefault("destination_type", "queue")));
        mapped.put("routingKey", routingKey);
        return mapped;
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        String basic = Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        headers.set(HttpHeaders.AUTHORIZATION, "Basic " + basic);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return headers;
    }

    private HttpHeaders jsonAuthHeaders() {
        HttpHeaders headers = authHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private static String requireValidName(Object rawName, String label) {
        if (rawName == null || rawName.toString().isBlank()) {
            throw new IllegalArgumentException("El nombre de " + label + " es requerido");
        }
        String trimmed = rawName.toString().trim();
        if (!VALID_NAME.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Nombre de " + label + " inválido: " + trimmed);
        }
        return trimmed;
    }

    private static String encodeSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "http://localhost:15672";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static boolean booleanOrDefault(Object value, boolean defaultVal) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value != null) {
            return Boolean.parseBoolean(value.toString());
        }
        return defaultVal;
    }

    private static long numberOrZero(Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        return 0L;
    }

    private static String firstNonBlank(Object... values) {
        for (Object value : values) {
            if (value != null && !value.toString().isBlank()) {
                return value.toString().trim();
            }
        }
        return null;
    }
}
