package cl.duoc.mssmartrentbff.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

public class KafkaTopicRequestDto {

    @NotBlank(message = "El nombre del tópico es obligatorio")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El nombre del tópico solo permite caracteres alfanuméricos, '.', '_' o '-'")
    private String name;

    @Min(value = 1, message = "El número mínimo de particiones es 1")
    @Max(value = 64, message = "El número máximo de particiones es 64")
    private Integer partitions = 3;

    @Min(value = 1, message = "El factor de replicación mínimo es 1")
    @Max(value = 3, message = "El factor de replicación máximo para el clúster es 3")
    private Short replicationFactor = 3;

    private Map<String, String> configs;

    public KafkaTopicRequestDto() {
    }

    public KafkaTopicRequestDto(String name, Integer partitions, Short replicationFactor, Map<String, String> configs) {
        this.name = name;
        this.partitions = partitions;
        this.replicationFactor = replicationFactor;
        this.configs = configs;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getPartitions() {
        return partitions;
    }

    public void setPartitions(Integer partitions) {
        this.partitions = partitions;
    }

    public Short getReplicationFactor() {
        return replicationFactor;
    }

    public void setReplicationFactor(Short replicationFactor) {
        this.replicationFactor = replicationFactor;
    }

    public Map<String, String> getConfigs() {
        return configs;
    }

    public void setConfigs(Map<String, String> configs) {
        this.configs = configs;
    }
}
