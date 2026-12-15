package cl.duoc.mssmartrentbff.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.LinkedHashMap;
import java.util.Map;

public class RabbitQueueRequestDto {

    @NotBlank(message = "El nombre de la cola es obligatorio")
    @Size(min = 3, max = 128, message = "El nombre de la cola debe tener entre 3 y 128 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El nombre de la cola solo permite caracteres alfanuméricos, '.', '_' o '-'")
    private String name;

    private String type = "standard";
    private Boolean durable = true;
    private Boolean autoDelete = false;

    @Pattern(regexp = "^$|^[a-zA-Z0-9._-]+$", message = "El nombre de la DLQ asociada es inválido")
    private String dlqAssociated;

    private String purpose;

    public RabbitQueueRequestDto() {
    }

    public RabbitQueueRequestDto(String name, Boolean durable, Boolean autoDelete, String dlqAssociated) {
        this.name = name;
        this.durable = durable;
        this.autoDelete = autoDelete;
        this.dlqAssociated = dlqAssociated;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Boolean getDurable() { return durable; }
    public void setDurable(Boolean durable) { this.durable = durable; }
    public Boolean getAutoDelete() { return autoDelete; }
    public void setAutoDelete(Boolean autoDelete) { this.autoDelete = autoDelete; }
    public String getDlqAssociated() { return dlqAssociated; }
    public void setDlqAssociated(String dlqAssociated) { this.dlqAssociated = dlqAssociated; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (name != null) map.put("name", name);
        if (type != null) map.put("type", type);
        if (durable != null) map.put("durable", durable);
        if (autoDelete != null) map.put("autoDelete", autoDelete);
        if (dlqAssociated != null && !dlqAssociated.isBlank()) map.put("dlqAssociated", dlqAssociated);
        if (purpose != null) map.put("purpose", purpose);
        return map;
    }
}
