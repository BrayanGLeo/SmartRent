package cl.duoc.mssmartrentbff.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.LinkedHashMap;
import java.util.Map;

public class RabbitExchangeRequestDto {

    @NotBlank(message = "El nombre del exchange es obligatorio")
    @Size(min = 3, max = 128, message = "El nombre del exchange debe tener entre 3 y 128 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El nombre del exchange solo permite caracteres alfanuméricos, '.', '_' o '-'")
    private String name;

    @NotBlank(message = "El tipo de exchange es obligatorio")
    @Pattern(regexp = "^(?i)(direct|topic|fanout|headers)$", message = "El tipo debe ser direct, topic, fanout o headers")
    private String type = "direct";

    private Boolean durable = true;
    private Boolean autoDelete = false;
    private String description;

    public RabbitExchangeRequestDto() {
    }

    public RabbitExchangeRequestDto(String name, String type, Boolean durable, Boolean autoDelete) {
        this.name = name;
        this.type = type;
        this.durable = durable;
        this.autoDelete = autoDelete;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Boolean getDurable() { return durable; }
    public void setDurable(Boolean durable) { this.durable = durable; }
    public Boolean getAutoDelete() { return autoDelete; }
    public void setAutoDelete(Boolean autoDelete) { this.autoDelete = autoDelete; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (name != null) map.put("name", name);
        if (type != null) map.put("type", type);
        if (durable != null) map.put("durable", durable);
        if (autoDelete != null) map.put("autoDelete", autoDelete);
        if (description != null) map.put("description", description);
        return map;
    }
}
