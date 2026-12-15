package cl.duoc.mssmartrentbff.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.Map;

public class KafkaTopicConfigUpdateDto {

    @Min(value = 1, message = "El número mínimo de particiones es 1")
    @Max(value = 64, message = "El número máximo de particiones es 64")
    private Integer partitions;

    private Map<String, String> configs;

    public KafkaTopicConfigUpdateDto() {
    }

    public KafkaTopicConfigUpdateDto(Integer partitions, Map<String, String> configs) {
        this.partitions = partitions;
        this.configs = configs;
    }

    public Integer getPartitions() {
        return partitions;
    }

    public void setPartitions(Integer partitions) {
        this.partitions = partitions;
    }

    public Map<String, String> getConfigs() {
        return configs;
    }

    public void setConfigs(Map<String, String> configs) {
        this.configs = configs;
    }
}
