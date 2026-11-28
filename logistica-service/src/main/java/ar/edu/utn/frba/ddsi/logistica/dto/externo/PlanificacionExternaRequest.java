package ar.edu.utn.frba.ddsi.logistica.dto.externo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
public class PlanificacionExternaRequest {

    private String requestId;
    private TimeWindowRequest timeWindow;
    private WarehouseRequest warehouse;
    private List<DeliveryRequest> deliveries;
    private List<TruckRequest> trucks;

    @Data
    public static class TimeWindowRequest {
        private String start;
        private String end;
    }

    @Data
    public static class WarehouseRequest {
        private double latitude;
        private double longitude;
        private String address;
    }

    @Data
    public static class DeliveryRequest {
        private String deliveryCode;
        private double latitude;
        private double longitude;
        private String address;
        @JsonProperty("WeightKg")
        private double weightKg;
        @JsonProperty("VolumeM3")
        private double volumeM3;
    }

    @Data
    public static class TruckRequest {
        private String truckId;
        private double weightCapacityKg;
        private double volumeCapacityM3;
    }
}