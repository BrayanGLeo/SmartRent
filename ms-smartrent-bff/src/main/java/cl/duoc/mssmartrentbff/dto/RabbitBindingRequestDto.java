package cl.duoc.mssmartrentbff.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.LinkedHashMap;
import java.util.Map;

public class RabbitBindingRequestDto {

    private String id;

    @NotBlank(message = "El exchange origen (source) es obligatorio")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Nombre de exchange origen inválido")
    private String source;

    @NotBlank(message = "La cola destino (destination) es obligatoria")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Nombre de cola destino inválido")
    private String destination;

    @Pattern(regexp = "^[a-zA-Z0-9.*#_-]*$", message = "Routing key contiene caracteres no permitidos")
    private String routingKey = "";

    private String propertiesKey;

    public RabbitBindingRequestDto() {
    }

    public RabbitBindingRequestDto(String source, String destination, String routingKey) {
        this.source = source;
        this.destination = destination;
        this.routingKey = routingKey;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getRoutingKey() { return routingKey; }
    public void setRoutingKey(String routingKey) { this.routingKey = routingKey; }
    public String getPropertiesKey() { return propertiesKey; }
    public void setPropertiesKey(String propertiesKey) { this.propertiesKey = propertiesKey; }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (id != null) map.put("id", id);
        if (source != null) map.put("source", source);
        if (destination != null) map.put("destination", destination);
        if (routingKey != null) map.put("routingKey", routingKey);
        if (propertiesKey != null) map.put("propertiesKey", propertiesKey);
        return map;
    }
}
